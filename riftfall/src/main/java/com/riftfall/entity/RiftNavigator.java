package com.riftfall.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathNavigateGround;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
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

    private int careful;

    /** Starts again from the middle of the block it is on and goes through the middle of every other, for a second or two. */
    void careful() {
        if (careful > 0) return;
        careful = 40;
        clearPathEntity();
    }

    /** While careful it sees its way through: every new plan would send it back to the middle of the block it is trying to leave. */
    @Override
    public boolean setPath(PathEntity path, double pace) {
        if (careful <= 0 || noPath()) return super.setPath(path, pace);
        setSpeed(pace);
        return true;
    }

    @Override
    protected void pathFollow() {
        if (careful <= 0) {
            super.pathFollow();
            return;
        }
        careful--;
        Vec3 at = getEntityPosition(), next = currentPath.getPosition(theEntity);
        double dx = next.xCoord - at.xCoord, dz = next.zCoord - at.zCoord;
        if (dx * dx + dz * dz < .05) {
            if (next.yCoord - at.yCoord > 1.3) {
                // It has dropped off the way it was taking.
                careful = 0;
                clearPathEntity();
                return;
            }
            currentPath.incrementPathIndex();
        }
        checkForStuck(at);
    }

    /** Bodies wider than a block are planned for two blocks at a time, and for those the corner is right. */
    private AxisAlignedBB narrow() {
        AxisAlignedBB body = theEntity.getEntityBoundingBox();
        if (theEntity.width < 1) theEntity.setEntityBoundingBox(new AxisAlignedBB(theEntity.posX, body.minY, theEntity.posZ, theEntity.posX, body.maxY, theEntity.posZ));
        return body;
    }
}
