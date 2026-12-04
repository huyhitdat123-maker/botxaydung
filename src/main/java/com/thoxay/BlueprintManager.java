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
        blueprints.put("biet_thu_hien_dai", buildModern16x16VillaWithGardens());
        blueprints.put("nha_go_co_dien", buildRusticLShapedCottage());
        blueprints.put("nha_tren_cay", buildUltimateTreehouse());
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
                steps.add(new BuildStep(x0 - 1 + step, 4 + step, z, Material.OAK_STAIRS, BlockFace.EAST, "BOTTOM", BlockCategory.STRUCTURE));
                steps.add(new BuildStep(x1 + 1 - step, 4 + step, z, Material.OAK_STAIRS, BlockFace.WEST, "BOTTOM", BlockCategory.STRUCTURE));
            }
            for (int fx = x0 + step; fx <= x1 - step; fx++) {
                steps.add(new BuildStep(fx, 4 + step, z0, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                steps.add(new BuildStep(fx, 4 + step, z1, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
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
    // 5. BIỆT THỰ ĐÁ GỖ 2 TẦNG 9x9 CÓ BAN CÔNG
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
                if (step < 4) {
                    steps.add(new BuildStep(x0 - 1 + step, 9 + step, z, Material.OAK_STAIRS, BlockFace.EAST, "BOTTOM", BlockCategory.STRUCTURE));
                    steps.add(new BuildStep(x1 + 1 - step, 9 + step, z, Material.OAK_STAIRS, BlockFace.WEST, "BOTTOM", BlockCategory.STRUCTURE));
                } else {
                    steps.add(new BuildStep(7, 9 + step, z, Material.OAK_SLAB, null, "BOTTOM", BlockCategory.STRUCTURE));
                }
            }
            if (step < 4) {
                for (int fx = x0 + step; fx <= x1 - step; fx++) {
                    steps.add(new BuildStep(fx, 9 + step, z0, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                    steps.add(new BuildStep(fx, 9 + step, z1, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                }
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
    // 6. NHÀ HIỆN ĐẠI 3 TẦNG LỆCH + 2 XÍCH ĐU (KHUNG VỎ TRỐNG)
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
    // 7. LÂU ĐÀI TRUNG CỔ 4 THÁP CANH + HÀO NƯỚC (KHUNG VỎ TRỐNG)
    // =========================================================================
    private Blueprint buildMedievalCastle() {
        List<BuildStep> steps = new ArrayList<>();
        int xMin = 4, xMax = 24, zMin = -10, zMax = 10;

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

        for (int x = xMin; x <= xMax; x++) {
            for (int z = zMin; z <= zMax; z++) {
                boolean isPerimeter = (x == xMin || x == xMax || z == zMin || z == zMax);
                if (!isPerimeter) continue;
                for (int y = 0; y <= 5; y++) {
                    if (x == xMin && Math.abs(z) <= 1 && y <= 3) continue;
                    steps.add(new BuildStep(x, y, z, Material.STONE_BRICKS, null, null, BlockCategory.STRUCTURE));
                }
                if ((x + z) % 2 == 0) {
                    BlockFace outFace = (x == xMin) ? BlockFace.EAST
                            : (x == xMax) ? BlockFace.WEST
                            : (z == zMin) ? BlockFace.SOUTH
                            : BlockFace.NORTH;
                    steps.add(new BuildStep(x, 6, z, Material.STONE_BRICK_STAIRS, outFace, "BOTTOM", BlockCategory.STRUCTURE));
                }
            }
        }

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

        addCastleTower(steps, xMin - 1, xMin + 3, zMin - 1, zMin + 3, 9, false);
        addCastleTower(steps, xMin - 1, xMin + 3, zMax - 3, zMax + 1, 9, false);
        addCastleTower(steps, xMax - 3, xMax + 1, zMin - 1, zMin + 3, 13, true);
        addCastleTower(steps, xMax - 3, xMax + 1, zMax - 3, zMax + 1, 13, true);

        int kx0 = 11, kx1 = 19, kz0 = -5, kz1 = 5;
        for (int x = kx0; x <= kx1; x++) {
            for (int z = kz0; z <= kz1; z++) {
                boolean isCorner = (x == kx0 || x == kx1) && (z == kz0 || z == kz1);
                boolean isWall = (x == kx0 || x == kx1 || z == kz0 || z == kz1);
                steps.add(new BuildStep(x, 6, z, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                for (int y = 0; y <= 11; y++) {
                    if (x == kx0 && Math.abs(z) <= 1 && y <= 2) continue;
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
        for (int step = 0; step <= 5; step++) {
            for (int x = kx0 - 1; x <= kx1 + 1; x++) {
                boolean isGableEdge = (x == kx0 - 1 || x == kx1 + 1);
                Material roofMat = isGableEdge ? Material.OAK_STAIRS : Material.DEEPSLATE_TILE_STAIRS;
                steps.add(new BuildStep(x, 12 + step, kz0 - 1 + step, roofMat, BlockFace.SOUTH, "BOTTOM", BlockCategory.STRUCTURE));
                steps.add(new BuildStep(x, 12 + step, kz1 + 1 - step, roofMat, BlockFace.NORTH, "BOTTOM", BlockCategory.STRUCTURE));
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
                steps.add(new BuildStep(x, stoneTopY, z, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                for (int y = stoneTopY + 1; y <= stoneTopY + 3; y++) {
                    if (isCorner) {
                        steps.add(new BuildStep(x, y, z, Material.STRIPPED_OAK_LOG, null, null, BlockCategory.STRUCTURE));
                    } else if (isWall && y == stoneTopY + 1) {
                        steps.add(new BuildStep(x, y, z, Material.OAK_FENCE, null, null, BlockCategory.FUNCTIONAL));
                    }
                }
            }
        }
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
    // 8. NHÀ CÁO NẰM NGỦ (KHUNG VỎ RỖNG CÓ CỬA Ở CHÓP ĐUÔI)
    // =========================================================================
    private Blueprint buildSleepingFoxHouse() {
        List<BuildStep> steps = new ArrayList<>();

        for (int x = 3; x <= 10; x++) {
            for (int z = -6; z <= 1; z++) {
                steps.add(new BuildStep(x, -1, z, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                boolean isShell = (x == 3 || x == 10 || z == -6 || z == 1);
                for (int y = 0; y <= 6; y++) {
                    if (z == 1 && x >= 7 && x <= 9 && y <= 2) continue;
                    if (y == 6 || isShell) {
                        Material mat = Material.ORANGE_CONCRETE;
                        if (y <= 1 && (x <= 5 || z == -6 || z == 1)) {
                            mat = Material.WHITE_CONCRETE;
                        }
                        if (x == 3 && y == 2) {
                            if (z == -6 || z == 1) mat = Material.WHITE_CONCRETE;
                            else if (z == -5 || z == 0) mat = Material.BLACK_CONCRETE;
                        }
                        steps.add(new BuildStep(x, y, z, mat, null, null, BlockCategory.STRUCTURE));
                    }
                }
            }
        }
        steps.add(new BuildStep(6, 5, -3, Material.SEA_LANTERN, null, null, BlockCategory.STRUCTURE));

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

        for (int x = 1; x <= 2; x++) {
            for (int z = -4; z <= -1; z++) {
                steps.add(new BuildStep(x, 0, z, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                steps.add(new BuildStep(x, 1, z, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                Material topMat = (x == 1 && (z == -3 || z == -2)) ? Material.BLACK_CONCRETE : Material.ORANGE_CONCRETE;
                steps.add(new BuildStep(x, 2, z, topMat, null, null, BlockCategory.STRUCTURE));
            }
        }

        for (int x = 7; x <= 13; x++) {
            for (int z = 2; z <= 8; z++) {
                steps.add(new BuildStep(x, -1, z, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                boolean isShell = (x == 7 || x == 13 || z == 2 || z == 8);
                for (int y = 0; y <= 5; y++) {
                    if (z == 2 && x >= 7 && x <= 9 && y <= 2) continue;
                    if (x == 7 && z >= 6 && z <= 7 && y <= 2) continue;
                    if (y == 5 || isShell) {
                        steps.add(new BuildStep(x, y, z, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                    }
                }
            }
        }
        steps.add(new BuildStep(10, 4, 5, Material.SEA_LANTERN, null, null, BlockCategory.STRUCTURE));

        for (int x = 3; x <= 6; x++) {
            for (int z = 3; z <= 9; z++) {
                Material floorMat = (z <= 5) ? Material.WHITE_CONCRETE : Material.ORANGE_CONCRETE;
                steps.add(new BuildStep(x, -1, z, floorMat, null, null, BlockCategory.STRUCTURE));
                boolean isShell = (x == 3 || x == 6 || z == 3 || z == 9);
                for (int y = 0; y <= 3; y++) {
                    if (x == 6 && z >= 6 && z <= 7 && y <= 2) continue;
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
    // 9. NHÀ / TƯỢNG CHÓ SHIBA INU (KHUNG VỎ RỖNG)
    // =========================================================================
    private Blueprint buildShibaInuHouse() {
        List<BuildStep> steps = new ArrayList<>();

        for (int x = 4; x <= 12; x++) {
            for (int z = -3; z <= 3; z++) {
                steps.add(new BuildStep(x, -1, z, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                boolean isShell = (x == 4 || x == 12 || z == -3 || z == 3);
                for (int y = 0; y <= 5; y++) {
                    if (x == 12 && z == 0 && y <= 1) continue;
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

        for (int x = 3; x <= 9; x++) {
            for (int z = -3; z <= 3; z++) {
                boolean isShell = (x == 3 || x == 9 || z == -3 || z == 3);
                for (int y = 3; y <= 9; y++) {
                    if (y == 9 || isShell) {
                        Material mat = Material.ORANGE_CONCRETE;
                        if (y <= 5 && (x <= 5 || Math.abs(z) == 3 && x <= 6)) {
                            mat = Material.WHITE_CONCRETE;
                        }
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

        for (int earZ : new int[]{-3, 2}) {
            for (int x = 6; x <= 7; x++) {
                for (int dz = 0; dz <= 1; dz++) {
                    steps.add(new BuildStep(x, 10, earZ + dz, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                    steps.add(new BuildStep(x, 11, earZ + dz, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                }
            }
        }

        for (int x = 1; x <= 2; x++) {
            for (int z = -1; z <= 1; z++) {
                steps.add(new BuildStep(x, 4, z, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
                Material topMat = (x == 1 && z == 0) ? Material.BLACK_CONCRETE : Material.WHITE_CONCRETE;
                steps.add(new BuildStep(x, 5, z, topMat, null, null, BlockCategory.STRUCTURE));
            }
        }

        for (int pawZ : new int[]{-3, -2, 2, 3}) {
            steps.add(new BuildStep(1, 0, pawZ, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(1, 1, pawZ, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(2, 0, pawZ, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(2, 1, pawZ, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(3, 0, pawZ, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(3, 1, pawZ, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
        }

        for (int backZ : new int[]{-4, 4}) {
            steps.add(new BuildStep(10, 0, backZ, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(10, 1, backZ, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(11, 0, backZ, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(11, 1, backZ, Material.ORANGE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(12, 0, backZ, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(12, 1, backZ, Material.WHITE_CONCRETE, null, null, BlockCategory.STRUCTURE));
        }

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
    // 10. KHU CẮM TRẠI & LỐI ĐI SÂN VƯỜN
    // =========================================================================
    private Blueprint buildCampsiteGarden() {
        List<BuildStep> steps = new ArrayList<>();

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

        steps.add(new BuildStep(6, -1, 6, Material.COARSE_DIRT, null, null, BlockCategory.STRUCTURE));
        steps.add(new BuildStep(6, 0, 6, Material.CAMPFIRE, null, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(4, 0, 6, Material.OAK_STAIRS, BlockFace.EAST, "BOTTOM", BlockCategory.STRUCTURE));
        steps.add(new BuildStep(8, 0, 6, Material.OAK_STAIRS, BlockFace.WEST, "BOTTOM", BlockCategory.STRUCTURE));
        steps.add(new BuildStep(6, 0, 8, Material.OAK_STAIRS, BlockFace.NORTH, "BOTTOM", BlockCategory.STRUCTURE));

        steps.add(new BuildStep(11, 0, -5, Material.HAY_BLOCK, null, null, BlockCategory.STRUCTURE));
        steps.add(new BuildStep(11, 0, -4, Material.HAY_BLOCK, null, null, BlockCategory.STRUCTURE));
        steps.add(new BuildStep(12, 0, -5, Material.HAY_BLOCK, null, null, BlockCategory.STRUCTURE));
        steps.add(new BuildStep(11, 1, -5, Material.HAY_BLOCK, null, null, BlockCategory.STRUCTURE));
        steps.add(new BuildStep(11, 0, 4, Material.CRAFTING_TABLE, null, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(12, 0, 4, Material.CHEST, BlockFace.NORTH, null, BlockCategory.FUNCTIONAL));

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

        addGardenLamp(steps, 4, -3, BlockFace.SOUTH);
        addGardenLamp(steps, 10, 3, BlockFace.NORTH);
        addGardenLamp(steps, 16, -3, BlockFace.SOUTH);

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

    // =========================================================================
    // 11. BIỆT THỰ HIỆN ĐẠI 2 TẦNG 16x16 + 2 VƯỜN NÔNG TRẠI (VIDEO 1 - 100%)
    // =========================================================================
    private Blueprint buildModern16x16VillaWithGardens() {
        List<BuildStep> steps = new ArrayList<>();

        for (int x = 2; x <= 17; x++) {
            for (int z = -8; z <= 7; z++) {
                boolean isFrontCutout = (x <= 5 && z >= -2 && z <= 1);
                if (isFrontCutout) {
                    if (x >= 4) {
                        steps.add(new BuildStep(x, -1, z, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                    }
                    continue;
                }

                boolean isStairHole = (x >= 13 && x <= 15 && z >= 4 && z <= 6);
                steps.add(new BuildStep(x, -1, z, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                if (!isStairHole) {
                    steps.add(new BuildStep(x, 4, z, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                }
                steps.add(new BuildStep(x, 8, z, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));

                boolean isLeftWingFront = (x == 2 && z >= -8 && z <= -3);
                boolean isRightWingFront = (x == 2 && z >= 2 && z <= 7);
                boolean isCenterEntrance = (x == 6 && z >= -3 && z <= 2);
                boolean isLeftWingInner = (z == -3 && x >= 2 && x <= 6);
                boolean isRightWingInner = (z == 2 && x >= 2 && x <= 6);
                boolean isLeftOuter = (z == -8);
                boolean isRightOuter = (z == 7);
                boolean isBackOuter = (x == 17);

                boolean isPerimeter = isLeftWingFront || isRightWingFront || isCenterEntrance
                        || isLeftWingInner || isRightWingInner || isLeftOuter || isRightOuter || isBackOuter;

                boolean isPillar = ((x == 2 || x == 6) && (z == -8 || z == -3 || z == 2 || z == 7))
                        || (x == 17 && (z == -8 || z == 7));

                if (isPerimeter) {
                    for (int y : new int[]{0, 1, 2, 3, 5, 6, 7}) {
                        if (x == 6 && (z == -1 || z == 0) && (y == 0 || y == 1)) continue;

                        if (isPillar) {
                            steps.add(new BuildStep(x, y, z, Material.QUARTZ_PILLAR, null, null, BlockCategory.STRUCTURE));
                        } else if (y == 0 || y == 5) {
                            steps.add(new BuildStep(x, y, z, Material.STONE_BRICKS, null, null, BlockCategory.STRUCTURE));
                        } else {
                            boolean isWindowY = (y == 1 || y == 2 || y == 6 || y == 7);
                            boolean isWindowPos = (isLeftWingFront && (z == -6 || z == -5))
                                    || (isRightWingFront && (z == 4 || z == 5))
                                    || (isCenterEntrance && (z == -1 || z == 0) && y >= 5)
                                    || ((isLeftWingInner || isRightWingInner) && (x == 3 || x == 4))
                                    || ((isLeftOuter || isRightOuter) && (x >= 9 && x <= 13))
                                    || (isBackOuter && ((z >= -5 && z <= -3) || (z >= 2 && z <= 4)));
                            if (isWindowY && isWindowPos) {
                                steps.add(new BuildStep(x, y, z, Material.GLASS_PANE, null, null, BlockCategory.STRUCTURE));
                            } else {
                                steps.add(new BuildStep(x, y, z, Material.SMOOTH_QUARTZ, null, null, BlockCategory.STRUCTURE));
                            }
                        }
                    }
                    steps.add(new BuildStep(x, 4, z, Material.STONE_BRICKS, null, null, BlockCategory.STRUCTURE));
                    steps.add(new BuildStep(x, 9, z, Material.SMOOTH_QUARTZ, null, null, BlockCategory.STRUCTURE));
                }
            }
        }

        for (int x = 1; x <= 18; x++) {
            for (int z = -9; z <= 8; z++) {
                boolean insideU = (x >= 2 && x <= 17 && z >= -8 && z <= 7 && !(x <= 5 && z >= -2 && z <= 1));
                boolean inFrontCutout = (x <= 4 && z >= -1 && z <= 0);
                if (insideU || inFrontCutout) continue;

                boolean onEaveRing = (x == 1 && (z <= -2 || z >= 1))
                        || (x == 18)
                        || (z == -9)
                        || (z == 8)
                        || (x == 5 && z >= -2 && z <= 1)
                        || ((z == -2 || z == 1) && x >= 1 && x <= 5);
                if (onEaveRing) {
                    steps.add(new BuildStep(x, 9, z, Material.SMOOTH_QUARTZ_SLAB, null, "BOTTOM", BlockCategory.STRUCTURE));
                }
            }
        }
        for (int x = 4; x <= 5; x++) {
            for (int z = -2; z <= 1; z++) {
                steps.add(new BuildStep(x, 4, z, Material.SMOOTH_QUARTZ_SLAB, null, "TOP", BlockCategory.STRUCTURE));
            }
        }
        for (int[] c : new int[][]{{2, -8}, {2, -3}, {2, 2}, {2, 7}, {6, -8}, {6, 7}, {17, -8}, {17, 7}}) {
            steps.add(new BuildStep(c[0], 9, c[1], Material.SEA_LANTERN, null, null, BlockCategory.STRUCTURE));
        }

        steps.add(new BuildStep(6, 0, -1, Material.OAK_DOOR, BlockFace.EAST, "BOTTOM", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(6, 1, -1, Material.OAK_DOOR, BlockFace.EAST, "TOP", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(6, 0, 0, Material.OAK_DOOR, BlockFace.EAST, "BOTTOM", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(6, 1, 0, Material.OAK_DOOR, BlockFace.EAST, "TOP", BlockCategory.FUNCTIONAL));

        for (int i = 0; i < 4; i++) {
            steps.add(new BuildStep(12 + i, i, 6, Material.OAK_STAIRS, BlockFace.EAST, "BOTTOM", BlockCategory.STRUCTURE));
        }

        steps.add(new BuildStep(15, 0, -1, Material.RED_BED, BlockFace.SOUTH, "HEAD", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(14, 0, -1, Material.RED_BED, BlockFace.SOUTH, "FOOT", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(15, 0, 0, Material.RED_BED, BlockFace.SOUTH, "HEAD", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(14, 0, 0, Material.RED_BED, BlockFace.SOUTH, "FOOT", BlockCategory.FUNCTIONAL));
        for (int z = -2; z <= 1; z++) {
            steps.add(new BuildStep(16, 0, z, Material.SMOOTH_QUARTZ, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(16, 1, z, Material.SMOOTH_QUARTZ_SLAB, null, "BOTTOM", BlockCategory.STRUCTURE));
        }
        steps.add(new BuildStep(16, 1, -2, Material.LANTERN, null, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(16, 1, 1, Material.LANTERN, null, null, BlockCategory.FUNCTIONAL));

        for (int z : new int[]{-5, -4, -3, 2, 3, 4}) {
            for (int y = 0; y <= 2; y++) {
                steps.add(new BuildStep(16, y, z, Material.BARREL, BlockFace.WEST, null, BlockCategory.FUNCTIONAL));
            }
        }
        for (int z : new int[]{-7, 6}) {
            steps.add(new BuildStep(16, 0, z, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(16, 1, z, Material.OAK_LEAVES, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(16, 2, z, Material.OAK_LEAVES, null, null, BlockCategory.STRUCTURE));
        }
        for (int x = 11; x <= 13; x++) {
            for (int z = -2; z <= 1; z++) {
                steps.add(new BuildStep(x, 0, z, Material.RED_CARPET, null, null, BlockCategory.FUNCTIONAL));
            }
        }
        for (int x = 4; x <= 6; x++) {
            for (int z : new int[]{-6, -5, 4, 5}) {
                steps.add(new BuildStep(x, 0, z, Material.GRAY_CARPET, null, null, BlockCategory.FUNCTIONAL));
            }
        }

        for (int x = -4; x <= 1; x++) {
            for (int z = -8; z <= 7; z++) {
                boolean isLeftGarden = (z >= -8 && z <= -3);
                boolean isRightGarden = (z >= 2 && z <= 7);
                if (!isLeftGarden && !isRightGarden) continue;

                boolean isBorder = (x == -4) || (z == -8) || (z == -3) || (z == 2) || (z == 7);
                if (isBorder) {
                    steps.add(new BuildStep(x, -1, z, Material.STONE_BRICKS, null, null, BlockCategory.STRUCTURE));
                } else if (x == -1 && (z == -6 || z == 5)) {
                    steps.add(new BuildStep(x, -1, z, Material.WATER, null, null, BlockCategory.FLUID_AND_CROP));
                    steps.add(new BuildStep(x, 0, z, Material.OAK_SLAB, null, "BOTTOM", BlockCategory.FUNCTIONAL));
                } else {
                    steps.add(new BuildStep(x, -1, z, Material.FARMLAND, null, null, BlockCategory.FUNCTIONAL));
                    Material crop = isLeftGarden ? Material.POTATOES : Material.WHEAT;
                    steps.add(new BuildStep(x, 0, z, crop, null, null, BlockCategory.FLUID_AND_CROP));
                }
            }
        }
        for (int x = 2; x <= 3; x++) {
            for (int z = -2; z <= 1; z++) {
                steps.add(new BuildStep(x, -1, z, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
            }
        }
        steps.add(new BuildStep(1, -1, -1, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
        steps.add(new BuildStep(1, -1, 0, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
        steps.add(new BuildStep(1, 0, -1, Material.LANTERN, null, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(1, 0, 0, Material.LANTERN, null, null, BlockCategory.FUNCTIONAL));

        for (int x = -4; x <= 18; x++) {
            steps.add(new BuildStep(x, 0, -9, Material.OAK_LEAVES, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, 0, 8, Material.OAK_LEAVES, null, null, BlockCategory.STRUCTURE));
        }
        for (int z = -9; z <= 8; z++) {
            steps.add(new BuildStep(18, 0, z, Material.OAK_LEAVES, null, null, BlockCategory.STRUCTURE));
        }

        Map<Material, Integer> req = new LinkedHashMap<>();
        req.put(Material.COBBLESTONE, 192);
        req.put(Material.OAK_LOG, 128);
        return new Blueprint("biet_thu_hien_dai", "Biệt Thự Hiện Đại 2 Tầng 16x16 + 2 Vườn", req, steps);
    }

    // =========================================================================
    // 12. NHÀ GỖ CỔ ĐIỂN CHỮ L 2 TẦNG MÁI NGÓI DEEPSLATE (VIDEO 2 - 100%)
    // =========================================================================
    private Blueprint buildRusticLShapedCottage() {
        List<BuildStep> steps = new ArrayList<>();

        for (int x = 2; x <= 14; x++) {
            for (int z = -5; z <= 5; z++) {
                boolean isFrontRightCutout = (x <= 5 && z >= 2);
                if (isFrontRightCutout) continue;

                boolean isStairHole = (x >= 7 && x <= 10 && z == -4);
                steps.add(new BuildStep(x, -1, z, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                if (!isStairHole) {
                    steps.add(new BuildStep(x, 4, z, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                }
                steps.add(new BuildStep(x, 8, z, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));

                boolean isWall = (x == 2 && z <= 1)
                        || (x == 6 && z >= 1)
                        || (x == 14)
                        || (z == -5)
                        || (z == 1 && x <= 6)
                        || (z == 5 && x >= 6);

                boolean isPillar = ((x == 2 || x == 6 || x == 10 || x == 14) && z == -5)
                        || ((x == 2 || x == 6) && z == 1)
                        || ((x == 6 || x == 10 || x == 14) && z == 5)
                        || (x == 14 && z == 0);

                if (isWall) {
                    for (int y : new int[]{0, 1, 2, 3, 5, 6, 7}) {
                        if (x == 2 && z == -2 && (y == 0 || y == 1)) continue;

                        if (isPillar) {
                            steps.add(new BuildStep(x, y, z, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
                        } else if (y == 3 || y == 7) {
                            steps.add(new BuildStep(x, y, z, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                        } else if (y <= 2) {
                            boolean isWin1 = (y == 1 || y == 2) && (
                                    (z == -5 && (x == 4 || x == 8 || x == 12))
                                            || (z == 5 && (x == 8 || x == 12))
                                            || (x == 14 && (z == -3 || z == -2 || z == 2 || z == 3))
                                            || (x == 6 && z == 3)
                            );
                            steps.add(new BuildStep(x, y, z, isWin1 ? Material.GLASS_PANE : Material.STONE_BRICKS, null, null, BlockCategory.STRUCTURE));
                        } else {
                            boolean isWin2 = (y == 5 || y == 6) && (
                                    (x == 2 && (z == -3 || z == -1))
                                            || (z == -5 && (x == 4 || x == 8 || x == 12))
                                            || (z == 5 && (x == 8 || x == 12))
                                            || (x == 14 && (z == -3 || z == -2 || z == 2 || z == 3))
                                            || (x == 6 && z == 3)
                            );
                            steps.add(new BuildStep(x, y, z, isWin2 ? Material.GLASS_PANE : Material.STRIPPED_OAK_LOG, null, null, BlockCategory.STRUCTURE));
                        }
                    }
                    steps.add(new BuildStep(x, 4, z, Material.STONE_BRICKS, null, null, BlockCategory.STRUCTURE));
                }
            }
        }

        steps.add(new BuildStep(2, 0, -2, Material.OAK_DOOR, BlockFace.EAST, "BOTTOM", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(2, 1, -2, Material.OAK_DOOR, BlockFace.EAST, "TOP", BlockCategory.FUNCTIONAL));
        for (int z = -3; z <= -1; z++) {
            steps.add(new BuildStep(1, -1, z, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
        }

        for (int x = 3; x <= 13; x++) {
            if (x != 6 && x != 10) {
                steps.add(new BuildStep(x, 0, -6, Material.OAK_LEAVES, null, null, BlockCategory.STRUCTURE));
            }
        }
        for (int x = 7; x <= 13; x++) {
            if (x != 10) {
                steps.add(new BuildStep(x, 0, 6, Material.OAK_LEAVES, null, null, BlockCategory.STRUCTURE));
            }
        }
        steps.add(new BuildStep(2, 0, -4, Material.OAK_LEAVES, null, null, BlockCategory.STRUCTURE));
        steps.add(new BuildStep(2, 0, 0, Material.OAK_LEAVES, null, null, BlockCategory.STRUCTURE));

        for (int[] planter : new int[][]{{1, -3}, {1, -1}, {8, -6}, {12, -6}, {8, 6}, {12, 6}}) {
            steps.add(new BuildStep(planter[0], 4, planter[1], Material.GRASS_BLOCK, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(planter[0], 5, planter[1], Material.POPPY, null, null, BlockCategory.FLUID_AND_CROP));
        }
        steps.add(new BuildStep(1, 6, -5, Material.LANTERN, null, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(1, 6, 1, Material.LANTERN, null, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(6, 6, 6, Material.LANTERN, null, null, BlockCategory.FUNCTIONAL));

        for (int i = 0; i < 4; i++) {
            steps.add(new BuildStep(7 + i, i, -4, Material.OAK_STAIRS, BlockFace.EAST, "BOTTOM", BlockCategory.STRUCTURE));
        }
        steps.add(new BuildStep(3, 5, -3, Material.RED_BED, BlockFace.WEST, "HEAD", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(4, 5, -3, Material.RED_BED, BlockFace.WEST, "FOOT", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(3, 5, -2, Material.RED_BED, BlockFace.WEST, "HEAD", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(4, 5, -2, Material.RED_BED, BlockFace.WEST, "FOOT", BlockCategory.FUNCTIONAL));
        for (int x = 5; x <= 6; x++) {
            for (int z = -3; z <= -2; z++) {
                steps.add(new BuildStep(x, 5, z, Material.RED_CARPET, null, null, BlockCategory.FUNCTIONAL));
            }
        }
        for (int z = 2; z <= 4; z++) {
            steps.add(new BuildStep(13, 5, z, Material.BOOKSHELF, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(13, 6, z, Material.BOOKSHELF, null, null, BlockCategory.STRUCTURE));
        }
        steps.add(new BuildStep(12, 5, 4, Material.BOOKSHELF, null, null, BlockCategory.STRUCTURE));
        steps.add(new BuildStep(11, 5, 4, Material.ANVIL, BlockFace.WEST, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(13, 7, 3, Material.LANTERN, null, null, BlockCategory.FUNCTIONAL));

        for (int step = 0; step <= 4; step++) {
            int zLeft = -6 + step;
            int zRight = 2 - step;
            int yRoof = 8 + step;
            for (int x = 1; x <= 15; x++) {
                boolean isGableEdge = (x == 1 || x == 15);
                Material stairMat = isGableEdge ? Material.SPRUCE_STAIRS : Material.DEEPSLATE_TILE_STAIRS;
                if (step < 4) {
                    steps.add(new BuildStep(x, yRoof, zLeft, stairMat, BlockFace.SOUTH, "BOTTOM", BlockCategory.STRUCTURE));
                    steps.add(new BuildStep(x, yRoof, zRight, stairMat, BlockFace.NORTH, "BOTTOM", BlockCategory.STRUCTURE));
                } else {
                    Material ridgeMat = isGableEdge ? Material.SPRUCE_SLAB : Material.DEEPSLATE_TILE_SLAB;
                    steps.add(new BuildStep(x, yRoof, -2, ridgeMat, null, "BOTTOM", BlockCategory.STRUCTURE));
                }
                if (x == 2 || x == 14) {
                    for (int fillZ = zLeft + 1; fillZ <= zRight - 1; fillZ++) {
                        steps.add(new BuildStep(x, yRoof, fillZ, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                    }
                }
            }
        }

        for (int step = 0; step <= 4; step++) {
            int xFront = 5 + step;
            int xBack = 15 - step;
            int yRoof = 8 + step;
            for (int z = 1; z <= 6; z++) {
                boolean isRightEdge = (z == 6);
                Material stairMat = isRightEdge ? Material.SPRUCE_STAIRS : Material.DEEPSLATE_TILE_STAIRS;
                if (step < 4) {
                    steps.add(new BuildStep(xFront, yRoof, z, stairMat, BlockFace.EAST, "BOTTOM", BlockCategory.STRUCTURE));
                    steps.add(new BuildStep(xBack, yRoof, z, stairMat, BlockFace.WEST, "BOTTOM", BlockCategory.STRUCTURE));
                } else {
                    Material ridgeMat = isRightEdge ? Material.SPRUCE_SLAB : Material.DEEPSLATE_TILE_SLAB;
                    steps.add(new BuildStep(10, yRoof, z, ridgeMat, null, "BOTTOM", BlockCategory.STRUCTURE));
                }
                if (z == 5) {
                    for (int fillX = xFront + 1; fillX <= xBack - 1; fillX++) {
                        steps.add(new BuildStep(fillX, yRoof, z, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                    }
                }
            }
        }

        for (int y = 9; y <= 13; y++) {
            steps.add(new BuildStep(12, y, 3, Material.STONE_BRICKS, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(13, y, 3, Material.STONE_BRICKS, null, null, BlockCategory.STRUCTURE));
        }
        steps.add(new BuildStep(12, 14, 3, Material.CAMPFIRE, null, null, BlockCategory.FUNCTIONAL));

        Map<Material, Integer> req = new LinkedHashMap<>();
        req.put(Material.OAK_LOG, 128);
        req.put(Material.COBBLESTONE, 192);
        return new Blueprint("nha_go_co_dien", "Nhà Gỗ Cổ Điển Chữ L 2 Tầng Mái Ngói", req, steps);
    }

    // =========================================================================
    // 13. SIÊU NHÀ TRÊN CÂY SINH TỒN (ULTIMATE TREEHOUSE - FULL NỘI THẤT + VƯỜN)
    // =========================================================================
    private Blueprint buildUltimateTreehouse() {
        List<BuildStep> steps = new ArrayList<>();
        Material chainMat = resolveChainMaterial();

        // Tâm thân cây đặt tại cx = 14, cz = 0; sàn nhà ở y = 21
        int cx = 14, cz = 0;
        int floorY = 21;

        // 1. Thân cây rỗng lõi 4x4 (x = 13..16, z = -2..1) cao từ y = 0 lên tới y = 36
        for (int y = 0; y <= 36; y++) {
            for (int x = 13; x <= 16; x++) {
                for (int z = -2; z <= 1; z++) {
                    boolean isWall = (x == 13 || x == 16 || z == -2 || z == 1);
                    if (!isWall) continue;
                    // Cửa vào lõi thân cây ở mặt đất (x = 13, z = -1..0, y = 0..1)
                    if (x == 13 && (z == -1 || z == 0) && (y == 0 || y == 1)) continue;
                    steps.add(new BuildStep(x, y, z, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
                }
            }
            // Trục thang leo (Ladder) bên trong lõi thân cây lên tới sàn y = 21
            if (y >= 0 && y <= floorY) {
                steps.add(new BuildStep(15, y, 0, Material.LADDER, BlockFace.WEST, null, BlockCategory.FUNCTIONAL));
            }
        }
        // Rễ cây loe tự nhiên ở chân thân (y = 0..2)
        for (int[] root : new int[][]{{12, -2}, {12, 1}, {17, -2}, {17, 1}, {13, -3}, {16, -3}, {13, 2}, {16, 2}}) {
            steps.add(new BuildStep(root[0], 0, root[1], Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(root[0], 1, root[1], Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
        }

        // 2. Cầu thang xoắn ốc quanh thân cây từ y = 0 lên tới sàn y = 21 (bán kính 2 block quanh thân)
        List<int[]> spiralRing = new ArrayList<>();
        for (int x = 11; x <= 18; x++) spiralRing.add(new int[]{x, -4, 0}); // EAST
        for (int z = -3; z <= 3; z++) spiralRing.add(new int[]{18, z, 1});   // SOUTH
        for (int x = 17; x >= 11; x--) spiralRing.add(new int[]{x, 3, 2});   // WEST
        for (int z = 2; z >= -3; z--) spiralRing.add(new int[]{11, z, 3});   // NORTH

        for (int stepIdx = 0; stepIdx <= 41; stepIdx++) {
            int y = stepIdx / 2;
            if (y > floorY) break;
            int[] pt = spiralRing.get(stepIdx % spiralRing.size());
            int sx = pt[0], sz = pt[1], dir = pt[2];

            int ix = sx + (sx == 11 ? 1 : (sx == 18 ? -1 : 0));
            int iz = sz + (sz == -4 ? 1 : (sz == 3 ? -1 : 0));

            boolean isCornerLanding = (sx == 11 || sx == 18) && (sz == -4 || sz == 3);
            if (isCornerLanding) {
                steps.add(new BuildStep(sx, y, sz, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                steps.add(new BuildStep(ix, y, iz, Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                steps.add(new BuildStep(sx, y + 1, sz, Material.SPRUCE_FENCE, null, null, BlockCategory.FUNCTIONAL));
                steps.add(new BuildStep(sx, y + 2, sz, Material.LANTERN, null, null, BlockCategory.FUNCTIONAL));
            } else {
                BlockFace stairFace = switch (dir) {
                    case 0 -> BlockFace.EAST;
                    case 1 -> BlockFace.SOUTH;
                    case 2 -> BlockFace.WEST;
                    default -> BlockFace.NORTH;
                };
                steps.add(new BuildStep(sx, y, sz, Material.OAK_STAIRS, stairFace, "BOTTOM", BlockCategory.STRUCTURE));
                steps.add(new BuildStep(ix, y, iz, Material.OAK_STAIRS, stairFace, "BOTTOM", BlockCategory.STRUCTURE));
                steps.add(new BuildStep(sx, y + 1, sz, Material.SPRUCE_FENCE, null, null, BlockCategory.FUNCTIONAL));
            }
        }

        // 3. Mặt bằng sàn nhà 3 gian trên cao (y = 21)
        for (int x = 10; x <= 19; x++) {
            for (int z = -12; z <= 11; z++) {
                boolean inCenter = (z >= -5 && z <= 4);
                boolean inWings = (x >= 11 && x <= 18 && (z <= -5 || z >= 4));
                if (!inCenter && !inWings) continue;

                // Chừa lỗ thang leo bên trong thân cây
                if (x >= 14 && x <= 15 && z >= -1 && z <= 0) continue;

                boolean isBeam = (z == -12 || z == -5 || z == 4 || z == 11)
                        || (inCenter && (x == 10 || x == 19))
                        || (inWings && (x == 11 || x == 18));
                steps.add(new BuildStep(x, floorY, z, isBeam ? Material.OAK_LOG : Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                // Đóng trần gỗ kín ở tầng áp mái (y = floorY + 5) để không bị hở khoảng trống mái
                steps.add(new BuildStep(x, floorY + 5, z, isBeam ? Material.OAK_LOG : Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
            }
        }

        // 4. Tường & Cột 3 gian (y = 22..26, trần dầm ở y = 26)
        int[][] pillars = {
                {10, -5}, {10, 4}, {19, -5}, {19, 4},
                {11, -12}, {18, -12}, {11, 11}, {18, 11}
        };
        for (int[] p : pillars) {
            for (int y = floorY + 1; y <= floorY + 5; y++) {
                steps.add(new BuildStep(p[0], y, p[1], Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
            }
        }

        for (int x = 10; x <= 19; x++) {
            steps.add(new BuildStep(x, floorY + 5, -5, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, floorY + 5, 4, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
        }
        for (int z = -5; z <= 4; z++) {
            steps.add(new BuildStep(10, floorY + 5, z, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(19, floorY + 5, z, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
        }
        for (int x = 11; x <= 18; x++) {
            steps.add(new BuildStep(x, floorY + 5, -12, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, floorY + 5, 11, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
        }
        for (int z = -12; z <= -5; z++) {
            steps.add(new BuildStep(11, floorY + 5, z, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(18, floorY + 5, z, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
        }
        for (int z = 4; z <= 11; z++) {
            steps.add(new BuildStep(11, floorY + 5, z, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(18, floorY + 5, z, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
        }

        for (int y = floorY + 1; y <= floorY + 4; y++) {
            Material baseMat = (y == floorY + 1) ? Material.STRIPPED_OAK_LOG : Material.OAK_PLANKS;
            for (int z = -4; z <= 3; z++) {
                if (z >= -1 && z <= 1 && y <= floorY + 3) {
                    if (y == floorY + 3 && (z == -1 || z == 1)) {
                        steps.add(new BuildStep(10, y, z, Material.OAK_STAIRS, z == -1 ? BlockFace.SOUTH : BlockFace.NORTH, "TOP", BlockCategory.STRUCTURE));
                    }
                    continue;
                }
                if ((z == -3 || z == 2) && (y == floorY + 2 || y == floorY + 3)) {
                    steps.add(new BuildStep(10, y, z, Material.GLASS_PANE, null, null, BlockCategory.STRUCTURE));
                } else {
                    steps.add(new BuildStep(10, y, z, baseMat, null, null, BlockCategory.STRUCTURE));
                }
            }
            for (int z = -4; z <= 3; z++) {
                if ((z == -2 || z == -1 || z == 1 || z == 2) && (y == floorY + 2 || y == floorY + 3)) {
                    steps.add(new BuildStep(19, y, z, Material.GLASS_PANE, null, null, BlockCategory.STRUCTURE));
                } else {
                    steps.add(new BuildStep(19, y, z, baseMat, null, null, BlockCategory.STRUCTURE));
                }
            }
            for (int z : new int[]{-5, 4}) {
                for (int x = 12; x <= 17; x++) {
                    if ((x == 14 || x == 15) && y <= floorY + 3) continue;
                    steps.add(new BuildStep(x, y, z, baseMat, null, null, BlockCategory.STRUCTURE));
                }
            }

            for (int z : new int[]{-12, 11}) {
                for (int x = 12; x <= 17; x++) {
                    if ((x == 14 || x == 15) && (y == floorY + 2 || y == floorY + 3)) {
                        steps.add(new BuildStep(x, y, z, Material.GLASS_PANE, null, null, BlockCategory.STRUCTURE));
                    } else {
                        steps.add(new BuildStep(x, y, z, baseMat, null, null, BlockCategory.STRUCTURE));
                    }
                }
            }
            for (int x : new int[]{11, 18}) {
                for (int z : new int[]{-10, -9, -8, -7, -6, 5, 6, 7, 8, 9, 10}) {
                    boolean isWin = ((z == -9 || z == -8 || z == 7 || z == 8) && (y == floorY + 2 || y == floorY + 3));
                    steps.add(new BuildStep(x, y, z, isWin ? Material.GLASS_PANE : baseMat, null, null, BlockCategory.STRUCTURE));
                }
            }
        }

        for (int z : new int[]{-10, -7, -4, 3, 6, 9}) {
            int wx = (z >= -4 && z <= 3) ? 9 : 10;
            steps.add(new BuildStep(wx, floorY + 3, z, Material.LANTERN, null, null, BlockCategory.FUNCTIONAL));
        }

        // 5. Ban công mặt tiền + 2 Vườn treo Lúa Mì (trái) & Cà Rốt (phải)
        for (int x = 6; x <= 9; x++) {
            for (int z = -4; z <= 3; z++) {
                boolean isRim = (x == 6);
                steps.add(new BuildStep(x, floorY, z, isRim ? Material.OAK_LOG : Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                if (isRim && Math.abs(z) >= 2) {
                    steps.add(new BuildStep(x, floorY + 1, z, Material.OAK_FENCE, null, null, BlockCategory.FUNCTIONAL));
                }
            }
        }
        for (int tableZ : new int[]{-3, 2}) {
            steps.add(new BuildStep(8, floorY + 1, tableZ, Material.OAK_FENCE, null, null, BlockCategory.FUNCTIONAL));
            steps.add(new BuildStep(8, floorY + 2, tableZ, Material.OAK_PRESSURE_PLATE, null, null, BlockCategory.FUNCTIONAL));
            steps.add(new BuildStep(8, floorY + 1, tableZ - 1, Material.SPRUCE_STAIRS, BlockFace.SOUTH, "BOTTOM", BlockCategory.STRUCTURE));
            steps.add(new BuildStep(8, floorY + 1, tableZ + 1, Material.SPRUCE_STAIRS, BlockFace.NORTH, "BOTTOM", BlockCategory.STRUCTURE));
        }

        for (int x = 6; x <= 10; x++) {
            for (int z = -12; z <= 11; z++) {
                boolean isLeft = (z >= -12 && z <= -5);
                boolean isRight = (z >= 4 && z <= 11);
                if (!isLeft && !isRight) continue;

                boolean isBorder = (x == 6) || (z == -12) || (z == -5) || (z == 4) || (z == 11);
                if (isBorder) {
                    steps.add(new BuildStep(x, floorY, z, Material.OAK_LOG, null, null, BlockCategory.STRUCTURE));
                    steps.add(new BuildStep(x, floorY + 1, z, Material.OAK_FENCE, null, null, BlockCategory.FUNCTIONAL));
                    if ((x == 6 && (z == -12 || z == -5 || z == 4 || z == 11))) {
                        steps.add(new BuildStep(x, floorY + 2, z, Material.LANTERN, null, null, BlockCategory.FUNCTIONAL));
                    }
                } else if (x == 8 && (z == -8 || z == 7)) {
                    steps.add(new BuildStep(x, floorY, z, Material.WATER, null, null, BlockCategory.FLUID_AND_CROP));
                    steps.add(new BuildStep(x, floorY + 1, z, Material.OAK_SLAB, null, "BOTTOM", BlockCategory.FUNCTIONAL));
                } else {
                    steps.add(new BuildStep(x, floorY, z, Material.FARMLAND, null, null, BlockCategory.FUNCTIONAL));
                    steps.add(new BuildStep(x, floorY + 1, z, isLeft ? Material.WHEAT : Material.CARROTS, null, null, BlockCategory.FLUID_AND_CROP));
                }
            }
        }

        // 6. Hệ mái chữ A đa tầng
        for (int step = 0; step <= 5; step++) {
            int zL = -6 + step;
            int zR = 5 - step;
            int yR = floorY + 5 + step;
            for (int x = 9; x <= 20; x++) {
                boolean isFrame = (x == 9 || x == 20);
                Material stairMat = isFrame ? Material.STONE_BRICK_STAIRS : Material.SPRUCE_STAIRS;
                if (zL < zR) {
                    steps.add(new BuildStep(x, yR, zL, stairMat, BlockFace.SOUTH, "BOTTOM", BlockCategory.STRUCTURE));
                    steps.add(new BuildStep(x, yR, zR, stairMat, BlockFace.NORTH, "BOTTOM", BlockCategory.STRUCTURE));
                }
                if (x == 10 || x == 19) {
                    for (int fz = zL + 1; fz <= zR - 1; fz++) {
                        boolean isGableWin = (fz == -1 || fz == 0) && (step >= 1 && step <= 3);
                        steps.add(new BuildStep(x, yR, fz, isGableWin ? Material.GLASS_PANE : Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                    }
                }
            }
        }
        for (int x = 9; x <= 20; x++) {
            boolean isFrame = (x == 9 || x == 20);
            Material slabMat = isFrame ? Material.STONE_BRICK_SLAB : Material.SPRUCE_SLAB;
            steps.add(new BuildStep(x, floorY + 11, -1, slabMat, null, "BOTTOM", BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, floorY + 11, 0, slabMat, null, "BOTTOM", BlockCategory.STRUCTURE));
        }

        for (int step = 0; step <= 4; step++) {
            int xF = 10 + step;
            int xB = 19 - step;
            int yR = floorY + 5 + step;
            for (int z = -13; z <= 12; z++) {
                if (z >= -4 && z <= 3) continue;
                boolean isOuterFrame = (z == -13 || z == 12);
                Material stairMat = isOuterFrame ? Material.STONE_BRICK_STAIRS : Material.SPRUCE_STAIRS;
                steps.add(new BuildStep(xF, yR, z, stairMat, BlockFace.EAST, "BOTTOM", BlockCategory.STRUCTURE));
                steps.add(new BuildStep(xB, yR, z, stairMat, BlockFace.WEST, "BOTTOM", BlockCategory.STRUCTURE));

                if (z == -12 || z == 11) {
                    for (int fx = xF + 1; fx <= xB - 1; fx++) {
                        boolean isWingWin = (fx == 14 || fx == 15) && (step >= 1 && step <= 2);
                        steps.add(new BuildStep(fx, yR, z, isWingWin ? Material.GLASS_PANE : Material.OAK_PLANKS, null, null, BlockCategory.STRUCTURE));
                    }
                }
            }
        }
        for (int z = -13; z <= 12; z++) {
            if (z >= -4 && z <= 3) continue;
            boolean isOuterFrame = (z == -13 || z == 12);
            Material slabMat = isOuterFrame ? Material.STONE_BRICK_SLAB : Material.SPRUCE_SLAB;
            steps.add(new BuildStep(14, floorY + 10, z, slabMat, null, "BOTTOM", BlockCategory.STRUCTURE));
            steps.add(new BuildStep(15, floorY + 10, z, slabMat, null, "BOTTOM", BlockCategory.STRUCTURE));
        }

        // 7. Tán lá khổng lồ bên trên (y = 33..38) + Dây xích & Đèn lồng rủ xuống quanh hiên
        int canopyBaseY = 33;
        int[] radii = {14, 13, 11, 8, 5};
        for (int layer = 0; layer < radii.length; layer++) {
            int r = radii[layer];
            int y = canopyBaseY + layer;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    if (dist <= r + 0.35) {
                        if (layer == 0 && dist < 8.5) continue;
                        Material leafMat = ((dx + dz + layer) % 4 == 0) ? Material.AZALEA_LEAVES : Material.OAK_LEAVES;
                        steps.add(new BuildStep(cx + dx, y, cz + dz, leafMat, null, null, BlockCategory.STRUCTURE));
                    }
                }
            }
        }

        int[][] hangingLanterns = {
                {3, -7, 3}, {4, -2, 2}, {4, 3, 3}, {6, 9, 2}, {10, 12, 3},
                {16, 13, 2}, {22, 9, 3}, {25, 3, 2}, {25, -4, 3}, {21, -10, 2},
                {15, -13, 3}, {9, -11, 2}
        };
        for (int[] hl : hangingLanterns) {
            int lx = hl[0], lz = hl[1], len = hl[2];
            for (int i = 1; i <= len; i++) {
                steps.add(new BuildStep(lx, canopyBaseY - i, lz, chainMat, null, null, BlockCategory.FUNCTIONAL));
            }
            steps.add(new BuildStep(lx, canopyBaseY - len - 1, lz, Material.LANTERN, null, null, BlockCategory.FUNCTIONAL));
        }

        // 8. FULL NỘI THẤT 3 GIAN (CHỪA SẴN Ô TRỐNG CHO GIÁ TREO GIÁP CỦA BẠN)
        for (int x = 13; x <= 16; x++) {
            steps.add(new BuildStep(x, floorY + 1, -11, Material.BOOKSHELF, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, floorY + 2, -11, Material.BOOKSHELF, null, null, BlockCategory.STRUCTURE));
        }
        for (int z = -10; z <= -8; z++) {
            steps.add(new BuildStep(12, floorY + 1, z, Material.BOOKSHELF, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(12, floorY + 2, z, Material.BOOKSHELF, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(17, floorY + 1, z, Material.BOOKSHELF, null, null, BlockCategory.STRUCTURE));
            steps.add(new BuildStep(17, floorY + 2, z, Material.BOOKSHELF, null, null, BlockCategory.STRUCTURE));
        }
        steps.add(new BuildStep(15, floorY + 1, -9, Material.ENCHANTING_TABLE, null, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(14, floorY + 3, -11, Material.ENDER_CHEST, BlockFace.SOUTH, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(12, floorY + 3, -8, Material.LANTERN, null, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(17, floorY + 3, -8, Material.LANTERN, null, null, BlockCategory.FUNCTIONAL));

        steps.add(new BuildStep(11, floorY + 1, -4, Material.BARREL, BlockFace.UP, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(12, floorY + 1, -4, Material.BARREL, BlockFace.UP, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(11, floorY + 2, -4, Material.ANVIL, BlockFace.SOUTH, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(12, floorY + 2, -4, Material.GRINDSTONE, BlockFace.SOUTH, null, BlockCategory.FUNCTIONAL));

        for (int yOff = 1; yOff <= 3; yOff++) {
            steps.add(new BuildStep(11, floorY + yOff, 2, Material.CHEST, BlockFace.SOUTH, null, BlockCategory.FUNCTIONAL));
            steps.add(new BuildStep(11, floorY + yOff, 3, Material.CHEST, BlockFace.SOUTH, null, BlockCategory.FUNCTIONAL));
            steps.add(new BuildStep(18, floorY + yOff, -4, Material.CHEST, BlockFace.WEST, null, BlockCategory.FUNCTIONAL));
            steps.add(new BuildStep(18, floorY + yOff, -3, Material.CHEST, BlockFace.WEST, null, BlockCategory.FUNCTIONAL));
        }

        steps.add(new BuildStep(17, floorY + 1, 9, Material.RED_BED, BlockFace.WEST, "HEAD", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(16, floorY + 1, 9, Material.RED_BED, BlockFace.WEST, "FOOT", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(17, floorY + 1, 10, Material.RED_BED, BlockFace.WEST, "HEAD", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(16, floorY + 1, 10, Material.RED_BED, BlockFace.WEST, "FOOT", BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(17, floorY + 1, 8, Material.BARREL, BlockFace.UP, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(17, floorY + 2, 8, Material.LANTERN, null, null, BlockCategory.FUNCTIONAL));
        for (int x = 14; x <= 16; x++) {
            for (int z = 8; z <= 10; z++) {
                if (x >= 16 && z >= 9) continue;
                steps.add(new BuildStep(x, floorY + 1, z, Material.RED_CARPET, null, null, BlockCategory.FUNCTIONAL));
            }
        }

        // Kệ ngăn phòng (x = 13..16, z = 7) — ô (16, floorY + 3, 7) để trống sẵn cho Armor Stand
        for (int yOff = 1; yOff <= 4; yOff++) {
            steps.add(new BuildStep(13, floorY + yOff, 7, Material.BARREL, BlockFace.SOUTH, null, BlockCategory.FUNCTIONAL));
        }
        for (int x = 14; x <= 16; x++) {
            steps.add(new BuildStep(x, floorY + 2, 7, Material.SPRUCE_SLAB, null, "TOP", BlockCategory.STRUCTURE));
            steps.add(new BuildStep(x, floorY + 4, 7, Material.SPRUCE_SLAB, null, "TOP", BlockCategory.STRUCTURE));
        }
        steps.add(new BuildStep(14, floorY + 3, 7, Material.CHEST, BlockFace.SOUTH, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(15, floorY + 3, 7, Material.SEA_PICKLE, null, null, BlockCategory.FUNCTIONAL));

        steps.add(new BuildStep(12, floorY + 1, 10, Material.SMITHING_TABLE, null, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(12, floorY + 1, 9, Material.FLETCHING_TABLE, null, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(12, floorY + 1, 8, Material.CRAFTING_TABLE, null, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(12, floorY + 1, 7, Material.FURNACE, BlockFace.EAST, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(12, floorY + 2, 7, Material.BLAST_FURNACE, BlockFace.EAST, null, BlockCategory.FUNCTIONAL));
        steps.add(new BuildStep(12, floorY + 3, 7, Material.SMOKER, BlockFace.EAST, null, BlockCategory.FUNCTIONAL));

        Map<Material, Integer> req = new LinkedHashMap<>();
        req.put(Material.OAK_LOG, 320);
        req.put(Material.COBBLESTONE, 128);
        return new Blueprint("nha_tren_cay", "Siêu Nhà Trên Cây Sinh Tồn (Full Nội Thất)", req, steps);
    }
}
