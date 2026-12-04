package com.thoxay;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ClearStructureCommand implements CommandExecutor, TabCompleter {

    private final BotManager botManager;

    public ClearStructureCommand(BotManager botManager) {
        this.botManager = botManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Lenh nay chi dung trong game!");
            return true;
        }

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        handleClearSubCommand(player, args[0].toLowerCase());
        return true;
    }

    public void handleClearSubCommand(Player player, String sub) {
        BuildClearManager clearManager = botManager.getClearManager();
        BotManager.BuilderSession session = botManager.getSession(player.getUniqueId());

        switch (sub) {
            case "pos1" -> {
                Block target = player.getTargetBlockExact(10);
                Location loc = (target != null) ? target.getLocation() : player.getLocation();
                clearManager.setPos1(player, loc);
                player.sendMessage(Component.text("✔ Đã đặt Pos1 tại: " + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ(), NamedTextColor.AQUA));
            }
            case "pos2" -> {
                Block target = player.getTargetBlockExact(10);
                Location loc = (target != null) ? target.getLocation() : player.getLocation();
                clearManager.setPos2(player, loc);
                player.sendMessage(Component.text("✔ Đã đặt Pos2 tại: " + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ(), NamedTextColor.RED));
            }
            case "area", "vung" -> {
                if (session == null) {
                    player.sendMessage(Component.text("✖ Bạn chưa triệu hồi Thợ Xây! Hãy gõ /bot goi trước.", NamedTextColor.RED));
                    return;
                }
                // Xóa 8 block mỗi 2 tick (~80 block/giây) và thu hồi đồ vào rương đôi 54 ô của bot
                clearManager.clearSelectedArea(player, session, 8);
            }
            case "undo", "hoantac" -> {
                if (session == null) {
                    player.sendMessage(Component.text("✖ Bạn chưa triệu hồi Thợ Xây! Hãy gõ /bot goi trước.", NamedTextColor.RED));
                    return;
                }
                clearManager.undoLastBuild(player, session, 10);
            }
            case "stop", "dung" -> {
                if (clearManager.stopTask(player.getUniqueId())) {
                    player.sendMessage(Component.text("⏸ Đã dừng quá trình tháo dỡ công trình.", NamedTextColor.YELLOW));
                } else {
                    player.sendMessage(Component.text("⚠ Hiện không có tác vụ tháo dỡ nào đang chạy.", NamedTextColor.YELLOW));
                }
            }
            case "clearpos", "xoa_khung" -> {
                clearManager.clearSelection(player.getUniqueId());
                player.sendMessage(Component.text("✔ Đã xóa vùng chọn và tắt khung viền hiển thị.", NamedTextColor.YELLOW));
            }
            default -> sendHelp(player);
        }
    }

    private void sendHelp(Player player) {
        player.sendMessage(Component.text("=== LỆNH XÓA & HOÀN TÁC CÔNG TRÌNH (/xoacongtrinh) ===", NamedTextColor.GOLD));
        player.sendMessage(Component.text("/xoacongtrinh pos1", NamedTextColor.AQUA).append(Component.text(" - Chọn góc thứ 1 (khung xanh ngọc)", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/xoacongtrinh pos2", NamedTextColor.RED).append(Component.text(" - Chọn góc thứ 2 (khung đỏ 3D)", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/xoacongtrinh area", NamedTextColor.GREEN).append(Component.text(" - Tháo dỡ toàn bộ vùng chọn từ trên xuống dưới", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/xoacongtrinh undo", NamedTextColor.YELLOW).append(Component.text(" - Hoàn tác công trình vừa xây gần nhất", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/xoacongtrinh stop | clearpos", NamedTextColor.GRAY).append(Component.text(" - Dừng tháo dỡ / Tắt khung viền", NamedTextColor.DARK_GRAY)));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return List.of("pos1", "pos2", "area", "undo", "stop", "clearpos").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .toList();
        }
        return List.of();
    }
}
