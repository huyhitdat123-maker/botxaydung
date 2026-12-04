package com.thoxay;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.block.data.type.Bed;
import org.bukkit.block.data.type.Farmland;
import org.bukkit.block.data.type.Fence;
import org.bukkit.block.data.type.GlassPane;
import org.bukkit.block.data.type.Slab;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.block.data.type.Wall;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityInteractEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class BotManager implements Listener {

    private static final BlockFace[] CARDINAL_FACES = {
            BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST
    };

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
    private final BuildClearManager clearManager;
    private final SelectionVisualizer visualizer;
    private final Map<UUID, BuilderSession> sessions = new HashMap<>();

    public BotManager(BuilderBotPlugin plugin, BlueprintManager blueprintManager) {
        this.plugin = plugin;
        this.blueprintManager = blueprintManager;
        this.clearManager = new BuildClearManager(plugin);
        this.visualizer = new SelectionVisualizer(plugin, this.clearManager);
    }

    public BuildClearManager getClearManager() {
        return clearManager;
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
        clearManager.startNewHistorySession(owner.getUniqueId());

        owner.sendMessage(Component.text("🏗 Bot bắt đầu xây ngay lập tức: " + bp.displayName + " (" + bp.steps.size() + " block)!", NamedTextColor.AQUA, TextDecoration.BOLD));
    }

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
        clearManager.stopTask(owner.getUniqueId());
        session.npc.getPathfinder().stopPathfinding();
        session.npc.customName(Component.text("⚒ Thợ Xây AI [" + owner.getName() + "] (Rảnh)", NamedTextColor.GOLD));
        owner.sendMessage(Component.text("⏸ Đã tạm dừng nhiệm vụ của Thợ Xây.", NamedTextColor.YELLOW));
    }

    public void dismissBot(Player owner) {
        clearManager.stopTask(owner.getUniqueId());
        clearManager.clearSelection(owner.getUniqueId());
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
        clearManager.stopAllTasks();
        visualizer.stop();
        for (BuilderSession s : sessions.values()) {
            if (s.npc.isValid()) s.npc.remove();
        }
        sessions.clear();
    }

    public void startTickLoop() {
        visualizer.start();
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

        if (session.currentResourceBlock != null) {
            Block b = session.currentResourceBlock.getBlock();
            if (!matchesOreBlock(b.getType(), rewardMat)) {
                session.currentResourceBlock = null;
                session.stuckTicks = 0;
            }
        }

        if (session.currentResourceBlock == null) {
            Block found = findNearestOreBlock(session.npc.getLocation(), rewardMat, 32);
            if (found == null) {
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
            List<Block> vein = findVeinBlocks(session.currentResourceBlock.getBlock(), rewardMat, 3);
            session.npc.getPathfinder().stopPathfinding();
            session.npc.lookAt(targetLoc);
            session.npc.swingMainHand();

            World w = targetLoc.getWorld();
            for (Block ore : vein) {
                if (session.gatherRemaining <= 0) break;
                Material dropMat = (rewardMat == Material.OAK_LOG && ore.getType().name().endsWith("_LOG"))
                        ? ore.getType()
                        : rewardMat;

                if (w != null) {
                    Location bLoc = ore.getLocation().add(0.5, 0.5, 0.5);
                    w.spawnParticle(Particle.BLOCK, bLoc, 10, 0.25, 0.25, 0.25, ore.getBlockData());
                    w.playSound(bLoc, ore.getBlockSoundGroup().getBreakSound(), 0.85f, 1.05f);
                }
                ore.setType(Material.AIR);

                int added = addMaterialToStorage(session.storage, dropMat, 1);
                session.gatherRemaining -= added;
            }

            session.currentResourceBlock = null;
            session.stuckTicks = 0;
            owner.sendActionBar(Component.text("⛏ [Thợ Xây] Đã thu thập " + formatMatName(rewardMat) + " — Còn lại: " + session.gatherRemaining, NamedTextColor.YELLOW));
        } else {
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
                int repaired = verifyAndFinalizeBuild(session.buildOrigin, bp);
                if (repaired > 0) {
                    owner.sendMessage(Component.text("🔧 Đã tự động kiểm tra và vá bù " + repaired + " block còn thiếu & cân chỉnh kính/cầu thang!", NamedTextColor.GOLD));
                }
                owner.sendMessage(Component.text("🎉 Bot đã xây hoàn thiện 100%: " + bp.displayName + "!", NamedTextColor.GREEN, TextDecoration.BOLD));
                owner.playSound(owner.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.2f);
            }
            session.state = BotState.IDLE;
            session.activeBlueprint = null;
            session.npc.customName(Component.text("⚒ Thợ Xây AI [" + owner.getName() + "] (Hoàn thành)", NamedTextColor.GREEN));
            return;
        }

        int blocksPerBatch = 12;
        BlueprintManager.BuildStep lastStep = null;
        Location lastPlaceLoc = null;

        for (int i = 0; i < blocksPerBatch && session.buildStepIndex < bp.steps.size(); i++) {
            BlueprintManager.BuildStep step = bp.steps.get(session.buildStepIndex);
            Location placeLoc = session.buildOrigin.clone().add(step.dx, step.dy, step.dz);
            if (!placeLoc.getChunk().isLoaded()) {
                placeLoc.getChunk().load();
            }
            clearManager.recordOriginalState(owner.getUniqueId(), placeLoc.getBlock());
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
        if (data instanceof Bisected bisected) {
            if (step.extra != null) {
                bisected.setHalf("TOP".equals(step.extra) ? Bisected.Half.TOP : Bisected.Half.BOTTOM);
            } else if (data instanceof Stairs) {
                bisected.setHalf(Bisected.Half.BOTTOM);
            }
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
        if (data instanceof org.bukkit.block.data.type.Leaves leaves) {
            leaves.setPersistent(true);
        }

        block.setBlockData(data, false);
        refreshSmartBlockState(block);
        for (BlockFace face : CARDINAL_FACES) {
            refreshSmartBlockState(block.getRelative(face));
        }
    }

    /**
     * Vòng hậu kiểm 100%:
     * 1) Kiểm tra toàn bộ tọa độ bản vẽ — nếu block nào bị rụng/thiếu/lệch loại sẽ tự động đặt bù lại.
     * 2) Đồng bộ kết nối cho toàn bộ mảnh kính thường/kính màu, hàng rào, tường đá, song sắt và góc cầu thang.
     */
    private int verifyAndFinalizeBuild(Location origin, BlueprintManager.Blueprint bp) {
        int repairedCount = 0;

        // Lượt 1: Vá bù bất kỳ block nào bị thiếu hoặc bị rụng trong quá trình đặt
        for (BlueprintManager.BuildStep step : bp.steps) {
            Location loc = origin.clone().add(step.dx, step.dy, step.dz);
            if (!loc.getChunk().isLoaded()) {
                loc.getChunk().load();
            }
            Block b = loc.getBlock();
            if (b.getType() != step.material) {
                placeStepBlock(b, step);
                repairedCount++;
            }
        }

        // Lượt 2: Cập nhật hình dạng kết nối hoàn hảo cho tất cả mảnh kính màu, rào, tường và góc cầu thang
        for (BlueprintManager.BuildStep step : bp.steps) {
            Block b = origin.clone().add(step.dx, step.dy, step.dz).getBlock();
            refreshSmartBlockState(b);
        }

        return repairedCount;
    }

    /**
     * Tự động tính toán hướng nối cho GlassPane / StainedGlassPane, Fence, IronBars, Wall và góc Stairs.Shape
     * mà không cần bật physics gây rụng cửa hay tràn nước.
     */
    private void refreshSmartBlockState(Block block) {
        BlockData data = block.getBlockData();

        if (data instanceof MultipleFacing mf) {
            boolean changed = false;
            for (BlockFace face : CARDINAL_FACES) {
                if (!mf.getAllowedFaces().contains(face)) continue;
                boolean shouldConnect = canMultipleFacingConnect(block, block.getRelative(face));
                if (mf.hasFace(face) != shouldConnect) {
                    mf.setFace(face, shouldConnect);
                    changed = true;
                }
            }
            if (changed) {
                block.setBlockData(mf, false);
            }
        } else if (data instanceof Wall wall) {
            boolean changed = false;
            for (BlockFace face : CARDINAL_FACES) {
                boolean shouldConnect = canMultipleFacingConnect(block, block.getRelative(face));
                Wall.Height targetHeight = shouldConnect ? Wall.Height.LOW : Wall.Height.NONE;
                if (wall.getHeight(face) != targetHeight) {
                    wall.setHeight(face, targetHeight);
                    changed = true;
                }
            }
            if (changed) {
                block.setBlockData(wall, false);
            }
        } else if (data instanceof Stairs stairs) {
            Stairs.Shape targetShape = computeStairShape(block, stairs);
            if (stairs.getShape() != targetShape) {
                stairs.setShape(targetShape);
                block.setBlockData(stairs, false);
            }
        }
    }

    private boolean canMultipleFacingConnect(Block source, Block neighbor) {
        Material srcMat = source.getType();
        Material nbMat = neighbor.getType();
        if (nbMat.isAir()) return false;

        BlockData nbData = neighbor.getBlockData();
        // Mảnh kính thường & mảnh kính màu nối với nhau, nối với kính khối và nối với tường đặc
        if (source.getBlockData() instanceof GlassPane) {
            if (nbData instanceof GlassPane) return true;
            if (nbMat == Material.GLASS || nbMat == Material.TINTED_GLASS || nbMat.name().endsWith("_STAINED_GLASS")) return true;
            return isFullSolidConnector(nbMat, nbData);
        }

        // Hàng rào gỗ / gạch nether nối với nhau và cổng rào cùng nhóm
        if (source.getBlockData() instanceof Fence) {
            if (nbData instanceof Fence) {
                boolean srcNether = (srcMat == Material.NETHER_BRICK_FENCE);
                boolean nbNether = (nbMat == Material.NETHER_BRICK_FENCE);
                return srcNether == nbNether;
            }
            if (nbMat.name().endsWith("_FENCE_GATE")) return true;
            return isFullSolidConnector(nbMat, nbData);
        }

        // Song sắt / dây xích nối với nhau và khối đặc
        if (nbData instanceof MultipleFacing || nbData instanceof Wall) return true;
        return isFullSolidConnector(nbMat, nbData);
    }

    private boolean isFullSolidConnector(Material mat, BlockData data) {
        if (!mat.isSolid() || !mat.isOccluding()) return false;
        return !(data instanceof Stairs) && !(data instanceof Slab);
    }

    private Stairs.Shape computeStairShape(Block block, Stairs stairs) {
        BlockFace facing = stairs.getFacing();
        Bisected.Half half = stairs.getHalf();

        // Kiểm tra cầu thang phía trước (tạo góc lồi OUTER)
        Block frontBlock = block.getRelative(facing);
        if (frontBlock.getBlockData() instanceof Stairs frontStairs && frontStairs.getHalf() == half) {
            BlockFace frontFacing = frontStairs.getFacing();
            if (isPerpendicular(frontFacing, facing) && isDifferentStairSide(block, stairs, frontFacing.getOppositeFace())) {
                return (frontFacing == rotateLeft(facing)) ? Stairs.Shape.OUTER_LEFT : Stairs.Shape.OUTER_RIGHT;
            }
        }

        // Kiểm tra cầu thang phía sau (tạo góc lõm INNER)
        Block backBlock = block.getRelative(facing.getOppositeFace());
        if (backBlock.getBlockData() instanceof Stairs backStairs && backStairs.getHalf() == half) {
            BlockFace backFacing = backStairs.getFacing();
            if (isPerpendicular(backFacing, facing) && isDifferentStairSide(block, stairs, backFacing)) {
                return (backFacing == rotateLeft(facing)) ? Stairs.Shape.INNER_LEFT : Stairs.Shape.INNER_RIGHT;
            }
        }

        return Stairs.Shape.STRAIGHT;
    }

    private boolean isPerpendicular(BlockFace a, BlockFace b) {
        return (a.getModX() == 0) != (b.getModX() == 0);
    }

    private boolean isDifferentStairSide(Block block, Stairs stairs, BlockFace sideDir) {
        Block sideBlock = block.getRelative(sideDir);
        if (!(sideBlock.getBlockData() instanceof Stairs sideStairs)) return true;
        return sideStairs.getFacing() != stairs.getFacing() || sideStairs.getHalf() != stairs.getHalf();
    }

    private BlockFace rotateLeft(BlockFace face) {
        return switch (face) {
            case NORTH -> BlockFace.WEST;
            case WEST -> BlockFace.SOUTH;
            case SOUTH -> BlockFace.EAST;
            case EAST -> BlockFace.NORTH;
            default -> face;
        };
    }

    private boolean isBuilderNpc(UUID entityId) {
        for (BuilderSession session : sessions.values()) {
            if (session.npc.getUniqueId().equals(entityId)) {
                return true;
            }
        }
        return false;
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
        if (isBuilderNpc(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBotWorldInteract(EntityInteractEvent event) {
        // Chặn NPC dân làng tự mở cửa gỗ hoặc giẫm vỡ đất ruộng vừa xây
        if (isBuilderNpc(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBotChangeBlock(EntityChangeBlockEvent event) {
        // Chặn NPC làm thay đổi hay thu hoạch mất block công trình
        if (isBuilderNpc(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
        }
    }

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
