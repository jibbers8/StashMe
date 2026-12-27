package com.riftfall.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathNavigateGround;
import net.minecraft.pathfinding.PathPoint;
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

    /** Pushed or stepped off a ledge just as it planned, it would jump at the ledge for ever. */
    @Override
    public void onUpdateNavigation() {
        if (!noPath()) {
            Vec3 next = currentPath.getPosition(theEntity);
            if (next.yCoord - theEntity.posY > 1.9) clearPathEntity();
        }
        super.onUpdateNavigation();
    }

    /** Starts again from the middle of the block it is on and goes through the middle of every other, for a second or two. */
    void careful() {
        if (careful > 0) return;
        careful = 40;
        clearPathEntity();
    }

    /** While careful it sees its way through: every new plan would send it back to the middle of the block it is trying to leave. */
    @Override
    public boolean setPath(PathEntity path, double pace) {
        if (careful > 0 && !noPath()) {
            setSpeed(pace);
            return true;
        }
        if (!super.setPath(path, pace)) return false;
        // Every plan starts with the block it is already on. Going back to the middle of that wastes a step, or walks
        // it off a ledge it only overhangs, or, for a wide body, into whatever it is standing beside.
        if (currentPath.getCurrentPathIndex() == 0 && currentPath.getCurrentPathLength() > 1) {
            PathPoint at = currentPath.getPathPointFromIndex(0);
            if (careful <= 0 || theEntity.width >= 1 || !worldObj.getBlockState(new BlockPos(at.xCoord, at.yCoord - 1, at.zCoord)).getBlock().getMaterial().blocksMovement()) currentPath.incrementPathIndex();
        }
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
        if (dx * dx + dz * dz < .05) currentPath.incrementPathIndex();
        checkForStuck(at);
    }

    /** Bodies wider than a block are planned for two blocks at a time, and for those the corner is right. */
    private AxisAlignedBB narrow() {
        AxisAlignedBB body = theEntity.getEntityBoundingBox();
        if (theEntity.width >= 1) return body;
        double x = theEntity.posX, z = theEntity.posZ, r = theEntity.width * .48;
        // Standing on an edge with its middle over nothing, it starts from whichever corner is still on the floor.
        for (int i = 0; i < 4 && !holds(x, body.minY, z); i++) {
            x = theEntity.posX + (i % 2 == 0 ? r : -r);
            z = theEntity.posZ + (i < 2 ? r : -r);
        }
        theEntity.setEntityBoundingBox(new AxisAlignedBB(x, body.minY, z, x, body.maxY, z));
        return body;
    }

    private boolean holds(double x, double y, double z) {
        return worldObj.getBlockState(new BlockPos(x, y - .1, z)).getBlock().getMaterial().blocksMovement();
    }
}
