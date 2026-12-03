package com.thoxay;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;

import java.util.*;

public class BlueprintManager {

    public enum BlockCategory {
        STRUCTURE,
        FUNCTIONAL,
        FLUID_AND_CROP
    }

    public static class BuildStep {
        public final int dx;
        public final int dy;
        public final int dz;
        public final Material material;
        public final BlockFace facing;
        public final String extra; // "BOTTOM", "TOP", "FOOT", "HEAD"
        public final BlockCategory category;

        public BuildStep(int dx, int dy, int dz, Material material, BlockFace facing, String extra, BlockCategory category) {
            this.dx = dx;
            this.dy = dy;
            this.dz = dz;
            this.material = material;
            this.facing = facing;
            this.extra = extra;
            this.category = category;
        }
    }

    public static class Blueprint {
        public final String id;
        public final String displayName;
        public final Map<Material, Integer> rawRequirements;
        public final List<BuildStep> steps;

        public Blueprint(String id, String displayName, Map<Material, Integer> rawRequirements, List<BuildStep> steps) {
            this.id = id;
            this.displayName = displayName;
            this.rawRequirements = rawRequirements;
            // Loại bỏ tọa độ trùng lặp (giữ lớp đặt sau cùng) và sắp xếp từ dưới lên trên
            Map<String, BuildStep> dedup = new LinkedHashMap<>();
            for (BuildStep s : steps) {
                dedup.put(s.dx + ":" + s.dy + ":" + s.dz, s);
            }
            this.steps = new ArrayList<>(dedup.values());
            this.steps.sort(Comparator
                    .comparingInt((BuildStep s) -> s.category.ordinal())
                    .thenComparingInt(s -> s.dy)
                    .thenComparingInt(s -> s.dx)
                    .thenComparingInt(s -> s.dz));
        }
    }

    private final Map<String, Blueprint> blueprints = new LinkedHashMap<>();

    public BlueprintManager() {
        registerAll();
    }

    public Blueprint getBlueprint(String id) {
        return id == null ? null : blueprints.get(id.toLowerCase());
    }

    private void registerAll() {
        blueprints.put("farm_lua", buildWheatFarm());
        blueprints.put("farm_mia", buildAutoSugarcaneFarm());
        blueprints.put("farm_quai", buildMobGrinder());
        blueprints.put("nha_co_ban", buildStarterHouse());
        blueprints.put("nha_biet_thu", buildTwoStoryVilla());
        blueprints.put("nha_hien_dai", buildModernThreeTierHouse());
        blueprints.put("nha_lau_dai", buildMedievalCastle());
        blueprints.put("nha_cao", buildSleepingFoxHouse());
        blueprints.put("nha_shiba", buildShibaInuHouse());
        blueprints.put("nha_cam_trai", buildCampsiteGarden());
    }

    private Material resolveChainMaterial() {
        Material m = Material.matchMaterial("IRON_CHAIN");
        if (m != null) return m;
        m = Material.matchMaterial("CHAIN");
        return m != null ? m : Material.IRON_BARS;
    }

    // =========================================================================
    // 1. FARM LÚA 9x9 CÓ NGUỒN NƯỚC TƯỚI ẨM TỰ ĐỘNG
    // =========================================================================
    private Blueprint buildWheatFarm() {
        List<BuildStep> steps = new ArrayList<>();
        for (int x = 2; x <= 10; x++) {
            for (int z = -4; z <= 4; z++) {
                steps.add(new BuildStep(x, -1, z, Material.DIRT, null, null, BlockCategory.STRUCTURE));
                boolean isBorder = (x == 2 || x == 10 || z == -4 || z == 4);
                boolean isCenter = (x == 6 && z == 0);
                if (isBorder) {
                    steps.add(new BuildStep(x, 0, z, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
                    steps.add(new BuildStep(x, 1, z, Material.OAK_FENCE, null, null, BlockCategory.FUNCTIONAL));
                } else if (isCenter) {
                    steps.add(new BuildStep(x, 0, z, Material.WATER, null, null, BlockCategory.FLUID_AND_CROP));
                    steps.add(new BuildStep(x, 1, z, Material.OAK_SLAB, null, null, BlockCategory.FUNCTIONAL));
                } else {
                    steps.add(new BuildStep(x, 0, z, Material.FARMLAND, null, null, BlockCategory.FUNCTIONAL));
                    steps.add(new BuildStep(x, 1, z, Material.WHEAT, null, null, BlockCategory.FLUID_AND_CROP));
                }
            }
        }
        steps.add(new BuildStep(2, 1, 0, Material.OAK_FENCE_GATE, BlockFace.EAST, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(1, 0, -1, Material.CHEST, BlockFace.WEST, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(1, 0, 1, Material.CHEST, BlockFace.WEST, null, BlockCategory.FUNCTIONAL));

        Map<Material, Integer> req = new LinkedHashMap<>();
        req.put(Material.OAK_LOG, 18);
        req.put(Material.COBBLESTONE, 8);
        return new Blueprint("farm_lua", "Farm Lúa Tự Cấp Nước 9x9", req, steps);
    }

    // =========================================================================
    // 2. FARM MÍA ĐÁ ĐỎ TỰ ĐỘNG (8 Ô - PISTON + OBSERVER + PHỄU)
    // =========================================================================
    private Blueprint buildAutoSugarcaneFarm() {
        List<BuildStep> steps = new ArrayList<>();
        steps.add(new BuildStep(2, 0, -1, Material.CHEST, BlockFace.SOUTH, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(2, 0, 0, Material.HOPPER, BlockFace.NORTH, null, BlockCategory.FUNCTIONAL));

        for (int x = 2; x <= 10; x++) {
            for (int z = -1; z <= 3; z++) {
                steps.add(new BuildStep(x, -1, z, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));
            }
            if (x == 2 || x == 10) {
                for (int y = 0; y <= 3; y++) {
                    steps.add(new BuildStep(x, y, 0, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));
                    steps.add(new BuildStep(x, y, 1, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));
                    steps.add(new BuildStep(x, y, 2, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));
                }
            }
            if (x >= 3 && x <= 9) {
                steps.add(new BuildStep(x, 0, 1, Material.SAND, null, null, BlockCategory.STRUCTURE));
                steps.add(new BuildStep(x, 0, 2, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));
                steps.add(new BuildStep(x, 1, 2, Material.PISTON, BlockFace.NORTH, null, BlockCategory.FUNCTIONAL));
                steps.add(new BuildStep(x, 2, 2, Material.OBSERVER, BlockFace.NORTH, null, BlockCategory.FUNCTIONAL));
                steps.add(new BuildStep(x, 3, 2, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));

                steps.add(new BuildStep(x, 1, 3, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));
                steps.add(new BuildStep(x, 2, 3, Material.REDSTONE_WIRE, null, null, BlockCategory.FUNCTIONAL));

                steps.add(new BuildStep(x, 1, -1, Material.GLASS, null, null, BlockCategory.STRUCTURE));
                steps.add(new BuildStep(x, 2, -1, Material.GLASS, null, null, BlockCategory.STRUCTURE));
                steps.add(new BuildStep(x, 3, -1, Material.GLASS, null, null, BlockCategory.STRUCTURE));
                steps.add(new BuildStep(x, 3, 0, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));
                steps.add(new BuildStep(x, 3, 1, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));

                steps.add(new BuildStep(x, 1, 1, Material.SUGAR_CANE, null, null, BlockCategory.FLUID_AND_CROP));
            }
        }
        steps.add(new BuildStep(9, 0, 0, Material.WATER, null, null, BlockCategory.FLUID_AND_CROP));

        Map<Material, Integer> req = new LinkedHashMap<>();
        req.put(Material.COBBLESTONE, 48);
        req.put(Material.OAK_LOG, 12);
        req.put(Material.SAND, 28);
        return new Blueprint("farm_mia", "Farm Mía Đá Đỏ Tự Động", req, steps);
    }

    // =========================================================================
    // 3. THÁP FARM QUÁI & XP (MOB GRINDER CAO 23 BLOCK)
    // =========================================================================
    private Blueprint buildMobGrinder() {
        List<BuildStep> steps = new ArrayList<>();
        int cx = 8, cz = 0;

        steps.add(new BuildStep(cx - 2, 0, cz, Material.CHEST, BlockFace.WEST, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(cx - 2, 0, cz + 1, Material.CHEST, BlockFace.WEST, null, BlockCategory.FUNCTIONAL));
        for (int dx = 0; dx <= 1; dx++) {
            for (int dz = 0; dz <= 1; dz++) {
                steps.add(new BuildStep(cx + dx, 0, cz + dz, Material.HOPPER, BlockFace.WEST, null, BlockCategory.FUNCTIONAL));
                steps.add(new BuildStep(cx + dx, 1, cz + dz, Material.SMOOTH_STONE_SLAB, null, null, BlockCategory.FUNCTIONAL));
            }
        }

        for (int y = 2; y <= 23; y++) {
            for (int dx = -1; dx <= 2; dx++) {
                for (int dz = -1; dz <= 2; dz++) {
                    boolean insideShaft = (dx >= 0 && dx <= 1 && dz >= 0 && dz <= 1);
                    if (!insideShaft) {
                        if (y == 2 && dx == -1 && (dz == 0 || dz == 1)) continue;
                        steps.add(new BuildStep(cx + dx, y, cz + dz, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));
                    }
                }
            }
        }

        for (int dx = -6; dx <= 7; dx++) {
            for (int dz = -6; dz <= 7; dz++) {
                boolean insideShaft = (dx >= 0 && dx <= 1 && dz >= 0 && dz <= 1);
                boolean inNorthSouthCanal = (dx >= 0 && dx <= 1);
                boolean inEastWestCanal = (dz >= 0 && dz <= 1);
                boolean isOuterWall = (dx == -6 || dx == 7 || dz == -6 || dz == 7);

                if (!insideShaft) {
                    if (inNorthSouthCanal || inEastWestCanal) {
                        steps.add(new BuildStep(cx + dx, 23, cz + dz, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));
                    } else {
                        steps.add(new BuildStep(cx + dx, 24, cz + dz, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));
                    }
                }

                if (isOuterWall) {
                    for (int wy = 24; wy <= 26; wy++) {
                        steps.add(new BuildStep(cx + dx, wy, cz + dz, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));
                    }
                }
                steps.add(new BuildStep(cx + dx, 27, cz + dz, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));
            }
        }

        steps.add(new BuildStep(cx, 24, cz - 5, Material.WATER, null, null, BlockCategory.FLUID_AND_CROP));
        steps.add(new BuildStep(cx + 1, 24, cz - 5, Material.WATER, null, null, BlockCategory.FLUID_AND_CROP));
        steps.add(new BuildStep(cx, 24, cz + 6, Material.WATER, null, null, BlockCategory.FLUID_AND_CROP));
        steps.add(new BuildStep(cx + 1, 24, cz + 6, Material.WATER, null, null, BlockCategory.FLUID_AND_CROP));
        steps.add(new BuildStep(cx - 5, 24, cz, Material.WATER, null, null, BlockCategory.FLUID_AND_CROP));
        steps.add(new BuildStep(cx - 5, 24, cz + 1, Material.WATER, null, null, BlockCategory.FLUID_AND_CROP));
        steps.add(new BuildStep(cx + 6, 24, cz, Material.WATER, null, null, BlockCategory.FLUID_AND_CROP));
        steps.add(new BuildStep(cx + 6, 24, cz + 1, Material.WATER, null, null, BlockCategory.FLUID_AND_CROP));

        Map<Material, Integer> req = new LinkedHashMap<>();
        req.put(Material.COBBLESTONE, 192);
        req.put(Material.OAK_LOG, 12);
        return new Blueprint("farm_quai", "Tháp Farm Quái & XP (Cao 23 Block)", req, steps);
    }

    // =========================================================================
    // 4. NHÀ GỖ SỒI SINH TỒN 7x7 ĐẦY ĐỦ NỘI THẤT
    // =========================================================================
    private Blueprint buildStarterHouse() {
        List<BuildStep> steps = new ArrayList<>();
        int x0 = 3, x1 = 9, z0 = -3, z1 = 3;

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                steps.add(new BuildStep(x, -1, z, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));
                boolean isCorner = (x == x0 || x == x1) && (z == z0 || z == z1);
                boolean isWall = (x == x0 || x == x1 || z == z0 || z == z1);

                for (int y = 0; y <= 3; y++) {
                    if (isCorner) {
                        steps.add(new BuildStep(x, y, z, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
                    } else if (isWall) {
                        if (x == x0 && z == 0 && (y == 0 || y == 1)) continue;
                        if ((y == 1 || y == 2) && (z == -1 || z == 1 || x == 5 || x == 7)) {
                            steps.add(new BuildStep(x, y, z, Material.GLASS_PANE, null, null, BlockCategory.STRUCTURE));
                        } else {
                            steps.add(new BuildStep(x, y, z, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                        }
                    }
                }
            }
        }

        for (int step = 0; step <= 3; step++) {
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                steps.add(new BuildStep(x0 - 1 + step, 4 + step, z, Material.OAK_STAIRS, BlockFace.EAST, null, BlockCategory.STRUCTURE));
                steps.add(new BuildStep(x1 + 1 - step, 4 + step, z, Material.OAK_STAIRS, BlockFace.WEST, null, BlockCategory.STRUCTURE));
            }
        }

        steps.add(new BuildStep(x0, 0, 0, Material.OAK_DOOR, BlockFace.EAST, "BOTTOM", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x0, 1, 0, Material.OAK_DOOR, BlockFace.EAST, "TOP", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x1 - 1, 0, z0 + 1, Material.RED_BED, BlockFace.EAST, "HEAD", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x1 - 2, 0, z0 + 1, Material.RED_BED, BlockFace.EAST, "FOOT", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x1 - 1, 0, z1 - 1, Material.CHEST, BlockFace.WEST, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x1 - 1, 0, z1 - 2, Material.CHEST, BlockFace.WEST, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x1 - 2, 0, z1 - 1, Material.CRAFTING_TABLE, null, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x1 - 3, 0, z1 - 1, Material.FURNACE, BlockFace.NORTH, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x0 + 1, 2, z0 + 1, Material.TORCH, null, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x0 + 1, 2, z1 - 1, Material.TORCH, null, null, BlockCategory.FUNCTIONAL));

        Map<Material, Integer> req = new LinkedHashMap<>();
        req.put(Material.OAK_LOG, 40);
        req.put(Material.COBBLESTONE, 56);
        req.put(Material.SAND, 8);
        return new Blueprint("nha_co_ban", "Nhà Gỗ Sồi Sinh Tồn 7x7", req, steps);
    }

    // =========================================================================
    // 5. BIỆT THỰ ĐÁ GỖ 2 TẦNG 9x9 ĐẦY ĐỦ NỘI THẤT
    // =========================================================================
    private Blueprint buildTwoStoryVilla() {
        List<BuildStep> steps = new ArrayList<>();
        int x0 = 3, x1 = 11, z0 = -4, z1 = 4;

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                steps.add(new BuildStep(x, -1, z, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));
                boolean isStairHole = (z == z1 - 1 && x >= x0 + 2 && x <= x0 + 5);
                if (!isStairHole) {
                    steps.add(new BuildStep(x, 4, z, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                }

                boolean isCorner = (x == x0 || x == x1) && (z == z0 || z == z1);
                boolean isWall = (x == x0 || x == x1 || z == z0 || z == z1);

                for (int y : new int[]{0, 1, 2, 3, 5, 6, 7, 8}) {
                    if (isCorner) {
                        steps.add(new BuildStep(x, y, z, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
                    } else if (isWall) {
                        if (x == x0 && z == 0 && (y == 0 || y == 1)) continue;
                        if ((y == 1 || y == 2 || y == 6 || y == 7) && (Math.abs(z) == 2 || x == 6 || x == 8)) {
                            steps.add(new BuildStep(x, y, z, Material.GLASS_PANE, null, null, BlockCategory.STRUCTURE));
                        } else {
                            Material wallMat = (y <= 3) ? Material.STONE_BRICKS : Material.OAK_PLANKS;
                            steps.add(new BuildStep(x, y, z, wallMat, null, null, BlockCategory.STRUCTURE));
                        }
                    }
                }
            }
        }

        for (int step = 0; step <= 4; step++) {
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                steps.add(new BuildStep(x0 - 1 + step, 9 + step, z, Material.OAK_STAIRS, BlockFace.EAST, null, BlockCategory.STRUCTURE));
                steps.add(new BuildStep(x1 + 1 - step, 9 + step, z, Material.OAK_STAIRS, BlockFace.WEST, null, BlockCategory.STRUCTURE));
            }
        }

        for (int i = 0; i <= 4; i++) {
            steps.add(new BuildStep(x0 + 2 + i, i, z1 - 1, Material.OAK_STAIRS, BlockFace.EAST, null, BlockCategory.STRUCTURE));
        }

        steps.add(new BuildStep(x0, 0, 0, Material.OAK_DOOR, BlockFace.EAST, "BOTTOM", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x0, 1, 0, Material.OAK_DOOR, BlockFace.EAST, "TOP", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x1 - 1, 0, z0 + 1, Material.CHEST, BlockFace.WEST, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x1 - 1, 0, z0 + 2, Material.CHEST, BlockFace.WEST, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x1 - 1, 0, z0 + 3, Material.FURNACE, BlockFace.WEST, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x1 - 1, 0, z0 + 4, Material.CRAFTING_TABLE, null, null, BlockCategory.FUNCTIONAL));

        steps.add(new BuildStep(x1 - 1, 5, z0 + 1, Material.RED_BED, BlockFace.EAST, "HEAD", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x1 - 2, 5, z0 + 1, Material.RED_BED, BlockFace.EAST, "FOOT", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x0 + 4, 8, 0, Material.LANTERN, null, null, BlockCategory.FUNCTIONAL));

        Map<Material, Integer> req = new LinkedHashMap<>();
        req.put(Material.OAK_LOG, 72);
        req.put(Material.COBBLESTONE, 128);
        req.put(Material.SAND, 16);
        return new Blueprint("nha_biet_thu", "Biệt Thự Đá Gỗ 2 Tầng 9x9", req, steps);
    }

    // =========================================================================
    // 6. NHÀ HIỆN ĐẠI 3 TẦNG LỆCH + 2 XÍCH ĐU (KHUNG VỎ TRỐNG - 95-98%)
    // =========================================================================
    private Blueprint buildModernThreeTierHouse() {
        List<BuildStep> steps = new ArrayList<>();
        Material chainMat = resolveChainMaterial();

        addModernPod(steps, 3, 9, 0, -10, true, 0, 2, false, 0, 0, true);
        addModernPod(steps, 3, 9, 7, -4, true, -2, 0, true, 0, 2, false);
        addModernPod(steps, 3, 9, 14, -10, false, 0, 0, true, -2, 0, false);

        for (int swingZ : new int[]{-8, -6}) {
            for (int y = 8; y <= 13; y++) {
                steps.add(new BuildStep(5, y, swingZ, chainMat, null, null, BlockCategory.FUNCTIONAL));
                steps.add(new BuildStep(7, y, swingZ, chainMat, null, null, BlockCategory.FUNCTIONAL));
            }
            for (int x = 5; x <= 7; x++) {
                steps.add(new BuildStep(x, 7, swingZ, Material.SMOOTH_QUARTZ_SLAB, null, "TOP", BlockCategory.FUNCTIONAL));
            }
        }

        Map<Material, Integer> req = new LinkedHashMap<>();
        req.put(Material.COBBLESTONE, 192);
        req.put(Material.SAND, 128);
        return new Blueprint("nha_hien_dai", "Nhà Hiện Đại 3 Tầng Lệch (Khung Vỏ)", req, steps);
    }

    private void addModernPod(List<BuildStep> steps, int xMin, int xMax, int yBase, int zMin,
                              boolean hasCeilingHole, int cHoleZ0, int cHoleZ1,
                              boolean hasFloorHole, int fHoleZ0, int fHoleZ1,
                              boolean hasLeftEntrance) {
        int zMax = zMin + 14;
        for (int x = xMin; x <= xMax; x++) {
            boolean isGlassFace = (x == xMin || x == xMax);
            for (int z = zMin + 2; z <= zMax - 2; z++) {
                boolean skipFloor = hasFloorHole && (x >= 5 && x <= 7 && z >= fHoleZ0 && z <= fHoleZ1);
                if (!skipFloor) {
                    steps.add(new BuildStep(x, yBase, z, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                }
                boolean skipCeiling = hasCeilingHole && (x >= 5 && x <= 7 && z >= cHoleZ0 && z <= cHoleZ1);
                if (!skipCeiling) {
                    boolean isLight = (x == 6) && (z == zMin + 5 || z == zMax - 5);
                    Material ceilMat = isLight ? Material.SEA_LANTERN : Material.WHITE_CONCRETE;
                    steps.add(new BuildStep(x, yBase + 6, z, ceilMat, null, null, BlockCategory.STRUCTURE));
                }
            }

            steps.add(new BuildStep(x, yBase, zMin + 1, Material.SMOOTH_QUARTZ_STAIRS, BlockFace.SOUTH, "TOP", BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, yBase + 1, zMin, Material.SMOOTH_QUARTZ_STAIRS, BlockFace.SOUTH, "TOP", BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, yBase + 1, zMin + 1, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));

            steps.add(new BuildStep(x, yBase, zMax - 1, Material.SMOOTH_QUARTZ_STAIRS, BlockFace.NORTH, "TOP", BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, yBase + 1, zMax, Material.SMOOTH_QUARTZ_STAIRS, BlockFace.NORTH, "TOP", BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, yBase + 1, zMax - 1, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));

            for (int y = yBase + 2; y <= yBase + 4; y++) {
                if (!(hasLeftEntrance && x == 6 && (y == yBase + 2 || y == yBase + 3))) {
                    steps.add(new BuildStep(x, y, zMin, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                }
                steps.add(new BuildStep(x, y, zMax, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            }

            steps.add(new BuildStep(x, yBase + 5, zMin, Material.SMOOTH_QUARTZ_STAIRS, BlockFace.SOUTH, "BOTTOM", BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, yBase + 5, zMin + 1, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, yBase + 6, zMin + 1, Material.SMOOTH_QUARTZ_STAIRS, BlockFace.SOUTH, "BOTTOM", BlockCategory.STRUCTURE));

            steps.add(new BuildStep(x, yBase + 5, zMax, Material.SMOOTH_QUARTZ_STAIRS, BlockFace.NORTH, "BOTTOM", BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, yBase + 5, zMax - 1, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, yBase + 6, zMax - 1, Material.SMOOTH_QUARTZ_STAIRS, BlockFace.NORTH, "BOTTOM", BlockCategory.STRUCTURE));

            if (isGlassFace) {
                for (int y = yBase + 1; y <= yBase + 5; y++) {
                    for (int z = zMin + 2; z <= zMax - 2; z++) {
                        steps.add(new BuildStep(x, y, z, Material.GLASS, null, null, BlockCategory.STRUCTURE));
                    }
                }
            }
        }

        if (hasLeftEntrance) {
            steps.add(new BuildStep(6, yBase + 2, zMin, Material.OAK_DOOR, BlockFace.SOUTH, "BOTTOM", BlockCategory.FUNCTIONAL));
            steps.add(new BuildStep(6, yBase + 3, zMin, Material.OAK_DOOR, BlockFace.SOUTH, "TOP", BlockCategory.FUNCTIONAL));
            steps.add(new BuildStep(6, yBase + 1, zMin - 1, Material.SMOOTH_QUARTZ_STAIRS, BlockFace.SOUTH, "BOTTOM", BlockCategory.STRUCTURE));
            steps.add(new BuildStep(6, yBase, zMin - 2, Material.SMOOTH_QUARTZ_STAIRS, BlockFace.SOUTH, "BOTTOM", BlockCategory.STRUCTURE));
        }
    }

    // =========================================================================
    // 7. LÂU ĐÀI TRUNG CỔ 4 THÁP CANH + HÀO NƯỚC (KHUNG VỎ TRỐNG - 85-90%)
    // =========================================================================
    private Blueprint buildMedievalCastle() {
        List<BuildStep> steps = new ArrayList<>();
        int xMin = 4, xMax = 24, zMin = -10, zMax = 10;

        // 1. Hào nước bao quanh lâu đài + cầu gỗ trước cổng (x = 2..3, z = -1..1)
        for (int x = xMin - 3; x <= xMax + 3; x++) {
            for (int z = zMin - 3; z <= zMax + 3; z++) {
                boolean insideWall = (x >= xMin && x <= xMax && z >= zMin && z <= zMax);
                boolean isOuterRim = (x == xMin - 3 || x == xMax + 3 || z == zMin - 3 || z == zMax + 3);
                boolean isBridge = (x < xMin && Math.abs(z) <= 1);
                if (insideWall) {
                    steps.add(new BuildStep(x, -1, z, Material.STONE_BRICKS, null, null, BlockCategory.STRUCTURE));
                } else if (isOuterRim) {
                    steps.add(new BuildStep(x, -1, z, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));
                } else if (isBridge) {
                    steps.add(new BuildStep(x, -1, z, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                } else {
                    steps.add(new BuildStep(x, -2, z, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));
                    steps.add(new BuildStep(x, -1, z, Material.WATER, null, null, BlockCategory.FLUID_AND_CROP));
                }
            }
        }

        // 2. Tường thành răng cưa cao 6 block
        for (int x = xMin; x <= xMax; x++) {
            for (int z = zMin; z <= zMax; z++) {
                boolean isPerimeter = (x == xMin || x == xMax || z == zMin || z == zMax);
                if (!isPerimeter) continue;
                for (int y = 0; y <= 5; y++) {
                    if (x == xMin && Math.abs(z) <= 1 && y <= 3) continue; // Chừa lối cổng chính
                    steps.add(new BuildStep(x, y, z, Material.STONE_BRICKS, null, null, BlockCategory.STRUCTURE));
                }
                if ((x + z) % 2 == 0) {
                    steps.add(new BuildStep(x, 6, z, Material.STONE_BRICK_STAIRS, BlockFace.EAST, "BOTTOM", BlockCategory.STRUCTURE));
                }
            }
        }

        // 3. Cổng thành nhô ra phía trước (x = 3..6, z = -3..3, cao 8 block)
        for (int x = xMin - 1; x <= xMin + 2; x++) {
            for (int z = -3; z <= 3; z++) {
                boolean isGateWall = (x == xMin - 1 || x == xMin + 2 || Math.abs(z) == 3);
                for (int y = 0; y <= 7; y++) {
                    if (Math.abs(z) <= 1 && y <= 3) {
                        if (x == xMin && y == 3) {
                            steps.add(new BuildStep(x, y, z, Material.IRON_BARS, null, null, BlockCategory.FUNCTIONAL));
                        }
                        continue;
                    }
                    if (isGateWall) {
                        steps.add(new BuildStep(x, y, z, Material.STONE_BRICKS, null, null, BlockCategory.STRUCTURE));
                    }
                }
                steps.add(new BuildStep(x, 7, z, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                if (isGateWall && (x + z) % 2 == 0) {
                    steps.add(new BuildStep(x, 8, z, Material.STONE_BRICKS, null, null, BlockCategory.STRUCTURE));
                }
            }
        }

        // 4. Bốn tháp canh 4 góc (2 tháp trước cao 11, 2 tháp sau cao 15 có cờ đỏ)
        addCastleTower(steps, xMin - 1, xMin + 3, zMin - 1, zMin + 3, 9, false);
        addCastleTower(steps, xMin - 1, xMin + 3, zMax - 3, zMax + 1, 9, false);
        addCastleTower(steps, xMax - 3, xMax + 1, zMin - 1, zMin + 3, 13, true);
        addCastleTower(steps, xMax - 3, xMax + 1, zMax - 3, zMax + 1, 13, true);

        // 5. Tòa tháp chính mái nhọn ở trung tâm (x = 11..19, z = -5..5)
        int kx0 = 11, kx1 = 19, kz0 = -5, kz1 = 5;
        for (int x = kx0; x <= kx1; x++) {
            for (int z = kz0; z <= kz1; z++) {
                boolean isCorner = (x == kx0 || x == kx1) && (z == kz0 || z == kz1);
                boolean isWall = (x == kx0 || x == kx1 || z == kz0 || z == kz1);
                // Sàn tầng 2
                steps.add(new BuildStep(x, 6, z, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                for (int y = 0; y <= 11; y++) {
                    if (x == kx0 && Math.abs(z) <= 1 && y <= 2) continue; // Cửa lớn vào sảnh chính
                    if (isCorner) {
                        steps.add(new BuildStep(x, y, z, Material.STRIPPED_OAK_LOG, null, null, BlockCategory.STRUCTURE));
                    } else if (isWall) {
                        if ((y == 2 || y == 3 || y == 8 || y == 9) && (Math.abs(z) == 2 || x == 15)) {
                            steps.add(new BuildStep(x, y, z, Material.GLASS_PANE, null, null, BlockCategory.STRUCTURE));
                        } else {
                            Material mat = (y <= 5) ? Material.STONE_BRICKS : Material.OAK_PLANKS;
                            steps.add(new BuildStep(x, y, z, mat, null, null, BlockCategory.STRUCTURE));
                        }
                    }
                }
            }
        }
        // Mái nhọn Deepslate viền gỗ sồi cho tòa tháp chính
        for (int step = 0; step <= 5; step++) {
            for (int x = kx0 - 1; x <= kx1 + 1; x++) {
                boolean isGableEdge = (x == kx0 - 1 || x == kx1 + 1);
                Material roofMat = isGableEdge ? Material.OAK_STAIRS : Material.DEEPSLATE_TILE_STAIRS;
                steps.add(new BuildStep(x, 12 + step, kz0 - 1 + step, roofMat, BlockFace.SOUTH, "BOTTOM", BlockCategory.STRUCTURE));
                steps.add(new BuildStep(x, 12 + step, kz1 + 1 - step, roofMat, BlockFace.NORTH, "BOTTOM", BlockCategory.STRUCTURE));
                // Bịt tam giác đầu hồi
                if (x == kx0 || x == kx1) {
                    for (int fillZ = kz0 + step; fillZ <= kz1 - step; fillZ++) {
                        steps.add(new BuildStep(x, 12 + step, fillZ, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                    }
                }
            }
        }
        steps.add(new BuildStep(kx0 + 4, 15, 0, Material.LANTERN, null, null, BlockCategory.FUNCTIONAL));

        Map<Material, Integer> req = new LinkedHashMap<>();
        req.put(Material.COBBLESTONE, 256);
        req.put(Material.OAK_LOG, 128);
        return new Blueprint("nha_lau_dai", "Lâu Đài Trung Cổ 4 Tháp Canh", req, steps);
    }

    private void addCastleTower(List<BuildStep> steps, int x0, int x1, int z0, int z1, int stoneTopY, boolean hasRedFlag) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean isWall = (x == x0 || x == x1 || z == z0 || z == z1);
                boolean isCorner = (x == x0 || x == x1) && (z == z0 || z == z1);
                for (int y = 0; y <= stoneTopY; y++) {
                    if (isWall) {
                        steps.add(new BuildStep(x, y, z, Material.STONE_BRICKS, null, null, BlockCategory.STRUCTURE));
                    }
                }
                // Sàn chòi gỗ trên đỉnh tháp
                steps.add(new BuildStep(x, stoneTopY, z, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                // 4 trụ gỗ chòi canh
                for (int y = stoneTopY + 1; y <= stoneTopY + 3; y++) {
                    if (isCorner) {
                        steps.add(new BuildStep(x, y, z, Material.STRIPPED_OAK_LOG, null, null, BlockCategory.STRUCTURE));
                    } else if (isWall && y == stoneTopY + 1) {
                        steps.add(new BuildStep(x, y, z, Material.OAK_FENCE, null, null, BlockCategory.FUNCTIONAL));
                    }
                }
            }
        }
        // Mái chóp nhọn Deepslate
        for (int layer = 0; layer <= 2; layer++) {
            for (int x = x0 + layer; x <= x1 - layer; x++) {
                for (int z = z0 + layer; z <= z1 - layer; z++) {
                    steps.add(new BuildStep(x, stoneTopY + 4 + layer, z, Material.DEEPSLATE_TILES, null, null, BlockCategory.STRUCTURE));
                }
            }
        }
        int midX = (x0 + x1) / 2;
        int midZ = (z0 + z1) / 2;
        for (int py = stoneTopY + 7; py <= stoneTopY + 10; py++) {
            steps.add(new BuildStep(midX, py, midZ, Material.OAK_FENCE, null, null, BlockCategory.FUNCTIONAL));
        }
        if (hasRedFlag) {
            steps.add(new BuildStep(midX, stoneTopY + 10, midZ + 1, Material.RED_WOOL, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(midX, stoneTopY + 10, midZ + 2, Material.RED_WOOL, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(midX, stoneTopY + 9, midZ + 1, Material.RED_WOOL, null, null, BlockCategory.STRUCTURE));
        }
    }

    // =========================================================================
    // 8. NHÀ CÁO NẰM NGỦ (KHUNG VỎ RỖNG CÓ CỬA Ở CHÓP ĐUÔI - 98-100%)
    // =========================================================================
    private Blueprint buildSleepingFoxHouse() {
        List<BuildStep> steps = new ArrayList<>();

        // 1. Đầu cáo (dx = 3..10, dz = -6..1, dy = 0..6) - rỗng bên trong
        for (int x = 3; x <= 10; x++) {
            for (int z = -6; z <= 1; z++) {
                steps.add(new BuildStep(x, -1, z, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                boolean isShell = (x == 3 || x == 10 || z == -6 || z == 1);
                for (int y = 0; y <= 6; y++) {
                    // Chừa lối thông sang thân cáo bên phải (z == 1, x = 7..9, y = 0..2)
                    if (z == 1 && x >= 7 && x <= 9 && y <= 2) continue;

                    if (y == 6 || isShell) {
                        Material mat = Material.ORANGE_CONCRETE;
                        // Má trắng & cằm trắng phía trước
                        if (y <= 1 && (x <= 5 || z == -6 || z == 1)) {
                            mat = Material.WHITE_CONCRETE;
                        }
                        // Đôi mắt đang ngủ trên mặt trước (x = 3, y = 2)
                        if (x == 3 && y == 2) {
                            if (z == -6 || z == 1) mat = Material.WHITE_CONCRETE;
                            else if (z == -5 || z == 0) mat = Material.BLACK_CONCRETE;
                        }
                        steps.add(new BuildStep(x, y, z, mat, null, null, BlockCategory.STRUCTURE));
                    }
                }
            }
        }
        // Đèn trần bên trong đầu cáo
        steps.add(new BuildStep(6, 5, -3, Material.SEA_LANTERN, null, null, BlockCategory.STRUCTURE));

        // 2. Hai tai cáo (dx = 7..8, dy = 7..8)
        for (int earZ : new int[]{-5, -1}) {
            steps.add(new BuildStep(7, 7, earZ, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(7, 7, earZ + 1, Material.PINK_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(8, 7, earZ, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(8, 7, earZ + 1, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(7, 8, earZ, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(7, 8, earZ + 1, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(8, 8, earZ, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(8, 8, earZ + 1, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
        }

        // 3. Mõm cáo nhô ra phía trước (dx = 1..2, dz = -4..-1, dy = 0..2)
        for (int x = 1; x <= 2; x++) {
            for (int z = -4; z <= -1; z++) {
                steps.add(new BuildStep(x, 0, z, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                steps.add(new BuildStep(x, 1, z, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                Material topMat = (x == 1 && (z == -3 || z == -2)) ? Material.BLACK_CONCRETE : Material.ORANGE_CONCRETE;
                steps.add(new BuildStep(x, 2, z, topMat, null, null, BlockCategory.STRUCTURE));
            }
        }

        // 4. Thân cáo cuộn tròn (dx = 7..13, dz = 2..8, dy = 0..5) - rỗng bên trong
        for (int x = 7; x <= 13; x++) {
            for (int z = 2; z <= 8; z++) {
                steps.add(new BuildStep(x, -1, z, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                boolean isShell = (x == 7 || x == 13 || z == 2 || z == 8);
                for (int y = 0; y <= 5; y++) {
                    // Thông sang đầu cáo (x = 7..9, z = 2, y = 0..2)
                    if (z == 2 && x >= 7 && x <= 9 && y <= 2) continue;
                    // Thông sang đuôi cáo (x = 7, z = 6..7, y = 0..2)
                    if (x == 7 && z >= 6 && z <= 7 && y <= 2) continue;

                    if (y == 5 || isShell) {
                        steps.add(new BuildStep(x, y, z, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                    }
                }
            }
        }
        steps.add(new BuildStep(10, 4, 5, Material.SEA_LANTERN, null, null, BlockCategory.STRUCTURE));

        // 5. Đuôi cáo cuộn vòng ra phía trước + chóp trắng có cửa ra vào (dx = 3..6, dz = 3..9, dy = 0..3)
        for (int x = 3; x <= 6; x++) {
            for (int z = 3; z <= 9; z++) {
                Material floorMat = (z <= 5) ? Material.WHITE_CONCRETE : Material.ORANGE_CONCRETE;
                steps.add(new BuildStep(x, -1, z, floorMat, null, null, BlockCategory.STRUCTURE));
                boolean isShell = (x == 3 || x == 6 || z == 3 || z == 9);
                for (int y = 0; y <= 3; y++) {
                    // Thông từ thân vào gốc đuôi (x = 6, z = 6..7, y = 0..2)
                    if (x == 6 && z >= 6 && z <= 7 && y <= 2) continue;
                    // Cửa ra vào ngay chóp trắng phía trước (x = 3, z = 4, y = 0..1)
                    if (x == 3 && z == 4 && y <= 1) continue;

                    if (y == 3 || isShell) {
                        Material tailMat = (z <= 5) ? Material.WHITE_CONCRETE : Material.ORANGE_CONCRETE;
                        steps.add(new BuildStep(x, y, z, tailMat, null, null, BlockCategory.STRUCTURE));
                    }
                }
            }
        }
        steps.add(new BuildStep(3, 0, 4, Material.OAK_DOOR, BlockFace.EAST, "BOTTOM", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(3, 1, 4, Material.OAK_DOOR, BlockFace.EAST, "TOP", BlockCategory.FUNCTIONAL));

        Map<Material, Integer> req = new LinkedHashMap<>();
        req.put(Material.SAND, 160);
        req.put(Material.COBBLESTONE, 128);
        return new Blueprint("nha_cao", "Nhà Cáo Nằm Ngủ (Khung Vỏ Rỗng)", req, steps);
    }

    // =========================================================================
    // 9. NHÀ / TƯỢNG CHÓ SHIBA INU (KHUNG VỎ RỖNG - 96-99%)
    // =========================================================================
    private Blueprint buildShibaInuHouse() {
        List<BuildStep> steps = new ArrayList<>();

        // 1. Thân chó Shiba nằm (dx = 4..12, dz = -3..3, dy = 0..5) - rỗng bên trong
        for (int x = 4; x <= 12; x++) {
            for (int z = -3; z <= 3; z++) {
                steps.add(new BuildStep(x, -1, z, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                boolean isShell = (x == 4 || x == 12 || z == -3 || z == 3);
                for (int y = 0; y <= 5; y++) {
                    // Chừa cửa ra vào phía sau lưng (x = 12, z = 0, y = 0..1)
                    if (x == 12 && z == 0 && y <= 1) continue;
                    // Chừa thông trần lên bên trong đầu chó (x = 5..8, z = -2..2, y = 5)
                    if (y == 5 && x >= 5 && x <= 8 && Math.abs(z) <= 2) continue;

                    if (y == 5 || isShell) {
                        Material mat = (x <= 5 && y <= 3 && Math.abs(z) <= 2) ? Material.WHITE_CONCRETE : Material.ORANGE_CONCRETE;
                        steps.add(new BuildStep(x, y, z, mat, null, null, BlockCategory.STRUCTURE));
                    }
                }
            }
        }
        steps.add(new BuildStep(12, 0, 0, Material.OAK_DOOR, BlockFace.WEST, "BOTTOM", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(12, 1, 0, Material.OAK_DOOR, BlockFace.WEST, "TOP", BlockCategory.FUNCTIONAL));

        // 2. Đầu chó Shiba (dx = 3..9, dz = -3..3, dy = 3..9) - rỗng bên trong
        for (int x = 3; x <= 9; x++) {
            for (int z = -3; z <= 3; z++) {
                boolean isShell = (x == 3 || x == 9 || z == -3 || z == 3);
                for (int y = 3; y <= 9; y++) {
                    if (y == 9 || isShell) {
                        Material mat = Material.ORANGE_CONCRETE;
                        // Má trắng & hàm dưới trắng
                        if (y <= 5 && (x <= 5 || Math.abs(z) == 3 && x <= 6)) {
                            mat = Material.WHITE_CONCRETE;
                        }
                        // Đốm trắng giữa trán & đôi mắt đen trên mặt trước (x = 3)
                        if (x == 3 && y == 6) {
                            if (z == 0) mat = Material.WHITE_CONCRETE;
                            else if (Math.abs(z) == 2) mat = Material.BLACK_CONCRETE;
                        }
                        if (x == 3 && y == 7 && z == 0) {
                            mat = Material.WHITE_CONCRETE;
                        }
                        steps.add(new BuildStep(x, y, z, mat, null, null, BlockCategory.STRUCTURE));
                    }
                }
            }
        }
        steps.add(new BuildStep(6, 8, 0, Material.SEA_LANTERN, null, null, BlockCategory.STRUCTURE));

        // Hai tai nhọn trên đỉnh đầu (dx = 6..7, dy = 10..11)
        for (int earZ : new int[]{-3, 2}) {
            for (int x = 6; x <= 7; x++) {
                for (int dz = 0; dz <= 1; dz++) {
                    steps.add(new BuildStep(x, 10, earZ + dz, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                    steps.add(new BuildStep(x, 11, earZ + dz, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                }
            }
        }

        // Mõm trắng & mũi đen (dx = 1..2, dz = -1..1, dy = 4..5)
        for (int x = 1; x <= 2; x++) {
            for (int z = -1; z <= 1; z++) {
                steps.add(new BuildStep(x, 4, z, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                Material topMat = (x == 1 && z == 0) ? Material.BLACK_CONCRETE : Material.WHITE_CONCRETE;
                steps.add(new BuildStep(x, 5, z, topMat, null, null, BlockCategory.STRUCTURE));
            }
        }

        // 3. Hai chân trước duỗi thẳng (dx = 1..3, dy = 0..1)
        for (int pawZ : new int[]{-3, -2, 2, 3}) {
            steps.add(new BuildStep(1, 0, pawZ, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(1, 1, pawZ, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(2, 0, pawZ, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(2, 1, pawZ, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(3, 0, pawZ, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(3, 1, pawZ, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
        }

        // 4. Hai chân sau hai bên hông (dx = 10..12, dz = -4 & 4, dy = 0..1)
        for (int backZ : new int[]{-4, 4}) {
            steps.add(new BuildStep(10, 0, backZ, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(10, 1, backZ, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(11, 0, backZ, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(11, 1, backZ, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(12, 0, backZ, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(12, 1, backZ, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
        }

        // 5. Đuôi cong chóp trắng phía sau (dx = 13..15, dz = -1..1, dy = 4..10)
        for (int z = -1; z <= 1; z++) {
            steps.add(new BuildStep(13, 4, z, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(14, 5, z, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(14, 6, z, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(14, 7, z, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(14, 8, z, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(13, 9, z, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(12, 9, z, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
        }

        Map<Material, Integer> req = new LinkedHashMap<>();
        req.put(Material.SAND, 160);
        req.put(Material.COBBLESTONE, 128);
        return new Blueprint("nha_shiba", "Nhà Tượng Chó Shiba Inu (Khung Vỏ Rỗng)", req, steps);
    }

    // =========================================================================
    // 10. KHU CẮM TRẠI & LỐI ĐI SÂN VƯỜN (80-85%)
    // =========================================================================
    private Blueprint buildCampsiteGarden() {
        List<BuildStep> steps = new ArrayList<>();

        // 1. Nền cỏ & Lối đi đất mòn trung tâm (dx = 2..18, dz = -9..9)
        for (int x = 2; x <= 18; x++) {
            for (int z = -9; z <= 9; z++) {
                int pathCenterZ = (x >= 10) ? -1 : 0;
                int dist = Math.abs(z - pathCenterZ);
                if (dist <= 1) {
                    Material pathMat = ((x + z) % 4 == 0) ? Material.COARSE_DIRT
                            : (((x * 3 + z) % 5 == 0) ? Material.GRAVEL : Material.DIRT_PATH);
                    steps.add(new BuildStep(x, -1, z, pathMat, null, null, BlockCategory.STRUCTURE));
                } else if (dist == 2 && (x + z) % 3 == 0) {
                    steps.add(new BuildStep(x, -1, z, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));
                } else {
                    steps.add(new BuildStep(x, -1, z, Material.GRASS_BLOCK, null, null, BlockCategory.STRUCTURE));
                }
            }
        }

        // 2. Lều gỗ chữ A bên trái lối đi (dx = 5..9, dz = -7..-3)
        for (int x = 5; x <= 9; x++) {
            steps.add(new BuildStep(x, 0, -7, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, 0, -3, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, 0, -6, Material.OAK_STAIRS, BlockFace.SOUTH, "BOTTOM", BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, 1, -6, Material.OAK_STAIRS, BlockFace.SOUTH, "BOTTOM", BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, 2, -5, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, 1, -4, Material.OAK_STAIRS, BlockFace.NORTH, "BOTTOM", BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, 0, -4, Material.OAK_STAIRS, BlockFace.NORTH, "BOTTOM", BlockCategory.STRUCTURE));
        }
        steps.add(new BuildStep(9, 0, -5, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
        steps.add(new BuildStep(9, 1, -5, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
        steps.add(new BuildStep(6, 0, -5, Material.RED_BED, BlockFace.EAST, "HEAD", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(7, 0, -5, Material.RED_BED, BlockFace.EAST, "FOOT", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(5, 1, -5, Material.LANTERN, null, null, BlockCategory.FUNCTIONAL));

        // 3. Khu lửa trại & ghế gỗ nghỉ chân bên phải (dx = 4..8, dz = 4..8)
        steps.add(new BuildStep(6, -1, 6, Material.COARSE_DIRT, null, null, BlockCategory.STRUCTURE));
        steps.add(new BuildStep(6, 0, 6, Material.CAMPFIRE, null, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(4, 0, 6, Material.OAK_STAIRS, BlockFace.EAST, "BOTTOM", BlockCategory.STRUCTURE));
        steps.add(new BuildStep(8, 0, 6, Material.OAK_STAIRS, BlockFace.WEST, "BOTTOM", BlockCategory.STRUCTURE));
        steps.add(new BuildStep(6, 0, 8, Material.OAK_STAIRS, BlockFace.NORTH, "BOTTOM", BlockCategory.STRUCTURE));

        // 4. Đống rơm vàng (Hay Bales) & Bàn chế tạo
        steps.add(new BuildStep(11, 0, -5, Material.HAY_BLOCK, null, null, BlockCategory.STRUCTURE));
        steps.add(new BuildStep(11, 0, -4, Material.HAY_BLOCK, null, null, BlockCategory.STRUCTURE));
        steps.add(new BuildStep(12, 0, -5, Material.HAY_BLOCK, null, null, BlockCategory.STRUCTURE));
        steps.add(new BuildStep(11, 1, -5, Material.HAY_BLOCK, null, null, BlockCategory.STRUCTURE));
        steps.add(new BuildStep(11, 0, 4, Material.CRAFTING_TABLE, null, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(12, 0, 4, Material.CHEST, BlockFace.NORTH, null, BlockCategory.FUNCTIONAL));

        // 5. Ao nước nhỏ có lá súng & mía ở cuối vườn trái (dx = 14..17, dz = -7..-4)
        for (int x = 14; x <= 17; x++) {
            for (int z = -7; z <= -4; z++) {
                boolean isRim = (x == 14 || x == 17 || z == -7 || z == -4);
                if (isRim) {
                    steps.add(new BuildStep(x, -1, z, Material.MOSSY_STONE_BRICKS, null, null, BlockCategory.STRUCTURE));
                } else {
                    steps.add(new BuildStep(x, -2, z, Material.COBBLESTONE, null, null, BlockCategory.STRUCTURE));
                    steps.add(new BuildStep(x, -1, z, Material.WATER, null, null, BlockCategory.FLUID_AND_CROP));
                }
            }
        }
        steps.add(new BuildStep(15, 0, -6, Material.LILY_PAD, null, null, BlockCategory.FLUID_AND_CROP));
        steps.add(new BuildStep(16, 0, -5, Material.LILY_PAD, null, null, BlockCategory.FLUID_AND_CROP));
        steps.add(new BuildStep(14, 0, -6, Material.SUGAR_CANE, null, null, BlockCategory.FLUID_AND_CROP));
        steps.add(new BuildStep(14, 1, -6, Material.SUGAR_CANE, null, null, BlockCategory.FLUID_AND_CROP));

        // 6. Ba cột đèn đường gỗ sồi dọc lối đi
        addGardenLamp(steps, 4, -3, BlockFace.SOUTH);
        addGardenLamp(steps, 10, 3, BlockFace.NORTH);
        addGardenLamp(steps, 16, -3, BlockFace.SOUTH);

        // 7. Bốn cây sồi & bụi hoa trang trí xung quanh
        addOakTree(steps, 3, -8);
        addOakTree(steps, 16, 6);
        addOakTree(steps, 18, -8);
        steps.add(new BuildStep(3, 0, 3, Material.POPPY, null, null, BlockCategory.FLUID_AND_CROP));
        steps.add(new BuildStep(9, 0, 3, Material.DANDELION, null, null, BlockCategory.FLUID_AND_CROP));
        steps.add(new BuildStep(13, 0, -3, Material.POPPY, null, null, BlockCategory.FLUID_AND_CROP));
        steps.add(new BuildStep(8, 0, -2, Material.OAK_LEAVES, null, null, BlockCategory.STRUCTURE));
        steps.add(new BuildStep(9, 0, -2, Material.OAK_LEAVES, null, null, BlockCategory.STRUCTURE));

        Map<Material, Integer> req = new LinkedHashMap<>();
        req.put(Material.OAK_LOG, 64);
        req.put(Material.COBBLESTONE, 48);
        return new Blueprint("nha_cam_trai", "Khu Cắm Trại & Lối Đi Sân Vườn", req, steps);
    }

    private void addGardenLamp(List<BuildStep> steps, int x, int z, BlockFace armDir) {
        steps.add(new BuildStep(x, 0, z, Material.COBBLESTONE_WALL, null, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x, 1, z, Material.OAK_FENCE, null, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x, 2, z, Material.OAK_FENCE, null, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x, 3, z, Material.OAK_FENCE, null, null, BlockCategory.FUNCTIONAL));
        int lz = z + (armDir == BlockFace.SOUTH ? 1 : -1);
        steps.add(new BuildStep(x, 3, lz, Material.OAK_FENCE, null, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(x, 2, lz, Material.LANTERN, null, null, BlockCategory.FUNCTIONAL));
    }

    private void addOakTree(List<BuildStep> steps, int x, int z) {
        for (int y = 0; y <= 3; y++) {
            steps.add(new BuildStep(x, y, z, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                if (!(dx == 0 && dz == 0)) {
                    steps.add(new BuildStep(x + dx, 3, z + dz, Material.OAK_LEAVES, null, null, BlockCategory.STRUCTURE));
                }
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                    steps.add(new BuildStep(x + dx, 4, z + dz, Material.OAK_LEAVES, null, null, BlockCategory.STRUCTURE));
                }
            }
        }
        steps.add(new BuildStep(x, 5, z, Material.OAK_LEAVES, null, null, BlockCategory.STRUCTURE));
    }
}
