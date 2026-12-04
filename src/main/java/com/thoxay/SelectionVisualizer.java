package com.thoxay;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.Objects;
import java.util.UUID;

public class SelectionVisualizer {

    private final BuilderBotPlugin plugin;
    private final BuildClearManager clearManager;
    private BukkitTask renderTask;

    // Màu xanh ngọc khi mới chọn Pos1, màu đỏ khi đủ vùng xóa Pos1 - Pos2
    private static final Particle.DustOptions POS1_COLOR = new Particle.DustOptions(Color.fromRGB(0, 220, 255), 1.0f);
    private static final Particle.DustOptions BOX_COLOR = new Particle.DustOptions(Color.fromRGB(255, 55, 55), 1.1f);

    // Giới hạn khoảng cách hiển thị hạt (48 block) để tránh tụt FPS khi vùng chọn quá lớn
    private static final double MAX_RENDER_DIST_SQ = 48.0 * 48.0;

    public SelectionVisualizer(BuilderBotPlugin plugin, BuildClearManager clearManager) {
        this.plugin = plugin;
        this.clearManager = clearManager;
    }

    public void start() {
        stop();
        // Cập nhật mỗi 6 tick (~3.3 lần/giây) giúp đường viền mượt và nhẹ server
        renderTask = new BukkitRunnable() {
            @Override
            public void run() {
                for (UUID uuid : clearManager.getTrackedPlayers()) {
                    Player player = Bukkit.getPlayer(uuid);
                    if (player == null || !player.isOnline()) {
                        clearManager.clearSelection(uuid);
                        continue;
                    }

                    Location p1 = clearManager.getPos1(uuid);
                    Location p2 = clearManager.getPos2(uuid);

                    if (p1 != null && p2 != null && Objects.equals(p1.getWorld(), p2.getWorld())
                            && Objects.equals(player.getWorld(), p1.getWorld())) {
                        drawBox(player, p1, p2, BOX_COLOR);
                    } else if (p1 != null && Objects.equals(player.getWorld(), p1.getWorld())) {
                        drawBox(player, p1, p1, POS1_COLOR);
                    }
                }
            }
        }.runTaskTimer(plugin, 5L, 6L);
    }

    public void stop() {
        if (renderTask != null && !renderTask.isCancelled()) {
            renderTask.cancel();
            renderTask = null;
        }
    }

    private void drawBox(Player player, Location p1, Location p2, Particle.DustOptions color) {
        // Cộng +1.0 vào max để khung viền ôm sát mép ngoài cùng của các block
        double minX = Math.min(p1.getBlockX(), p2.getBlockX());
        double minY = Math.min(p1.getBlockY(), p2.getBlockY());
        double minZ = Math.min(p1.getBlockZ(), p2.getBlockZ());
        double maxX = Math.max(p1.getBlockX(), p2.getBlockX()) + 1.0;
        double maxY = Math.max(p1.getBlockY(), p2.getBlockY()) + 1.0;
        double maxZ = Math.max(p1.getBlockZ(), p2.getBlockZ()) + 1.0;

        // Tự giãn khoảng cách hạt nếu vùng chọn lớn để giữ số lượng particle ổn định
        double maxSpan = Math.max(maxX - minX, Math.max(maxY - minY, maxZ - minZ));
        double step = Math.max(0.5, maxSpan / 100.0);

        Location playerLoc = player.getLocation();

        // 4 cạnh dọc trục X
        for (double x = minX; x <= maxX; x += step) {
            spawnIfNear(player, playerLoc, x, minY, minZ, color);
            spawnIfNear(player, playerLoc, x, maxY, minZ, color);
            spawnIfNear(player, playerLoc, x, minY, maxZ, color);
            spawnIfNear(player, playerLoc, x, maxY, maxZ, color);
        }

        // 4 cạnh dọc trục Y
        for (double y = minY; y <= maxY; y += step) {
            spawnIfNear(player, playerLoc, minX, y, minZ, color);
            spawnIfNear(player, playerLoc, maxX, y, minZ, color);
            spawnIfNear(player, playerLoc, minX, y, maxZ, color);
            spawnIfNear(player, playerLoc, maxX, y, maxZ, color);
        }

        // 4 cạnh dọc trục Z
        for (double z = minZ; z <= maxZ; z += step) {
            spawnIfNear(player, playerLoc, minX, minY, z, color);
            spawnIfNear(player, playerLoc, maxX, minY, z, color);
            spawnIfNear(player, playerLoc, minX, maxY, z, color);
            spawnIfNear(player, playerLoc, maxX, maxY, z, color);
        }
    }

    private void spawnIfNear(Player player, Location playerLoc, double x, double y, double z, Particle.DustOptions color) {
        double dx = playerLoc.getX() - x;
        double dy = playerLoc.getY() - y;
        double dz = playerLoc.getZ() - z;
        if (dx * dx + dy * dy + dz * dz <= MAX_RENDER_DIST_SQ) {
            player.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0, color);
        }
    }
}
