package com.thoxay;

import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class ThoXayCommand implements CommandExecutor, TabCompleter {

    private final ThoXayPlugin plugin;

    public ThoXayCommand(ThoXayPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Lệnh này chỉ dùng được trong game.");
            return true;
        }

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "list" -> {
                player.sendMessage("§6=== Danh sách công trình của Thợ Xây ===");
                for (StructureLibrary.StructureInfo info : StructureLibrary.getAllStructures().values()) {
                    player.sendMessage("§e/thoxay build " + info.id() + " §7- §f" + info.displayName() + " §8(" + info.description() + ")");
                }
            }
            case "stop" -> {
                BuilderSession session = plugin.getActiveSessions().remove(player.getUniqueId());
                if (session != null) {
                    session.cancel(true);
                } else {
                    player.sendMessage("§cBạn không có Thợ Xây nào đang làm việc.");
                }
            }
            case "build" -> {
                if (args.length < 2) {
                    player.sendMessage("§cHãy nhập tên mẫu công trình. Gõ §e/thoxay list §cđể xem danh sách.");
                    return true;
                }
                StructureLibrary.StructureInfo info = StructureLibrary.getStructure(args[1]);
                if (info == null) {
                    player.sendMessage("§cKhông tìm thấy mẫu §e" + args[1] + "§c. Gõ §e/thoxay list §cđể kiểm tra.");
                    return true;
                }
                if (plugin.getActiveSessions().containsKey(player.getUniqueId())) {
                    player.sendMessage("§cBạn đã có một Thợ Xây đang làm việc. Dùng §e/thoxay stop §cđể hủy trước.");
                    return true;
                }

                // Dat goc cong trinh cach truoc mat nguoi choi 2 block
                Location origin = player.getLocation().getBlock().getRelative(player.getFacing(), 2).getLocation();
                BuilderSession session = new BuilderSession(plugin, player, info, origin);
                plugin.getActiveSessions().put(player.getUniqueId(), session);
                session.start();

                player.sendMessage("§a[Thợ Xây] §fBắt đầu xây §e" + info.displayName() + "§f!");
            }
            default -> sendHelp(player);
        }
        return true;
    }

    private void sendHelp(Player player) {
        player.sendMessage("§6=== Hướng dẫn lệnh Thợ Xây NPC ===");
        player.sendMessage("§e/thoxay list §7- Xem các mẫu công trình có sẵn");
        player.sendMessage("§e/thoxay build <tên_mẫu> §7- Triệu hồi Thợ Xây dựng công trình");
        player.sendMessage("§e/thoxay stop §7- Dừng công việc và thu hồi Thợ Xây");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            for (String opt : List.of("build", "list", "stop")) {
                if (opt.startsWith(args[0].toLowerCase())) completions.add(opt);
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("build")) {
            for (String id : StructureLibrary.getAllStructures().keySet()) {
                if (id.startsWith(args[1].toLowerCase())) completions.add(id);
            }
        }
        return completions;
    }
}
