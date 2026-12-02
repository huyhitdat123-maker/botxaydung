package com.thoxay;

import org.bukkit.Bukkit;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Dispenser;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.FaceAttachable;
import org.bukkit.block.data.type.Bed;
import org.bukkit.block.data.type.Farmland;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.List;

public class BuilderSession extends BukkitRunnable {

    private final ThoXayPlugin plugin;
    private final Player owner;
    private final StructureLibrary.StructureInfo structure;
    private final Location origin;
    private final Villager npc;
    private final BossBar bossBar;
    private int currentIndex = 0;

    public BuilderSession(ThoXayPlugin plugin, Player owner, StructureLibrary.StructureInfo structure, Location origin) {
        this.plugin = plugin;
        this.owner = owner;
        this.structure = structure;
        this.origin = origin;

        World world = origin.getWorld();
        this.npc = (Villager) world.spawnEntity(origin.clone().add(-1, 0, -1), EntityType.VILLAGER);
        this.npc.setProfession(Villager.Profession.MASON);
        this.npc.setCustomName("§6§lThợ Xây AI");
        this.npc.setCustomNameVisible(true);
        this.npc.setAI(false);
        this.npc.setInvulnerable(true);
        this.npc.setCollidable(false);
        this.npc.setSilent(true);
        if (this.npc.getEquipment() != null) {
            this.npc.getEquipment().setItemInMainHand(new ItemStack(Material.IRON_AXE));
        }

        this.bossBar = Bukkit.createBossBar(
                "§eĐang xây: §f" + structure.displayName() + " §7(0%)",
                BarColor.YELLOW,
                BarStyle.SEGMENTED_10
        );
        this.bossBar.addPlayer(owner);
    }

    public void start() {
        // Dat 1 block moi 3 ticks (~6.6 block/giay)
        this.runTaskTimer(plugin, 5L, 3L);
    }

    @Override
    public void run() {
        List<BuildStep> steps = structure.steps();

        if (!npc.isValid() || currentIndex >= steps.size()) {
            finish();
            return;
        }

        BuildStep step = steps.get(currentIndex);
        Block targetBlock = origin.getBlock().getRelative(step.dx(), step.dy(), step.dz());

        // Di chuyen NPC toi gan vi tri dat khoi va quay mat nhin vao khoi
        moveNpcNear(targetBlock.getLocation());

        // Dat khoi & cau hinh du lieu dac biet
        placeBlockWithData(targetBlock, step);

        // Hieu ung vung tay + am thanh + hat vo khoi
        npc.swingMainHand();
        targetBlock.getWorld().playEffect(targetBlock.getLocation(), Effect.STEP_SOUND, step.material());

        currentIndex++;
        updateProgress(steps.size());
    }

    private void moveNpcNear(Location blockLoc) {
        Location npcLoc = blockLoc.clone().add(-1.2, 0, -1.2);
        // Giu NPC dung o do cao hop ly, khong bi lun xuong dat
        if (npcLoc.getY() < origin.getY()) {
            npcLoc.setY(origin.getY());
        }
        Vector lookDir = blockLoc.toVector().add(new Vector(0.5, 0.5, 0.5)).subtract(npcLoc.toVector());
        if (lookDir.lengthSquared() > 0.001) {
            npcLoc.setDirection(lookDir);
        }
        npc.teleport(npcLoc);
    }

    private void placeBlockWithData(Block block, BuildStep step) {
        block.setType(step.material(), false);
        BlockData data = block.getBlockData();

        if (step.facing() != null && data instanceof Directional directional) {
            directional.setFacing(step.facing());
        }

        if (step.extraTag() != null) {
            switch (step.extraTag()) {
                case "DOOR_BOTTOM" -> {
                    if (data instanceof Bisected bisected) bisected.setHalf(Bisected.Half.BOTTOM);
                }
                case "DOOR_TOP" -> {
                    if (data instanceof Bisected bisected) bisected.setHalf(Bisected.Half.TOP);
                }
                case "BED_HEAD" -> {
                    if (data instanceof Bed bed) bed.setPart(Bed.Part.HEAD);
                }
                case "BED_FOOT" -> {
                    if (data instanceof Bed bed) bed.setPart(Bed.Part.FOOT);
                }
                case "MOIST_FARMLAND" -> {
                    if (data instanceof Farmland farmland) farmland.setMoisture(farmland.getMaximumMoisture());
                }
                case "MAX_AGE" -> {
                    if (data instanceof Ageable ageable) ageable.setAge(ageable.getMaximumAge());
                }
                case "FLOOR_BUTTON" -> {
                    if (data instanceof FaceAttachable attachable) {
                        attachable.setAttachedFace(FaceAttachable.AttachedFace.FLOOR);
                    }
                }
                default -> {}
            }
        }

        block.setBlockData(data, false);

        if ("WATER_DISPENSER".equals(step.extraTag()) && block.getState() instanceof Dispenser dispenser) {
            dispenser.getInventory().addItem(new ItemStack(Material.WATER_BUCKET));
        }
    }

    private void updateProgress(int total) {
        double progress = (double) currentIndex / total;
        int percent = (int) Math.round(progress * 100);
        bossBar.setProgress(Math.min(1.0, Math.max(0.0, progress)));
        bossBar.setTitle("§eĐang xây: §f" + structure.displayName() + " §7[" + currentIndex + "/" + total + " - " + percent + "%]");
    }

    private void finish() {
        cancel();
        bossBar.setColor(BarColor.GREEN);
        bossBar.setTitle("§aHoàn thành: §f" + structure.displayName() + "!");
        if (owner.isOnline()) {
            owner.sendMessage("§a[Thợ Xây] §fĐã xây xong công trình §e" + structure.displayName() + "§f!");
        }
        plugin.getActiveSessions().remove(owner.getUniqueId());

        // Sau 2 giay cho NPC bien mat va an thanh BossBar
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (npc.isValid()) npc.remove();
            bossBar.removeAll();
        }, 40L);
    }

    public void cancel(boolean notify) {
        try {
            super.cancel();
        } catch (IllegalStateException ignored) {}
        if (npc.isValid()) npc.remove();
        bossBar.removeAll();
        if (notify && owner.isOnline()) {
            owner.sendMessage("§c[Thợ Xây] §fĐã dừng công việc xây dựng.");
        }
    }
}
