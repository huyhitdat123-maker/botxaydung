package com.thoxay;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class BotCommand implements CommandExecutor, TabCompleter {

    private final BotManager botManager;

    public BotCommand(BotManager botManager) {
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

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "goi", "summon" -> botManager.summonBot(player);

            case "farm" -> {
                if (args.length < 2) {
                    player.sendMessage(Component.text("Dùng: /bot farm <lua|mia|quai>", NamedTextColor.YELLOW));
                    return true;
                }
                switch (args[1].toLowerCase()) {
                    case "lua" -> botManager.startBuildTask(player, "farm_lua");
                    case "mia" -> botManager.startBuildTask(player, "farm_mia");
                    case "quai" -> botManager.startBuildTask(player, "farm_quai");
                    default -> player.sendMessage(Component.text("Loại farm hỗ trợ: lua, mia, quai", NamedTextColor.RED));
                }
            }

            case "nha", "house" -> {
                if (args.length < 2) {
                    player.sendMessage(Component.text("Dùng: /bot nha <co_ban|biet_thu|hien_dai|lau_dai|cao|shiba|cam_trai>", NamedTextColor.YELLOW));
                    return true;
                }
                switch (args[1].toLowerCase()) {
                    case "co_ban", "coban" -> botManager.startBuildTask(player, "nha_co_ban");
                    case "biet_thu", "bietthu" -> botManager.startBuildTask(player, "nha_biet_thu");
                    case "hien_dai", "hiendai" -> botManager.startBuildTask(player, "nha_hien_dai");
                    case "lau_dai", "laudai" -> botManager.startBuildTask(player, "nha_lau_dai");
                    case "cao", "fox" -> botManager.startBuildTask(player, "nha_cao");
                    case "shiba", "cho" -> botManager.startBuildTask(player, "nha_shiba");
                    case "cam_trai", "camtrai" -> botManager.startBuildTask(player, "nha_cam_trai");
                    default -> player.sendMessage(Component.text("Mẫu hỗ trợ: co_ban, biet_thu, hien_dai, lau_dai, cao, shiba, cam_trai", NamedTextColor.RED));
                }
            }

            case "dao", "mine" -> {
                if (args.length < 2) {
                    player.sendMessage(Component.text("Dùng: /bot dao <go|da|cat> [so_luong]", NamedTextColor.YELLOW));
                    return true;
                }
                int amount = 32;
                if (args.length >= 3) {
                    try {
                        amount = Math.min(256, Math.max(1, Integer.parseInt(args[2])));
                    } catch (NumberFormatException ignored) {
                    }
                }
                switch (args[1].toLowerCase()) {
                    case "go" -> botManager.startGatherOnlyTask(player, Material.OAK_LOG, amount);
                    case "da" -> botManager.startGatherOnlyTask(player, Material.COBBLESTONE, amount);
                    case "cat" -> botManager.startGatherOnlyTask(player, Material.SAND, amount);
                    default -> player.sendMessage(Component.text("Nguyên liệu hỗ trợ: go, da, cat", NamedTextColor.RED));
                }
            }

            case "tui", "inv", "kho" -> botManager.openBotStorage(player);
            case "dung", "stop" -> botManager.stopTask(player);
            case "duoi", "dismiss" -> botManager.dismissBot(player);
            default -> sendHelp(player);
        }
        return true;
    }

    private void sendHelp(Player player) {
        player.sendMessage(Component.text("=== LỆNH THỢ XÂY AI (/bot) ===", NamedTextColor.GOLD));
        player.sendMessage(Component.text("/bot goi", NamedTextColor.AQUA).append(Component.text(" - Triệu hồi NPC Thợ Xây", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/bot farm <lua|mia|quai>", NamedTextColor.AQUA).append(Component.text(" - Tự kiếm đồ & xây farm tự động", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/bot nha <co_ban|biet_thu|hien_dai|lau_dai|cao|shiba|cam_trai>", NamedTextColor.AQUA).append(Component.text(" - Xây nhà & công trình", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/bot dao <go|da|cat> [số]", NamedTextColor.AQUA).append(Component.text(" - Sai bot đi farm nguyên liệu", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/bot tui | /bot dung | /bot duoi", NamedTextColor.AQUA).append(Component.text(" - Mở kho / Dừng / Cho nghỉ", NamedTextColor.GRAY)));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return List.of("goi", "farm", "nha", "dao", "tui", "dung", "duoi");
        }
        if (args.length == 2) {
            return switch (args[0].toLowerCase()) {
                case "farm" -> List.of("lua", "mia", "quai");
                case "nha" -> List.of("co_ban", "biet_thu", "hien_dai", "lau_dai", "cao", "shiba", "cam_trai");
                case "dao" -> List.of("go", "da", "cat");
                default -> List.of();
            };
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("dao")) {
            return List.of("16", "32", "64", "128");
        }
        return List.of();
    }
}
