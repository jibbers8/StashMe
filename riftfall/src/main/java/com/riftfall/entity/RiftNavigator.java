package com.riftfall.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathNavigateGround;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/**
 * Plans from where an enemy is standing. The game plans from the corner of its body instead, and for one nearly as wide as a
 * block that corner is often in the next block along: inside a wall, or past the edge of a stair. It then walks into it for ever.
 */
final class RiftNavigator extends PathNavigateGround {
    RiftNavigator(EntityLiving mob, World w) {
        super(mob, w);
    }

    @Override
    public PathEntity getPathToPos(BlockPos p) {
        AxisAlignedBB body = narrow();
        PathEntity path = super.getPathToPos(p);
        theEntity.setEntityBoundingBox(body);
        return path;
    }

    @Override
    public PathEntity getPathToEntityLiving(Entity e) {
        AxisAlignedBB body = narrow();
        PathEntity path = super.getPathToEntityLiving(e);
        theEntity.setEntityBoundingBox(body);
        return path;
    }

    /** Bodies wider than a block are planned for two blocks at a time, and for those the corner is right. */
    private AxisAlignedBB narrow() {
        AxisAlignedBB body = theEntity.getEntityBoundingBox();
        if (theEntity.width < 1) theEntity.setEntityBoundingBox(new AxisAlignedBB(theEntity.posX, body.minY, theEntity.posZ, theEntity.posX, body.maxY, theEntity.posZ));
        return body;
    }
}
