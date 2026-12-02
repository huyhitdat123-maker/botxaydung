package com.thoxay;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;

public record BuildStep(
        int dx,
        int dy,
        int dz,
        Material material,
        BlockFace facing,
        String extraTag
) {
    public BuildStep(int dx, int dy, int dz, Material material) {
        this(dx, dy, dz, material, null, null);
    }

    public BuildStep(int dx, int dy, int dz, Material material, BlockFace facing) {
        this(dx, dy, dz, material, facing, null);
    }
}
