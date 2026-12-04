package com.thoxay;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class BuildClearManager {

    private final BuilderBotPlugin plugin;
    private final Map<UUID, Location> pos1Map = new HashMap<>();
    private final Map<UUID, Location> pos2Map = new HashMap<>();
    private final Map<UUID, Deque<Map<String, BlockState>>> buildHistory = new HashMap<>();
    private final Map<UUID, BukkitTask> activeTasks = new HashMap<>();

    private static final int MAX_BLOCKS = 15_000;

    public BuildClearManager(BuilderBotPlugin plugin) {
        this.plugin = plugin;
    }

    public void setPos1(Player player, Location loc) {
        pos1Map.put(player.getUniqueId(), loc.toBlockLocation());
    }

    public void setPos2(Player player, Location loc) {
        pos2Map.put(player.getUniqueId(), loc.toBlockLocation());
    }

    public Location getPos1(UUID playerId) {
        return pos1Map.get(playerId);
    }

    public Location getPos2(UUID playerId) {
        return pos2Map.get(playerId);
    }

    public Set<UUID> getTrackedPlayers() {
        Set<UUID> all = new HashSet<>(pos1Map.keySet());
        all.addAll(pos2Map.keySet());
        return all;
    }

    public void clearSelection(UUID playerId) {
        pos1Map.remove(playerId);
        pos2Map.remove(playerId);
    }

    /**
     * Khởi tạo phiên lưu lịch sử mới ngay trước khi NPC bắt đầu xây một công trình.
     */
    public void startNewHistorySession(UUID playerId) {
        Deque<Map<String, BlockState>> stack = buildHistory.computeIfAbsent(playerId, k -> new ArrayDeque<>());
        if (stack.size() >= 10) {
            stack.removeLast();
        }
        stack.push(new LinkedHashMap<>());
    }

    /**
     * Lưu trạng thái block gốc TRƯỚC KHI NPC đặt block mới (giữ nguyên trạng thái đầu tiên nếu trùng tọa độ).
     */
    public void recordOriginalState(UUID playerId, Block block) {
        Deque<Map<String, BlockState>> stack = buildHistory.computeIfAbsent(playerId, k -> new ArrayDeque<>());
        if (stack.isEmpty()) {
            stack.push(new LinkedHashMap<>());
        }
        String key = block.getWorld().getName() + ":" + block.getX() + ":" + block.getY() + ":" + block.getZ();
        stack.peek().putIfAbsent(key, block.getState());
    }

    /**
     * Xóa công trình theo vùng Pos1 - Pos2 (quét từ trên xuống dưới để tránh lỗi trọng lực).
     */
    public boolean clearSelectedArea(Player player, BotManager.BuilderSession session, int blocksPerTick) {
        if (session == null || !session.npc.isValid()) {
            player.sendMessage(Component.text("✖ Bạn chưa triệu hồi Thợ Xây! Hãy gõ /bot goi trước.", NamedTextColor.RED));
            return false;
        }

        UUID playerId = player.getUniqueId();
        Location p1 = pos1Map.get(playerId);
        Location p2 = pos2Map.get(playerId);

        if (p1 == null || p2 == null || !Objects.equals(p1.getWorld(), p2.getWorld())) {
            player.sendMessage(Component.text("✖ Bạn cần chọn đủ Pos1 và Pos2 trong cùng một thế giới!", NamedTextColor.RED));
            return false;
        }

        int minX = Math.min(p1.getBlockX(), p2.getBlockX());
        int maxX = Math.max(p1.getBlockX(), p2.getBlockX());
        int minY = Math.min(p1.getBlockY(), p2.getBlockY());
        int maxY = Math.max(p1.getBlockY(), p2.getBlockY());
        int minZ = Math.min(p1.getBlockZ(), p2.getBlockZ());
        int maxZ = Math.max(p1.getBlockZ(), p2.getBlockZ());

        List<Block> targets = new ArrayList<>();
        World world = p1.getWorld();

        // Duyệt Y từ trên xuống dưới để block trên vỡ trước, không làm rơi vật phẩm trang trí
        for (int y = maxY; y >= minY; y--) {
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    Block block = world.getBlockAt(x, y, z);
                    if (isBreakable(block.getType())) {
                        targets.add(block);
                        if (targets.size() > MAX_BLOCKS) {
                            player.sendMessage(Component.text("✖ Vùng chọn vượt quá giới hạn " + MAX_BLOCKS + " block!", NamedTextColor.RED));
                            return false;
                        }
                    }
                }
            }
        }

        if (targets.isEmpty()) {
            player.sendMessage(Component.text("⚠ Không có block nào cần xóa trong vùng đã chọn.", NamedTextColor.YELLOW));
            return false;
        }

        stopTask(playerId);
        LivingEntity npc = session.npc;
        Inventory npcInventory = session.storage;

        if (npc.getEquipment() != null) {
            npc.getEquipment().setItemInMainHand(new ItemStack(Material.NETHERITE_PICKAXE));
        }

        player.sendMessage(Component.text("🧨 Thợ Xây bắt đầu tháo dỡ " + targets.size() + " block...", NamedTextColor.GREEN, TextDecoration.BOLD));

        BukkitTask task = new BukkitRunnable() {
            int index = 0;

            @Override
            public void run() {
                if (!npc.isValid() || !player.isOnline() || index >= targets.size()) {
                    if (index >= targets.size() && player.isOnline()) {
                        player.sendMessage(Component.text("✔ Thợ Xây đã hoàn tất tháo dỡ công trình! Bấm /bot tui để lấy vật liệu thu hồi.", NamedTextColor.GREEN, TextDecoration.BOLD));
                        clearSelection(playerId);
                    }
                    if (npc.isValid()) {
                        npc.customName(Component.text("⚒ Thợ Xây AI [" + player.getName() + "] (Rảnh)", NamedTextColor.GOLD));
                    }
                    activeTasks.remove(playerId);
                    cancel();
                    return;
                }

                Block lastBlock = null;
                for (int i = 0; i < blocksPerTick && index < targets.size(); i++, index++) {
                    Block block = targets.get(index);
                    if (!block.getChunk().isLoaded()) {
                        block.getChunk().load();
                    }
                    if (!isBreakable(block.getType())) continue;

                    breakBlockWithEffect(npc, block, npcInventory);
                    lastBlock = block;
                }

                if (lastBlock != null) {
                    Location standLoc = lastBlock.getLocation().add(0.5, 1.0, 0.5);
                    if (npc.getLocation().distanceSquared(standLoc) > 36.0) {
                        npc.setFallDistance(0f);
                        npc.teleport(standLoc);
                    }
                    npc.lookAt(lastBlock.getLocation().add(0.5, 0.5, 0.5));
                }

                int pct = (int) ((index * 100.0) / targets.size());
                npc.customName(Component.text("🧨 Đang tháo dỡ (" + pct + "%)", NamedTextColor.RED));
                player.sendActionBar(Component.text("🧨 [Thợ Xây] Đang tháo dỡ vùng chọn: " + pct + "% (" + index + "/" + targets.size() + ")", NamedTextColor.RED));
            }
        }.runTaskTimer(plugin, 1L, 2L);

        activeTasks.put(playerId, task);
        return true;
    }

    /**
     * Hoàn tác công trình gần nhất mà NPC đã xây.
     */
    public boolean undoLastBuild(Player player, BotManager.BuilderSession session, int blocksPerTick) {
        if (session == null || !session.npc.isValid()) {
            player.sendMessage(Component.text("✖ Bạn chưa triệu hồi Thợ Xây! Hãy gõ /bot goi trước.", NamedTextColor.RED));
            return false;
        }

        UUID playerId = player.getUniqueId();
        Deque<Map<String, BlockState>> stack = buildHistory.get(playerId);
        if (stack == null || stack.isEmpty() || stack.peek().isEmpty()) {
            player.sendMessage(Component.text("✖ Không có lịch sử công trình nào để hoàn tác!", NamedTextColor.RED));
            return false;
        }

        List<BlockState> states = new ArrayList<>(stack.pop().values());
        // Đảo ngược thứ tự để tháo từ block đặt sau cùng về block đặt đầu tiên
        Collections.reverse(states);

        stopTask(playerId);
        LivingEntity npc = session.npc;
        Inventory npcInventory = session.storage;

        if (npc.getEquipment() != null) {
            npc.getEquipment().setItemInMainHand(new ItemStack(Material.NETHERITE_PICKAXE));
        }

        player.sendMessage(Component.text("⏪ Thợ Xây đang hoàn tác công trình vừa xây (" + states.size() + " block)...", NamedTextColor.AQUA, TextDecoration.BOLD));

        BukkitTask task = new BukkitRunnable() {
            int index = 0;

            @Override
            public void run() {
                if (!npc.isValid() || !player.isOnline() || index >= states.size()) {
                    if (index >= states.size() && player.isOnline()) {
                        player.sendMessage(Component.text("✔ Đã hoàn tác xong toàn bộ công trình vừa xây!", NamedTextColor.GREEN, TextDecoration.BOLD));
                    }
                    if (npc.isValid()) {
                        npc.customName(Component.text("⚒ Thợ Xây AI [" + player.getName() + "] (Rảnh)", NamedTextColor.GOLD));
                    }
                    activeTasks.remove(playerId);
                    cancel();
                    return;
                }

                Block lastBlock = null;
                for (int i = 0; i < blocksPerTick && index < states.size(); i++, index++) {
                    BlockState oldState = states.get(index);
                    Block currentBlock = oldState.getBlock();
                    if (!currentBlock.getChunk().isLoaded()) {
                        currentBlock.getChunk().load();
                    }

                    if (currentBlock.getType() != oldState.getType()) {
                        breakBlockWithEffect(npc, currentBlock, npcInventory);
                        oldState.update(true, false);
                        lastBlock = currentBlock;
                    }
                }

                if (lastBlock != null) {
                    Location standLoc = lastBlock.getLocation().add(0.5, 1.0, 0.5);
                    if (npc.getLocation().distanceSquared(standLoc) > 36.0) {
                        npc.setFallDistance(0f);
                        npc.teleport(standLoc);
                    }
                    npc.lookAt(lastBlock.getLocation().add(0.5, 0.5, 0.5));
                }

                int pct = (int) ((index * 100.0) / states.size());
                npc.customName(Component.text("⏪ Đang hoàn tác (" + pct + "%)", NamedTextColor.YELLOW));
                player.sendActionBar(Component.text("⏪ [Thợ Xây] Đang hoàn tác: " + pct + "% (" + index + "/" + states.size() + ")", NamedTextColor.YELLOW));
            }
        }.runTaskTimer(plugin, 1L, 2L);

        activeTasks.put(playerId, task);
        return true;
    }

    private void breakBlockWithEffect(LivingEntity npc, Block block, Inventory npcInventory) {
        Location center = block.getLocation().add(0.5, 0.5, 0.5);

        npc.swingMainHand();
        block.getWorld().playSound(center, block.getBlockSoundGroup().getBreakSound(), SoundCategory.BLOCKS, 0.8f, 1.0f);
        block.getWorld().spawnParticle(Particle.BLOCK, center, 10, 0.25, 0.25, 0.25, block.getBlockData());

        if (npcInventory != null && !block.getType().isAir()) {
            Collection<ItemStack> drops = block.getDrops();
            if (!drops.isEmpty()) {
                for (ItemStack drop : drops) {
                    npcInventory.addItem(drop);
                }
            } else if (block.getType().isItem()) {
                npcInventory.addItem(new ItemStack(block.getType()));
            }
        }

        block.setType(Material.AIR, false);
    }

    private boolean isBreakable(Material type) {
        return !type.isAir()
                && type != Material.BEDROCK
                && type != Material.BARRIER
                && type != Material.END_PORTAL_FRAME
                && type != Material.WATER
                && type != Material.LAVA;
    }

    public boolean stopTask(UUID playerId) {
        BukkitTask task = activeTasks.remove(playerId);
        if (task != null && !task.isCancelled()) {
            task.cancel();
            return true;
        }
        return false;
    }

    public void stopAllTasks() {
        for (BukkitTask task : activeTasks.values()) {
            if (task != null && !task.isCancelled()) {
                task.cancel();
            }
        }
        activeTasks.clear();
    }
}
