package com.thoxay;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class StructureLibrary {

    public record StructureInfo(String id, String displayName, String description, List<BuildStep> steps) {}

    private static final Map<String, StructureInfo> STRUCTURES = new LinkedHashMap<>();

    static {
        register(buildWoodenHouse());
        register(buildWatchtower());
        register(buildAutoWheatFarm());
    }

    private static void register(StructureInfo info) {
        STRUCTURES.put(info.id().toLowerCase(), info);
    }

    public static StructureInfo getStructure(String id) {
        return STRUCTURES.get(id.toLowerCase());
    }

    public static Map<String, StructureInfo> getAllStructures() {
        return STRUCTURES;
    }

    // 1. NHA GO SINH TON (5x5x5) - Day du giuong, ruong, lo nung, ban che tao, cua ra vao
    private static StructureInfo buildWoodenHouse() {
        List<BuildStep> steps = new ArrayList<>();

        // Tang Y = 0: San nha
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                boolean isCorner = (x == 0 || x == 4) && (z == 0 || z == 4);
                steps.add(new BuildStep(x, 0, z, isCorner ? Material.OAK_LOG : Material.OAK_PLANKS));
            }
        }

        // Tang Y = 1: Tuong thap & Noi that
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                boolean isEdge = (x == 0 || x == 4 || z == 0 || z == 4);
                boolean isCorner = (x == 0 || x == 4) && (z == 0 || z == 4);
                if (!isEdge) continue;

                if (isCorner) {
                    steps.add(new BuildStep(x, 1, z, Material.OAK_LOG));
                } else if (x == 2 && z == 0) {
                    steps.add(new BuildStep(x, 1, z, Material.OAK_DOOR, BlockFace.NORTH, "DOOR_BOTTOM"));
                } else {
                    steps.add(new BuildStep(x, 1, z, Material.BIRCH_PLANKS));
                }
            }
        }
        // Noi that tang 1
        steps.add(new BuildStep(1, 1, 3, Material.RED_BED, BlockFace.SOUTH, "BED_HEAD"));
        steps.add(new BuildStep(1, 1, 2, Material.RED_BED, BlockFace.SOUTH, "BED_FOOT"));
        steps.add(new BuildStep(3, 1, 3, Material.BARREL));
        steps.add(new BuildStep(3, 1, 2, Material.FURNACE, BlockFace.WEST));
        steps.add(new BuildStep(3, 1, 1, Material.CRAFTING_TABLE));

        // Tang Y = 2: Tuong cao & Cua so kinh
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                boolean isEdge = (x == 0 || x == 4 || z == 0 || z == 4);
                boolean isCorner = (x == 0 || x == 4) && (z == 0 || z == 4);
                if (!isEdge) continue;

                if (isCorner) {
                    steps.add(new BuildStep(x, 2, z, Material.OAK_LOG));
                } else if (x == 2 && z == 0) {
                    steps.add(new BuildStep(x, 2, z, Material.OAK_DOOR, BlockFace.NORTH, "DOOR_TOP"));
                } else if ((z == 0 && (x == 1 || x == 3))
                        || (z == 4 && x == 2)
                        || (x == 0 && z == 2)
                        || (x == 4 && z == 2)) {
                    steps.add(new BuildStep(x, 2, z, Material.GLASS_PANE));
                } else {
                    steps.add(new BuildStep(x, 2, z, Material.BIRCH_PLANKS));
                }
            }
        }
        steps.add(new BuildStep(3, 2, 3, Material.LANTERN));

        // Tang Y = 3: Tran nha & Vien mai
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                boolean isEdge = (x == 0 || x == 4 || z == 0 || z == 4);
                steps.add(new BuildStep(x, 3, z, isEdge ? Material.SPRUCE_PLANKS : Material.OAK_PLANKS));
            }
        }

        // Tang Y = 4: Chop mai
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                steps.add(new BuildStep(x, 4, z, Material.SPRUCE_SLAB));
            }
        }

        steps.sort(Comparator.comparingInt(BuildStep::dy));
        return new StructureInfo("nhago", "Nhà Gỗ Sinh Tồn", "5x5x5 - Có sẵn giường, bàn chế tạo, lò nung, thùng đồ", steps);
    }

    // 2. THAP CANH DA (5x5x9) - Co thang leo len dai quan sat va den long
    private static StructureInfo buildWatchtower() {
        List<BuildStep> steps = new ArrayList<>();

        // Y = 0: Mong thap 5x5
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                steps.add(new BuildStep(x, 0, z, Material.COBBLESTONE));
            }
        }

        // Y = 1..5: Than thap 3x3 (x=1..3, z=1..3)
        for (int y = 1; y <= 5; y++) {
            for (int x = 1; x <= 3; x++) {
                for (int z = 1; z <= 3; z++) {
                    boolean isEdge = (x == 1 || x == 3 || z == 1 || z == 3);
                    boolean isCorner = (x == 1 || x == 3) && (z == 1 || z == 3);
                    if (!isEdge) continue;

                    // Chua cua vao o (2,1,1) va (2,2,1)
                    if (x == 2 && z == 1 && (y == 1 || y == 2)) continue;

                    steps.add(new BuildStep(x, y, z, isCorner ? Material.STONE_BRICKS : Material.COBBLESTONE));
                }
            }
            // Thang leo ben trong ap tuong sau
            steps.add(new BuildStep(2, y, 2, Material.LADDER, BlockFace.NORTH));
        }

        // Y = 6: San dai quan sat 5x5
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                if (x == 2 && z == 2) continue; // Lo chui len thang
                steps.add(new BuildStep(x, 6, z, Material.STONE_BRICKS));
            }
        }
        // Tru do thang tang 6 + thang cuoi
        steps.add(new BuildStep(2, 6, 3, Material.STONE_BRICKS));
        steps.add(new BuildStep(2, 6, 2, Material.LADDER, BlockFace.NORTH));

        // Y = 7 & 8: Lan can + Den long 4 goc
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                boolean isEdge = (x == 0 || x == 4 || z == 0 || z == 4);
                boolean isCorner = (x == 0 || x == 4) && (z == 0 || z == 4);
                if (!isEdge) continue;

                if (isCorner) {
                    steps.add(new BuildStep(x, 7, z, Material.OAK_FENCE));
                    steps.add(new BuildStep(x, 8, z, Material.LANTERN));
                } else {
                    steps.add(new BuildStep(x, 7, z, Material.COBBLESTONE_WALL));
                }
            }
        }

        steps.sort(Comparator.comparingInt(BuildStep::dy));
        return new StructureInfo("thapcanh", "Tháp Canh Đá", "5x5x9 - Có thang leo nội bộ và đài quan sát 4 góc đèn", steps);
    }

    // 3. FARM LUA TU DONG (9x10) - Bam nut xa nuoc thu hoach ve ruong
    private static StructureInfo buildAutoWheatFarm() {
        List<BuildStep> steps = new ArrayList<>();

        // Y = 0: Nen dat & Mang thu hoach phia truoc (z = 0)
        for (int x = 0; x <= 8; x++) {
            for (int z = 1; z <= 9; z++) {
                steps.add(new BuildStep(x, 0, z, Material.DIRT));
            }
            if (x == 4) {
                steps.add(new BuildStep(x, 0, 0, Material.CHEST, BlockFace.NORTH));
            } else if (x == 3) {
                steps.add(new BuildStep(x, 0, 0, Material.HOPPER, BlockFace.EAST));
            } else if (x == 5) {
                steps.add(new BuildStep(x, 0, 0, Material.HOPPER, BlockFace.WEST));
            } else {
                steps.add(new BuildStep(x, 0, 0, Material.COBBLESTONE));
            }
        }

        // Y = 1: Vien da & Dat ruong am
        for (int x = 0; x <= 8; x++) {
            for (int z = 1; z <= 9; z++) {
                boolean isBorder = (x == 0 || x == 8 || z == 9);
                if (isBorder) {
                    steps.add(new BuildStep(x, 1, z, Material.COBBLESTONE));
                } else if (x == 4 && z == 5) {
                    steps.add(new BuildStep(x, 1, z, Material.WATER));
                } else {
                    steps.add(new BuildStep(x, 1, z, Material.FARMLAND, null, "MOIST_FARMLAND"));
                }
            }
        }

        // Y = 2: Cay lua chin & May phan phat nuoc
        for (int x = 1; x <= 7; x++) {
            for (int z = 1; z <= 8; z++) {
                if (x == 4 && z == 5) continue;
                steps.add(new BuildStep(x, 2, z, Material.WHEAT, null, "MAX_AGE"));
            }
        }
        steps.add(new BuildStep(4, 2, 9, Material.DISPENSER, BlockFace.NORTH, "WATER_DISPENSER"));
        steps.add(new BuildStep(4, 3, 9, Material.STONE_BUTTON, null, "FLOOR_BUTTON"));

        steps.sort(Comparator.comparingInt(BuildStep::dy));
        return new StructureInfo("farmlua", "Farm Lúa Tự Động", "9x10 - Bấm nút phía sau để xả nước thu hoạch lúa vào rương", steps);
    }
}
