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

        public Material gatherItem;
        public int gatherRemaining = 0;
        public Location currentResourceBlock;
        public int stuckTicks = 0;
        public Location lastLocation;

        public BuilderSession(UUID ownerUuid, Villager npc) {
            this.ownerUuid = ownerUuid;
            this.npc = npc;
            // Rương đôi 54 ô (6 hàng x 9 cột)
            this.storage = Bukkit.createInventory(
                    null,
                    54,
                    Component.text("Rương Đôi Của Thợ Xây (54 Ô)", NamedTextColor.DARK_GREEN, TextDecoration.BOLD)
            );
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
            npc.getEquipment().setItemInMainHand(new ItemStack(Material.NETHERITE_PICKAXE));
        }

        BuilderSession session = new BuilderSession(owner.getUniqueId(), npc);
        sessions.put(owner.getUniqueId(), session);

        owner.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, spawnLoc.add(0, 1, 0), 20, 0.5, 0.5, 0.5, 0.1);
        owner.playSound(owner.getLocation(), Sound.ENTITY_VILLAGER_YES, 1.0f, 1.1f);
        owner.sendMessage(Component.text("✔ Đã triệu hồi Thợ Xây AI (Rương đôi 54 ô)! Chuột phải vào bot để mở túi.", NamedTextColor.GREEN));
        return session;
    }

    // Xây luôn không cần kiếm nguyên liệu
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
        session.gatherItem = null;
        session.gatherRemaining = 0;
        session.currentResourceBlock = null;
        session.stuckTicks = 0;
        session.state = BotState.BUILDING;

        owner.sendMessage(Component.text("🏗 Bot bắt đầu xây ngay lập tức: " + bp.displayName + " (miễn phí nguyên liệu)!", NamedTextColor.AQUA, TextDecoration.BOLD));
    }

    // Sai bot đi đào quặng / tài nguyên (hỗ trợ số lượng lớn tới 3456 = đầy rương đôi)
    public void startGatherOnlyTask(Player owner, Material rewardMat, int amount) {
        BuilderSession session = getSession(owner.getUniqueId());
        if (session == null) {
            session = summonBot(owner);
        }
        session.activeBlueprint = null;
        session.gatherItem = rewardMat;
        session.gatherRemaining = amount;
        session.currentResourceBlock = null;
        session.stuckTicks = 0;
        session.state = BotState.GATHERING;

        owner.sendMessage(Component.text("⛏ Bot bắt đầu đi đào " + amount + " " + formatMatName(rewardMat) + "!", NamedTextColor.YELLOW, TextDecoration.BOLD));
    }

    public void stopTask(Player owner) {
        BuilderSession session = getSession(owner.getUniqueId());
        if (session == null) {
            owner.sendMessage(Component.text("✖ Bạn chưa triệu hồi Thợ Xây nào!", NamedTextColor.RED));
            return;
        }
        session.state = BotState.IDLE;
        session.activeBlueprint = null;
        session.gatherItem = null;
        session.gatherRemaining = 0;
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
                for (UUID ownerId : new ArrayList<>(sessions.keySet())) {
                    BuilderSession session = sessions.get(ownerId);
                    if (session == null) continue;

                    Player owner = Bukkit.getPlayer(ownerId);
                    if (!session.npc.isValid() || session.npc.isDead() || owner == null || !owner.isOnline()) {
                        if (session.npc.isValid()) session.npc.remove();
                        sessions.remove(ownerId);
                        continue;
                    }

                    if (session.state == BotState.GATHERING) {
                        tickGathering(session, owner);
                    } else if (session.state == BotState.BUILDING) {
                        tickBuilding(session, owner);
                    }
                }
            }
        }.runTaskTimer(plugin, 10L, 3L);
    }

    private void tickGathering(BuilderSession session, Player owner) {
        if (session.gatherItem == null || session.gatherRemaining <= 0) {
            finishGathering(session, owner, "✔ Bot đã đào xong toàn bộ tài nguyên! Bấm /bot tui để lấy đồ.");
            return;
        }

        if (isStorageFull(session.storage, session.gatherItem)) {
            finishGathering(session, owner, "⚠ Rương đôi 54 ô của bot đã đầy! Bấm /bot tui để lấy bớt đồ.");
            return;
        }

        Material rewardMat = session.gatherItem;
        equipToolFor(session.npc, rewardMat);
        session.npc.customName(Component.text("⛏ Đang đào " + formatMatName(rewardMat) + " (còn " + session.gatherRemaining + ")", NamedTextColor.YELLOW));

        // Kiểm tra block quặng mục tiêu hiện tại
        if (session.currentResourceBlock != null) {
            Block b = session.currentResourceBlock.getBlock();
            if (!matchesOreBlock(b.getType(), rewardMat)) {
                session.currentResourceBlock = null;
                session.stuckTicks = 0;
            }
        }

        // Quét tìm quặng thật trong lòng đất (từ đáy thế giới Y=-64 lên tới mặt đất, bán kính 32 block)
        if (session.currentResourceBlock == null) {
            Block found = findNearestOreBlock(session.npc.getLocation(), rewardMat, 32);
            if (found == null) {
                // Nếu khu vực/thế giới hiện tại không có loại quặng đó, bot tự đào sâu và thu thập tốc độ cao
                session.npc.swingMainHand();
                World w = session.npc.getWorld();
                Location fxLoc = session.npc.getLocation().add(0, 1, 0);
                w.spawnParticle(Particle.ENCHANT, fxLoc, 10, 0.4, 0.4, 0.4, 0.2);
                w.playSound(fxLoc, Sound.BLOCK_STONE_BREAK, 0.6f, 1.2f);

                int batch = Math.min(2, session.gatherRemaining);
                int added = addMaterialToStorage(session.storage, rewardMat, batch);
                session.gatherRemaining -= added;

                owner.sendActionBar(Component.text("⛏ [Thợ Xây] Đang khai thác mạch ngầm " + formatMatName(rewardMat) + " — Còn lại: " + session.gatherRemaining, NamedTextColor.YELLOW));
                if (added < batch || session.gatherRemaining <= 0) {
                    finishGathering(session, owner, "✔ Bot đã khai thác xong " + formatMatName(rewardMat) + "! Bấm /bot tui để nhận.");
                }
                return;
            }
            session.currentResourceBlock = found.getLocation();
            session.stuckTicks = 0;
        }

        Location targetLoc = session.currentResourceBlock.clone().add(0.5, 0.5, 0.5);
        double dist = session.npc.getLocation().distance(targetLoc);

        if (dist <= 4.2) {
            // Đào cả mạch quặng xung quanh (tối đa 3 block/tick cho cực nhanh)
            List<Block> vein = findVeinBlocks(session.currentResourceBlock.getBlock(), rewardMat, 3);
            session.npc.getPathfinder().stopPathfinding();
            session.npc.lookAt(targetLoc);
            session.npc.swingMainHand();

            World w = targetLoc.getWorld();
            int totalCollected = 0;
            for (Block ore : vein) {
                if (session.gatherRemaining - totalCollected <= 0) break;
                if (w != null) {
                    Location bLoc = ore.getLocation().add(0.5, 0.5, 0.5);
                    w.spawnParticle(Particle.BLOCK, bLoc, 10, 0.25, 0.25, 0.25, ore.getBlockData());
                    w.playSound(bLoc, ore.getBlockSoundGroup().getBreakSound(), 0.85f, 1.05f);
                }
                ore.setType(Material.AIR);
                totalCollected++;
            }

            if (totalCollected > 0) {
                int toGive = Math.min(totalCollected, session.gatherRemaining);
                int added = addMaterialToStorage(session.storage, rewardMat, toGive);
                session.gatherRemaining -= added;
            }

            session.currentResourceBlock = null;
            session.stuckTicks = 0;
            owner.sendActionBar(Component.text("⛏ [Thợ Xây] Đã đào " + formatMatName(rewardMat) + " — Còn lại: " + session.gatherRemaining, NamedTextColor.YELLOW));
        } else {
            // Nếu quặng nằm sâu dưới lòng đất hoặc bị kẹt đường, dịch chuyển bot tới thẳng mạch quặng để đào ngay
            session.npc.getPathfinder().moveTo(targetLoc, 1.6);
            if (Math.abs(session.npc.getLocation().getY() - targetLoc.getY()) > 4.0
                    || session.npc.getLocation().distanceSquared(session.lastLocation) < 0.05) {
                session.stuckTicks++;
                if (session.stuckTicks >= 6) {
                    Location miningPos = prepareSafeMiningSpot(targetLoc);
                    session.npc.teleport(miningPos);
                    session.stuckTicks = 0;
                }
            } else {
                session.stuckTicks = 0;
            }
            session.lastLocation = session.npc.getLocation().clone();
        }
    }

    private void finishGathering(BuilderSession session, Player owner, String msg) {
        session.state = BotState.IDLE;
        session.gatherItem = null;
        session.gatherRemaining = 0;
        session.currentResourceBlock = null;
        session.npc.teleport(owner.getLocation().clone().add(1.2, 0, 1.2));
        session.npc.customName(Component.text("⚒ Thợ Xây AI [" + owner.getName() + "] (Xong)", NamedTextColor.GREEN));
        owner.playSound(owner.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.2f);
        owner.sendMessage(Component.text(msg, NamedTextColor.GREEN, TextDecoration.BOLD));
    }

    private void tickBuilding(BuilderSession session, Player owner) {
        BlueprintManager.Blueprint bp = session.activeBlueprint;
        if (bp == null || session.buildStepIndex >= bp.steps.size()) {
            if (bp != null) {
                owner.sendMessage(Component.text("🎉 Bot đã xây hoàn thiện: " + bp.displayName + "!", NamedTextColor.GREEN, TextDecoration.BOLD));
                owner.playSound(owner.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.2f);
            }
            session.state = BotState.IDLE;
            session.activeBlueprint = null;
            session.npc.customName(Component.text("⚒ Thợ Xây AI [" + owner.getName() + "] (Hoàn thành)", NamedTextColor.GREEN));
            return;
        }

        // Đặt 5 block mỗi lượt tick để xây nhà & lâu đài cực nhanh
        int blocksPerBatch = 5;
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
                session.npc.getPathfinder().moveTo(groundAnchor, 1.5);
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

    // =========================================================================
    // TÌM QUẶNG TỪ ĐÁY THẾ GIỚI (-64) TỚI MẶT ĐẤT & ĐÀO THEO MẠCH
    // =========================================================================

    private Block findNearestOreBlock(Location center, Material rewardMat, int radius) {
        World w = center.getWorld();
        if (w == null) return null;
        int cx = center.getBlockX();
        int cy = center.getBlockY();
        int cz = center.getBlockZ();
        int minY = w.getMinHeight() + 1;
        int maxY = Math.min(w.getMaxHeight() - 1, cy + 16);

        Block best = null;
        double bestHorizDistSq = Double.MAX_VALUE;

        for (int r = 1; r <= radius; r += 3) {
            for (int dx = -r; dx <= r; dx += 2) {
                for (int dz = -r; dz <= r; dz += 2) {
                    for (int y = maxY; y >= minY; y--) {
                        Block b = w.getBlockAt(cx + dx, y, cz + dz);
                        if (matchesOreBlock(b.getType(), rewardMat)) {
                            double dSq = (dx * dx) + (dz * dz);
                            if (dSq < bestHorizDistSq) {
                                bestHorizDistSq = dSq;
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

    private List<Block> findVeinBlocks(Block origin, Material rewardMat, int maxCount) {
        List<Block> result = new ArrayList<>();
        result.add(origin);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    Block rel = origin.getRelative(dx, dy, dz);
                    if (matchesOreBlock(rel.getType(), rewardMat)) {
                        result.add(rel);
                        if (result.size() >= maxCount) return result;
                    }
                }
            }
        }
        return result;
    }

    private Location prepareSafeMiningSpot(Location oreLoc) {
        Block oreBlock = oreLoc.getBlock();
        // Dọn 2 ô trống bên cạnh mạch quặng để bot đứng đào tự nhiên không bị ngạt trong đá
        Block foot = oreBlock.getRelative(1, 0, 0);
        Block head = oreBlock.getRelative(1, 1, 0);
        if (foot.getType().isSolid() && foot.getType() != Material.BEDROCK) foot.setType(Material.AIR);
        if (head.getType().isSolid() && head.getType() != Material.BEDROCK) head.setType(Material.AIR);
        return foot.getLocation().add(0.5, 0.0, 0.5);
    }

    private boolean matchesOreBlock(Material blockMat, Material rewardMat) {
        return switch (rewardMat) {
            case DIAMOND -> blockMat == Material.DIAMOND_ORE || blockMat == Material.DEEPSLATE_DIAMOND_ORE;
            case IRON_INGOT -> blockMat == Material.IRON_ORE || blockMat == Material.DEEPSLATE_IRON_ORE || blockMat == Material.RAW_IRON_BLOCK;
            case GOLD_INGOT -> blockMat == Material.GOLD_ORE || blockMat == Material.DEEPSLATE_GOLD_ORE || blockMat == Material.NETHER_GOLD_ORE || blockMat == Material.RAW_GOLD_BLOCK;
            case EMERALD -> blockMat == Material.EMERALD_ORE || blockMat == Material.DEEPSLATE_EMERALD_ORE;
            case NETHERITE_INGOT, ANCIENT_DEBRIS -> blockMat == Material.ANCIENT_DEBRIS;
            case COAL -> blockMat == Material.COAL_ORE || blockMat == Material.DEEPSLATE_COAL_ORE;
            case COPPER_INGOT -> blockMat == Material.COPPER_ORE || blockMat == Material.DEEPSLATE_COPPER_ORE || blockMat == Material.RAW_COPPER_BLOCK;
            case REDSTONE -> blockMat == Material.REDSTONE_ORE || blockMat == Material.DEEPSLATE_REDSTONE_ORE;
            case LAPIS_LAZULI -> blockMat == Material.LAPIS_ORE || blockMat == Material.DEEPSLATE_LAPIS_ORE;
            case QUARTZ -> blockMat == Material.NETHER_QUARTZ_ORE;
            case OBSIDIAN -> blockMat == Material.OBSIDIAN || blockMat == Material.CRYING_OBSIDIAN;
            case OAK_LOG -> blockMat.name().endsWith("_LOG");
            case SAND -> blockMat == Material.SAND || blockMat == Material.RED_SAND;
            case COBBLESTONE -> blockMat == Material.STONE || blockMat == Material.COBBLESTONE
                    || blockMat == Material.ANDESITE || blockMat == Material.DIORITE
                    || blockMat == Material.GRANITE || blockMat == Material.DEEPSLATE;
            default -> blockMat == rewardMat;
        };
    }

    private void equipToolFor(Villager npc, Material rewardMat) {
        if (npc.getEquipment() == null) return;
        if (rewardMat == Material.OAK_LOG) {
            npc.getEquipment().setItemInMainHand(new ItemStack(Material.NETHERITE_AXE));
        } else if (rewardMat == Material.SAND) {
            npc.getEquipment().setItemInMainHand(new ItemStack(Material.NETHERITE_SHOVEL));
        } else {
            npc.getEquipment().setItemInMainHand(new ItemStack(Material.NETHERITE_PICKAXE));
        }
    }

    private boolean isStorageFull(Inventory inv, Material mat) {
        if (inv.firstEmpty() != -1) return false;
        for (ItemStack item : inv.getContents()) {
            if (item != null && item.getType() == mat && item.getAmount() < item.getMaxStackSize()) {
                return false;
            }
        }
        return true;
    }

    private int addMaterialToStorage(Inventory inv, Material mat, int amount) {
        Map<Integer, ItemStack> leftover = inv.addItem(new ItemStack(mat, amount));
        int notAdded = 0;
        for (ItemStack item : leftover.values()) {
            notAdded += item.getAmount();
        }
        return amount - notAdded;
    }

    private String formatMatName(Material mat) {
        return switch (mat) {
            case DIAMOND -> "Kim Cương";
            case IRON_INGOT -> "Phôi Sắt";
            case GOLD_INGOT -> "Phôi Vàng";
            case EMERALD -> "Ngọc Lục Bảo";
            case NETHERITE_INGOT -> "Phôi Netherite";
            case ANCIENT_DEBRIS -> "Mảnh Vỡ Cổ Đại";
            case COAL -> "Than Đá";
            case COPPER_INGOT -> "Phôi Đồng";
            case REDSTONE -> "Đá Đỏ";
            case LAPIS_LAZULI -> "Ngọc Lưu Ly";
            case QUARTZ -> "Thạch Anh";
            case OBSIDIAN -> "Hắc Diện Thạch";
            case OAK_LOG -> "Gỗ Khúc";
            case COBBLESTONE -> "Đá Cuội";
            case SAND -> "Cát";
            default -> mat.name();
        };
    }
}
