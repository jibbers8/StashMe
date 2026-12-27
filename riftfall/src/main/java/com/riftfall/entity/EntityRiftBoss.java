package com.riftfall.entity;

import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** One of the three. Tracked from further off, bigger than anything that has to fit through a door, and slower to go. */
public class EntityRiftBoss extends EntityRiftMob {
    /** Which half of the fight it is in. The body looks different in the second. */
    private static final int DW_PHASE = 21;
    public static final int DEATH = 116;
    /** What can be hit, by kind: as much of it as stands up. What walks and finds its way is only as wide as MobKind says. */
    private static final float[][] BODY = {{3.3f, 6.6f}, {3.4f, 5.6f}, {3.5f, 8.2f}};

    public EntityRiftBoss(World w) {
        super(w);
        ignoreFrustumCheck = true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(DW_PHASE, (byte) 1);
    }

    @Override
    protected MobBrain createBrain() {
        return new BossBrain(this);
    }

    public int phase() {
        return dataWatcher.getWatchableObjectByte(DW_PHASE);
    }

    void phase(int p) {
        dataWatcher.updateObject(DW_PHASE, (byte) p);
    }

    /** From the middle of it to the outside. */
    public double girth() {
        return body()[0] / 2;
    }

    private float[] body() {
        return BODY[kind == MobKind.GRAVEWARDEN ? 0 : kind == MobKind.FORGEMASTER ? 1 : 2];
    }

    @Override
    protected void setSize(float w, float h) {
        // The game asks for a size once before there is a kind to ask about.
        if (kind == null || !kind.boss()) super.setSize(w, h);
        else super.setSize(body()[0] * sizeMul, body()[1] * sizeMul);
    }

    @Override
    public void moveEntity(double x, double y, double z) {
        double in = Math.max(0, (body()[0] - kind.width) / 2);
        // Asked for in the middle of a tick it is narrow already, see below.
        if (getEntityBoundingBox().maxX - getEntityBoundingBox().minX < kind.width + .1) in = 0;
        setEntityBoundingBox(getEntityBoundingBox().expand(-in, 0, -in));
        super.moveEntity(x, y, z);
        setEntityBoundingBox(getEntityBoundingBox().expand(in, 0, in));
    }

    /** It thinks and walks narrow, or it would never plan a way past a pillar. */
    @Override
    public void onLivingUpdate() {
        if (worldObj.isRemote || brain == null) {
            super.onLivingUpdate();
            return;
        }
        if (arriving > 0 && getHealth() > 0) ((BossBrain) brain).arriving(kind.arrive - arriving);
        float wide = width;
        width = kind.width;
        try {
            super.onLivingUpdate();
        } finally {
            width = wide;
        }
        setPosition(posX, posY, posZ);
    }

    /** It looks out from about where its middle is, not from up among whatever hangs from the ceiling. */
    @Override
    public float getEyeHeight() {
        return 3.4f;
    }

    @Override
    public int deathTicks() {
        return DEATH;
    }

    @Override
    protected void onDeathUpdate() {
        super.onDeathUpdate();
        if (!worldObj.isRemote && !isDead && brain != null) ((BossBrain) brain).dying(deathTime);
    }

    /** Too tall to be heard from its feet. */
    @Override
    protected float getSoundVolume() {
        return 2;
    }

    /** They bring enough light with them to be seen by, whatever the room is like. */
    @Override
    @SideOnly(Side.CLIENT)
    public int getBrightnessForRender(float partial) {
        int b = super.getBrightnessForRender(partial);
        return b & 0xFF0000 | Math.max(b & 0xFFFF, 11 << 4);
    }
}
