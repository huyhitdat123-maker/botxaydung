// Plugin Thợ Xây AI - BotCommand.java (Paper 1.21.11 / Java 21)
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
    private final ClearStructureCommand clearDelegate;

    public BotCommand(BotManager botManager) {
        this.botManager = botManager;
        this.clearDelegate = new ClearStructureCommand(botManager);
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
                    player.sendMessage(Component.text("Dùng: /bot nha <co_ban|biet_thu|hien_dai|lau_dai|cao|shiba|cam_trai|biet_thu_hien_dai|nha_go_co_dien|nha_tren_cay>", NamedTextColor.YELLOW));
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
                    case "biet_thu_hien_dai", "16x16" -> botManager.startBuildTask(player, "biet_thu_hien_dai");
                    case "nha_go_co_dien", "co_dien", "chu_l" -> botManager.startBuildTask(player, "nha_go_co_dien");
                    case "nha_tren_cay", "tren_cay", "trencay", "treehouse" -> botManager.startBuildTask(player, "nha_tren_cay");
                    default -> player.sendMessage(Component.text("Mẫu hỗ trợ: co_ban, biet_thu, hien_dai, lau_dai, cao, shiba, cam_trai, biet_thu_hien_dai, nha_go_co_dien, nha_tren_cay", NamedTextColor.RED));
                }
            }

            case "dao", "mine" -> {
                if (args.length < 2) {
                    player.sendMessage(Component.text("Dùng: /bot dao <kc|sat|nether|luc_bao|vang|than|dong|da_do|ngoc_luu_ly|thach_anh|hac_dien_thach|go|da|cat> [so_luong|full]", NamedTextColor.YELLOW));
                    return true;
                }
                int amount = 64;
                if (args.length >= 3) {
                    if (args[2].equalsIgnoreCase("full") || args[2].equalsIgnoreCase("day")) {
                        amount = 3456;
                    } else {
                        try {
                            amount = Math.min(3456, Math.max(1, Integer.parseInt(args[2])));
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
                Material targetMat = parseResourceAlias(args[1].toLowerCase());
                if (targetMat == null) {
                    player.sendMessage(Component.text("Quặng hỗ trợ: kc, sat, nether, luc_bao, vang, than, dong, da_do, ngoc_luu_ly, thach_anh, hac_dien_thach, go, da, cat", NamedTextColor.RED));
                    return true;
                }
                botManager.startGatherOnlyTask(player, targetMat, amount);
            }

            case "xoa", "clear" -> {
                if (args.length < 2) {
                    player.sendMessage(Component.text("Dùng: /bot xoa <pos1|pos2|area|undo|stop|clearpos> (hoặc /xoacongtrinh)", NamedTextColor.YELLOW));
                    return true;
                }
                clearDelegate.handleClearSubCommand(player, args[1].toLowerCase());
            }

            case "tui", "inv", "kho" -> botManager.openBotStorage(player);
            case "dung", "stop" -> botManager.stopTask(player);
            case "duoi", "dismiss" -> botManager.dismissBot(player);
            default -> sendHelp(player);
        }
        return true;
    }

    private Material parseResourceAlias(String key) {
        return switch (key) {
            case "kc", "kim_cuong", "kimcuong", "diamond" -> Material.DIAMOND;
            case "sat", "iron" -> Material.IRON_INGOT;
            case "nether", "netherite", "manh_vo" -> Material.NETHERITE_INGOT;
            case "co_dai", "ancient_debris" -> Material.ANCIENT_DEBRIS;
            case "luc_bao", "lucbao", "emerald" -> Material.EMERALD;
            case "vang", "gold" -> Material.GOLD_INGOT;
            case "than", "coal" -> Material.COAL;
            case "dong", "copper" -> Material.COPPER_INGOT;
            case "da_do", "dado", "redstone" -> Material.REDSTONE;
            case "ngoc_luu_ly", "luu_ly", "lapis" -> Material.LAPIS_LAZULI;
            case "thach_anh", "quartz" -> Material.QUARTZ;
            case "hac_dien_thach", "obsidian" -> Material.OBSIDIAN;
            case "go", "wood", "log" -> Material.OAK_LOG;
            case "da", "stone", "cobble" -> Material.COBBLESTONE;
            case "cat", "sand" -> Material.SAND;
            default -> null;
        };
    }

    private void sendHelp(Player player) {
        player.sendMessage(Component.text("=== LỆNH THỢ XÂY AI 2.1 (/bot) ===", NamedTextColor.GOLD));
        player.sendMessage(Component.text("/bot goi", NamedTextColor.AQUA).append(Component.text(" - Triệu hồi NPC Thợ Xây (Rương đôi 54 ô)", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/bot nha <co_ban|biet_thu|hien_dai|lau_dai|cao|shiba|cam_trai|biet_thu_hien_dai|nha_go_co_dien|nha_tren_cay>", NamedTextColor.AQUA).append(Component.text(" - Xây nhà ngay", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/bot farm <lua|mia|quai>", NamedTextColor.AQUA).append(Component.text(" - Xây farm tự động ngay", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/bot dao <kc|sat|nether|luc_bao|vang|...> [số|full]", NamedTextColor.AQUA).append(Component.text(" - Đào quặng đầy rương đôi", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/bot xoa <pos1|pos2|area|undo|stop|clearpos>", NamedTextColor.AQUA).append(Component.text(" - Tháo dỡ / Hoàn tác công trình (hoặc /xoacongtrinh)", NamedTextColor.GRAY)));
        player.sendMessage(Component.text("/bot tui | /bot dung | /bot duoi", NamedTextColor.AQUA).append(Component.text(" - Mở rương đôi / Dừng / Cho nghỉ", NamedTextColor.GRAY)));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return List.of("goi", "nha", "farm", "dao", "xoa", "tui", "dung", "duoi").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .toList();
        }
        if (args.length == 2) {
            return switch (args[0].toLowerCase()) {
                case "farm" -> List.of("lua", "mia", "quai");
                case "nha" -> List.of("co_ban", "biet_thu", "hien_dai", "lau_dai", "cao", "shiba", "cam_trai", "biet_thu_hien_dai", "nha_go_co_dien", "nha_tren_cay");
                case "dao" -> List.of("kc", "sat", "nether", "luc_bao", "vang", "than", "dong", "da_do", "ngoc_luu_ly", "thach_anh", "hac_dien_thach", "go", "da", "cat");
                case "xoa", "clear" -> List.of("pos1", "pos2", "area", "undo", "stop", "clearpos");
                default -> List.of();
            };
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("dao")) {
            return List.of("64", "256", "512", "1728", "full");
        }
        return List.of();
    }
}
