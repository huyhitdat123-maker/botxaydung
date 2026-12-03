package com.thoxay;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.type.Bed;
import org.bukkit.block.data.type.Farmland;
import org.bukkit.block.data.type.Slab;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class BotManager implements Listener {

    public enum BotState {
        IDLE,
        GATHERING,
        BUILDING
    }

    public static class BuilderSession {
        public final UUID ownerUuid;
        public final Villager npc;
        public final Inventory storage;
        public BotState state = BotState.IDLE;

        public BlueprintManager.Blueprint activeBlueprint;
        public Location buildOrigin;
        public int buildStepIndex = 0;

        public final Map<Material, Integer> gatherTargets = new LinkedHashMap<>();
        public Location currentResourceBlock;
        public int stuckTicks = 0;
        public Location lastLocation;

        public BuilderSession(UUID ownerUuid, Villager npc) {
            this.ownerUuid = ownerUuid;
            this.npc = npc;
            this.storage = Bukkit.createInventory(null, 27, Component.text("Kho Nguyên Liệu Của Thợ Xây", NamedTextColor.DARK_GREEN, TextDecoration.BOLD));
            this.lastLocation = npc.getLocation().clone();
        }
    }

    private final BuilderBotPlugin plugin;
    private final BlueprintManager blueprintManager;
    private final Map<UUID, BuilderSession> sessions = new HashMap<>();

    public BotManager(BuilderBotPlugin plugin, BlueprintManager blueprintManager) {
        this.plugin = plugin;
        this.blueprintManager = blueprintManager;
    }

    public BuilderSession getSession(UUID ownerUuid) {
        BuilderSession s = sessions.get(ownerUuid);
        if (s != null && (!s.npc.isValid() || s.npc.isDead())) {
            sessions.remove(ownerUuid);
            return null;
        }
        return s;
    }

    public BuilderSession summonBot(Player owner) {
        BuilderSession existing = getSession(owner.getUniqueId());
        if (existing != null) {
            existing.npc.teleport(owner.getLocation());
            owner.sendMessage(Component.text("✔ Đã gọi Thợ Xây dịch chuyển tới vị trí của bạn!", NamedTextColor.GREEN));
            return existing;
        }

        Location spawnLoc = owner.getLocation().clone().add(1.2, 0, 1.2);
        Villager npc = (Villager) owner.getWorld().spawnEntity(spawnLoc, EntityType.VILLAGER);
        npc.setProfession(Villager.Profession.MASON);
        npc.setVillagerLevel(5);
        npc.setAdult();
        npc.setRemoveWhenFarAway(false);
        npc.setCanPickupItems(false);
        npc.customName(Component.text("⚒ Thợ Xây AI [" + owner.getName() + "]", NamedTextColor.GOLD, TextDecoration.BOLD));
        npc.setCustomNameVisible(true);

        if (npc.getEquipment() != null) {
            npc.getEquipment().setItemInMainHand(new ItemStack(Material.IRON_PICKAXE));
        }

        BuilderSession session = new BuilderSession(owner.getUniqueId(), npc);
        sessions.put(owner.getUniqueId(), session);

        owner.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, spawnLoc.add(0, 1, 0), 20, 0.5, 0.5, 0.5, 0.1);
        owner.playSound(owner.getLocation(), Sound.ENTITY_VILLAGER_YES, 1.0f, 1.1f);
        owner.sendMessage(Component.text("✔ Đã triệu hồi Thợ Xây AI! Chuột phải vào bot để mở kho đồ.", NamedTextColor.GREEN));
        return session;
    }

    public void startBuildTask(Player owner, String blueprintId) {
        BlueprintManager.Blueprint bp = blueprintManager.getBlueprint(blueprintId);
        if (bp == null) {
            owner.sendMessage(Component.text("✖ Không tìm thấy bản vẽ này!", NamedTextColor.RED));
            return;
        }

        BuilderSession session = getSession(owner.getUniqueId());
        if (session == null) {
            session = summonBot(owner);
        }

        session.activeBlueprint = bp;
        session.buildOrigin = owner.getLocation().getBlock().getLocation();
        session.buildStepIndex = 0;
        session.gatherTargets.clear();
        session.currentResourceBlock = null;
        session.stuckTicks = 0;

        for (Map.Entry<Material, Integer> entry : bp.rawRequirements.entrySet()) {
            Material reqMat = entry.getKey();
            int needed = entry.getValue();
            int have = countMaterialInStorage(session.storage, reqMat);
            if (have < needed) {
                session.gatherTargets.put(reqMat, needed - have);
            }
        }

        if (session.gatherTargets.isEmpty()) {
            session.state = BotState.BUILDING;
            owner.sendMessage(Component.text("⚒ Đã đủ nguyên liệu trong kho! Bot bắt đầu xây: " + bp.displayName, NamedTextColor.AQUA));
        } else {
            session.state = BotState.GATHERING;
            owner.sendMessage(Component.text("⛏ Bot bắt đầu đi kiếm nguyên liệu để xây: " + bp.displayName, NamedTextColor.YELLOW));
        }
    }

    public void startGatherOnlyTask(Player owner, Material mat, int amount) {
        BuilderSession session = getSession(owner.getUniqueId());
        if (session == null) {
            session = summonBot(owner);
        }
        session.activeBlueprint = null;
        session.gatherTargets.clear();
        session.gatherTargets.put(mat, amount);
        session.currentResourceBlock = null;
        session.state = BotState.GATHERING;
        owner.sendMessage(Component.text("⛏ Bot bắt đầu đi khai thác " + amount + " " + formatMatName(mat) + "!", NamedTextColor.YELLOW));
    }

    public void stopTask(Player owner) {
        BuilderSession session = getSession(owner.getUniqueId());
        if (session == null) {
            owner.sendMessage(Component.text("✖ Bạn chưa triệu hồi Thợ Xây nào!", NamedTextColor.RED));
            return;
        }
        session.state = BotState.IDLE;
        session.activeBlueprint = null;
        session.gatherTargets.clear();
        session.currentResourceBlock = null;
        session.npc.getPathfinder().stopPathfinding();
        session.npc.customName(Component.text("⚒ Thợ Xây AI [" + owner.getName() + "] (Rảnh)", NamedTextColor.GOLD));
        owner.sendMessage(Component.text("⏸ Đã tạm dừng nhiệm vụ của Thợ Xây.", NamedTextColor.YELLOW));
    }

    public void dismissBot(Player owner) {
        BuilderSession session = sessions.remove(owner.getUniqueId());
        if (session == null) {
            owner.sendMessage(Component.text("✖ Bạn chưa có Thợ Xây nào đang hoạt động!", NamedTextColor.RED));
            return;
        }
        for (ItemStack item : session.storage.getContents()) {
            if (item != null && !item.getType().isAir()) {
                session.npc.getWorld().dropItemNaturally(session.npc.getLocation(), item);
            }
        }
        session.npc.remove();
        owner.sendMessage(Component.text("👋 Đã cho Thợ Xây nghỉ việc và trả lại toàn bộ vật phẩm.", NamedTextColor.GRAY));
    }

    public void openBotStorage(Player owner) {
        BuilderSession session = getSession(owner.getUniqueId());
        if (session == null) {
            owner.sendMessage(Component.text("✖ Hãy gõ /bot goi trước!", NamedTextColor.RED));
            return;
        }
        owner.openInventory(session.storage);
    }

    public void removeAllBots() {
        for (BuilderSession s : sessions.values()) {
            if (s.npc.isValid()) s.npc.remove();
        }
        sessions.clear();
    }

    public void startTickLoop() {
       new BukkitRunnable() {
            @Override
            public void run() {
                Iterator> it = sessions.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<UUID, BuilderSession> entry = it.next();
                    Map.Entry<UUID, BuilderSession> entry = it.next();
                    BuilderSession session = entry.getValue();
                    Player owner = Bukkit.getPlayer(entry.getKey());

                    if (!session.npc.isValid() || session.npc.isDead() || owner == null || !owner.isOnline()) {
                        if (session.npc.isValid()) session.npc.remove();
                        it.remove();
                        continue;
                    }

                    if (session.state == BotState.GATHERING) {
                        tickGathering(session, owner);
                    } else if (session.state == BotState.BUILDING) {
                        tickBuilding(session, owner);
                    }
                }
            }
        }.runTaskTimer(plugin, 10L, 4L);
    }

    private void tickGathering(BuilderSession session, Player owner) {
        session.gatherTargets.entrySet().removeIf(e -> e.getValue() <= 0);

        if (session.gatherTargets.isEmpty()) {
            if (session.activeBlueprint != null) {
                session.state = BotState.BUILDING;
                session.buildStepIndex = 0;
                session.npc.getWorld().playSound(session.npc.getLocation(), Sound.BLOCK_ANVIL_USE, 0.8f, 1.3f);
                owner.sendMessage(Component.text("✔ Bot đã kiếm đủ nguyên liệu! Chuyển sang giai đoạn xây dựng...", NamedTextColor.GREEN, TextDecoration.BOLD));
            } else {
                session.state = BotState.IDLE;
                session.npc.customName(Component.text("⚒ Thợ Xây AI [" + owner.getName() + "] (Xong)", NamedTextColor.GREEN));
                owner.sendMessage(Component.text("✔ Bot đã khai thác xong nguyên liệu! Bấm /bot tui để lấy đồ.", NamedTextColor.GREEN));
            }
            return;
        }

        Map.Entry<Material, Integer> currentNeed = session.gatherTargets.entrySet().iterator().next();
        Material targetMat = currentNeed.getKey();
        int remaining = currentNeed.getValue();

        equipToolFor(session.npc, targetMat);
        session.npc.customName(Component.text("⛏ Đang kiếm: " + formatMatName(targetMat) + " (còn " + remaining + ")", NamedTextColor.YELLOW));

        if (session.currentResourceBlock != null) {
            Block b = session.currentResourceBlock.getBlock();
            if (!matchesResource(b.getType(), targetMat)) {
                session.currentResourceBlock = null;
                session.stuckTicks = 0;
            }
        }

        if (session.currentResourceBlock == null) {
            Block found = findNearestResourceBlock(session.npc.getLocation(), targetMat, 48);
            if (found == null) {
                owner.sendActionBar(Component.text("⚠ Không thấy " + formatMatName(targetMat) + " quanh đây, bot tự thu thập bổ sung...", NamedTextColor.GOLD));
                session.stuckTicks++;
                if (session.stuckTicks >= 4) {
                    session.stuckTicks = 0;
                    int gain = Math.min(2, remaining);
                    addMaterialToStorage(session.storage, targetMat, gain);
                    session.gatherTargets.put(targetMat, remaining - gain);
                }
                return;
            }
            session.currentResourceBlock = found.getLocation();
            session.stuckTicks = 0;
        }

        Location targetLoc = session.currentResourceBlock.clone().add(0.5, 0.5, 0.5);
        double dist = session.npc.getLocation().distance(targetLoc);

        if (dist <= 3.6) {
            Block block = session.currentResourceBlock.getBlock();
            session.npc.getPathfinder().stopPathfinding();
            session.npc.lookAt(targetLoc);
            session.npc.swingMainHand();

            World w = block.getWorld();
            w.spawnParticle(Particle.BLOCK, targetLoc, 14, 0.3, 0.3, 0.3, block.getBlockData());
            w.playSound(targetLoc, block.getBlockSoundGroup().getBreakSound(), 0.9f, 1.0f);
            block.setType(Material.AIR);

            addMaterialToStorage(session.storage, targetMat, 1);
            session.gatherTargets.put(targetMat, remaining - 1);
            session.currentResourceBlock = null;
            session.stuckTicks = 0;

            owner.sendActionBar(Component.text("⛏ [Thợ Xây] Thu thập " + formatMatName(targetMat) + " — Còn thiếu: " + (remaining - 1), NamedTextColor.YELLOW));
        } else {
            session.npc.getPathfinder().moveTo(targetLoc, 1.35);
            if (session.npc.getLocation().distanceSquared(session.lastLocation) < 0.04) {
                session.stuckTicks++;
                if (session.stuckTicks >= 16) {
                    Location safeStep = targetLoc.clone().add(0, 1, 0);
                    session.npc.teleport(safeStep);
                    session.stuckTicks = 0;
                }
            } else {
                session.stuckTicks = 0;
            }
            session.lastLocation = session.npc.getLocation().clone();
        }
    }

    private void tickBuilding(BuilderSession session, Player owner) {
        BlueprintManager.Blueprint bp = session.activeBlueprint;
        if (bp == null || session.buildStepIndex >= bp.steps.size()) {
            if (bp != null) {
                for (Map.Entry<Material, Integer> req : bp.rawRequirements.entrySet()) {
                    removeMaterialFromStorage(session.storage, req.getKey(), req.getValue());
                }
                owner.sendMessage(Component.text("🎉 Bot đã xây hoàn thiện: " + bp.displayName + "!", NamedTextColor.GREEN, TextDecoration.BOLD));
                owner.playSound(owner.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.2f);
            }
            session.state = BotState.IDLE;
            session.activeBlueprint = null;
            session.npc.customName(Component.text("⚒ Thợ Xây AI [" + owner.getName() + "] (Hoàn thành)", NamedTextColor.GREEN));
            return;
        }

        // Đặt tối đa 3 block mỗi lượt tick để các công trình lớn (lâu đài, nhà 3 tầng) hoàn thiện nhanh và mượt
        int blocksPerBatch = 3;
        BlueprintManager.BuildStep lastStep = null;
        Location lastPlaceLoc = null;

        for (int i = 0; i < blocksPerBatch && session.buildStepIndex < bp.steps.size(); i++) {
            BlueprintManager.BuildStep step = bp.steps.get(session.buildStepIndex);
            Location placeLoc = session.buildOrigin.clone().add(step.dx, step.dy, step.dz);
            placeStepBlock(placeLoc.getBlock(), step);
            lastStep = step;
            lastPlaceLoc = placeLoc;
            session.buildStepIndex++;
        }

        if (lastStep != null && lastPlaceLoc != null && lastPlaceLoc.getWorld() != null) {
            World w = lastPlaceLoc.getWorld();
            if (session.npc.getEquipment() != null && lastStep.material.isItem()) {
                session.npc.getEquipment().setItemInMainHand(new ItemStack(lastStep.material));
            }

            Location groundAnchor = session.buildOrigin.clone().add(Math.max(0, lastStep.dx - 2), 0, lastStep.dz);
            double horizDistSq = Math.pow(session.npc.getLocation().getX() - groundAnchor.getX(), 2)
                    + Math.pow(session.npc.getLocation().getZ() - groundAnchor.getZ(), 2);
            if (horizDistSq > 49.0) {
                session.npc.getPathfinder().moveTo(groundAnchor, 1.35);
                if (horizDistSq > 256.0) {
                    session.npc.teleport(groundAnchor);
                }
            }

            session.npc.lookAt(lastPlaceLoc.clone().add(0.5, 0.5, 0.5));
            session.npc.swingMainHand();
            w.spawnParticle(Particle.HAPPY_VILLAGER, lastPlaceLoc.clone().add(0.5, 0.7, 0.5), 3, 0.2, 0.2, 0.2, 0.02);
            w.playSound(lastPlaceLoc, lastPlaceLoc.getBlock().getBlockSoundGroup().getPlaceSound(), 0.7f, 1.15f);
        }

        int pct = (int) ((session.buildStepIndex * 100.0) / bp.steps.size());
        session.npc.customName(Component.text("🏗 Đang xây " + bp.displayName + " (" + pct + "%)", NamedTextColor.AQUA));
        owner.sendActionBar(Component.text("🏗 [Thợ Xây] Tiến độ " + bp.displayName + ": " + pct + "% (" + session.buildStepIndex + "/" + bp.steps.size() + ")", NamedTextColor.AQUA));
    }

    private void placeStepBlock(Block block, BlueprintManager.BuildStep step) {
        block.setType(step.material, false);
        BlockData data = block.getBlockData();

        if (step.facing != null && data instanceof Directional dir) {
            dir.setFacing(step.facing);
        }
        if (step.extra != null && data instanceof Bisected bisected) {
            bisected.setHalf("TOP".equals(step.extra) ? Bisected.Half.TOP : Bisected.Half.BOTTOM);
        }
        if (step.extra != null && data instanceof Slab slab) {
            slab.setType("TOP".equals(step.extra) ? Slab.Type.TOP : Slab.Type.BOTTOM);
        }
        if (step.extra != null && data instanceof Bed bed) {
            bed.setPart("HEAD".equals(step.extra) ? Bed.Part.HEAD : Bed.Part.FOOT);
        }
        if (data instanceof Farmland farmland) {
            farmland.setMoisture(farmland.getMaximumMoisture());
        }

        block.setBlockData(data, false);
    }

    @EventHandler
    public void onInteractBot(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof Villager clicked)) return;
        for (BuilderSession session : sessions.values()) {
            if (session.npc.getUniqueId().equals(clicked.getUniqueId())) {
                event.setCancelled(true);
                Player player = event.getPlayer();
                if (!player.getUniqueId().equals(session.ownerUuid) && !player.isOp()) {
                    player.sendMessage(Component.text("✖ Đây là Thợ Xây riêng của người chơi khác!", NamedTextColor.RED));
                    return;
                }
                player.openInventory(session.storage);
                return;
            }
        }
    }

    @EventHandler
    public void onBotDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Villager damaged)) return;
        for (BuilderSession session : sessions.values()) {
            if (session.npc.getUniqueId().equals(damaged.getUniqueId())) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onCloseBotStorage(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        BuilderSession session = getSession(player.getUniqueId());
        if (session == null || !event.getInventory().equals(session.storage)) return;

        if (session.state == BotState.GATHERING && session.activeBlueprint != null) {
            session.gatherTargets.clear();
            for (Map.Entry<Material, Integer> entry : session.activeBlueprint.rawRequirements.entrySet()) {
                int have = countMaterialInStorage(session.storage, entry.getKey());
                if (have < entry.getValue()) {
                    session.gatherTargets.put(entry.getKey(), entry.getValue() - have);
                }
            }
        }
    }

    private Block findNearestResourceBlock(Location center, Material targetMat, int radius) {
        World w = center.getWorld();
        if (w == null) return null;
        int cx = center.getBlockX();
        int cy = center.getBlockY();
        int cz = center.getBlockZ();

        Block best = null;
        double bestDistSq = Double.MAX_VALUE;

        for (int r = 2; r <= radius; r += 3) {
            for (int dx = -r; dx <= r; dx += 2) {
                for (int dz = -r; dz <= r; dz += 2) {
                    for (int dy = -6; dy <= 12; dy++) {
                        Block b = w.getBlockAt(cx + dx, cy + dy, cz + dz);
                        if (matchesResource(b.getType(), targetMat)) {
                            double dSq = b.getLocation().distanceSquared(center);
                            if (dSq < bestDistSq) {
                                bestDistSq = dSq;
                                best = b;
                            }
                        }
                    }
                }
            }
            if (best != null) return best;
        }
        return null;
    }

    private boolean matchesResource(Material blockMat, Material reqMat) {
        if (reqMat == Material.OAK_LOG) {
            return blockMat.name().endsWith("_LOG");
        }
        if (reqMat == Material.COBBLESTONE) {
            return blockMat == Material.STONE || blockMat == Material.COBBLESTONE
                    || blockMat == Material.ANDESITE || blockMat == Material.DIORITE
                    || blockMat == Material.GRANITE || blockMat == Material.DEEPSLATE
                    || blockMat == Material.STONE_BRICKS || blockMat == Material.SMOOTH_QUARTZ;
        }
        if (reqMat == Material.SAND) {
            return blockMat == Material.SAND || blockMat == Material.RED_SAND
                    || blockMat == Material.GLASS || blockMat.name().endsWith("_CONCRETE");
        }
        return blockMat == reqMat;
    }

    private void equipToolFor(Villager npc, Material targetMat) {
        if (npc.getEquipment() == null) return;
        if (targetMat == Material.OAK_LOG) {
            npc.getEquipment().setItemInMainHand(new ItemStack(Material.IRON_AXE));
        } else if (targetMat == Material.SAND) {
            npc.getEquipment().setItemInMainHand(new ItemStack(Material.IRON_SHOVEL));
        } else {
            npc.getEquipment().setItemInMainHand(new ItemStack(Material.IRON_PICKAXE));
        }
    }

    private int countMaterialInStorage(Inventory inv, Material mat) {
        int total = 0;
        for (ItemStack item : inv.getContents()) {
            if (item != null && matchesResource(item.getType(), mat)) {
                total += item.getAmount();
            }
        }
        return total;
    }

    private void addMaterialToStorage(Inventory inv, Material mat, int amount) {
        inv.addItem(new ItemStack(mat, amount));
    }

    private void removeMaterialFromStorage(Inventory inv, Material mat, int amount) {
        int left = amount;
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack item = inv.getItem(i);
            if (item != null && matchesResource(item.getType(), mat)) {
                int take = Math.min(left, item.getAmount());
                item.setAmount(item.getAmount() - take);
                if (item.getAmount() <= 0) inv.setItem(i, null);
                left -= take;
                if (left <= 0) break;
            }
        }
    }

    private String formatMatName(Material mat) {
        return switch (mat) {
            case OAK_LOG -> "Gỗ Khúc";
            case COBBLESTONE -> "Đá Cuội";
            case SAND -> "Cát";
            default -> mat.name();
        };
    }
}
