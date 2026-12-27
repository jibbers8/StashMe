package com.riftfall.client.weapon;

import com.riftfall.core.WeaponType;
import com.riftfall.item.ItemRiftWeapon;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;

/**
 * How each weapon is built and held. Heights are model units along the haft from the leading hand's place, matching tools/riftart/weapons.py; everything
 * else is in blocks. Drawn sizes are true to the world, and a good deal less than that on screen, where nothing may stand between the player and the fight.
 */
enum Look {
    OATHBLADE(.95f, .56f, 0, 99, 7, 24, -3, 1.3f, 0xE8573C),
    WORLDSPLITTER(.7f, .74f, 0, 7.6f, 4, 27, -8, 1.6f, 0xF0B060),
    GALEBOW(.8f, .72f, 0, 99, 0, 16, 0, 1, 0xBFE0E4),
    TWIN_FANGS(.62f, .78f, 0, 99, 6, 17, -2, .7f, 0xE2604C),
    CINDER_STAFF(.8f, .6f, 0, 99, 0, 6, -12, .9f, 0xFFA94A),
    STORM_MACE(.72f, .66f, 0, 99, 9, 20, -4, 1.5f, 0xF2EA7A),
    FROSTBRAND(.72f, .72f, -6, 1, 8, 31, 0, .6f, 0xBFEAF6),
    SOUL_SCYTHE(.76f, .68f, 0, 8.6f, 10, 20, -14, 1.9f, 0xC6E86A),
    GRAVEHAMMER(.74f, .66f, 0, 7, 12, 26, -6, 2.2f, 0xFFB45C),
    VOID_REPEATER(.76f, .62f, 0, 99, 14, 20, 0, 1, 0xB79BE0),
    STARWAND(.7f, .7f, 0, 99, 6, 18, -5, .8f, 0xDDF07E);

    static final int TIERS = 4;
    private static final Look[] ALL = values();

    /** Blocks per sixteen model units, in the world and as a share of that on screen. */
    final float scale, near;
    /** Heights of the leading hand and, for weapons held in both, the other. */
    final float grip, other;
    /** Ends of the part that cuts the air, and how far forward it sits. */
    final float from, to, edge;
    /** Width of the trail it leaves, relative to its length. */
    final float sweep;
    final int color;

    Look(float scale, float near, float grip, float other, float from, float to, float edge, float sweep, int color) {
        this.scale = scale;
        this.near = near;
        this.grip = grip;
        this.other = other;
        this.from = from;
        this.to = to;
        this.edge = edge;
        this.sweep = sweep;
        this.color = color;
    }

    static Look of(WeaponType t) {
        return ALL[t.ordinal()];
    }

    boolean twoHanded() {
        return other < 90;
    }

    /** The bow lies in the left hand, so that the right can draw. */
    boolean leftHanded() {
        return this == GALEBOW;
    }

    /** From model units to blocks from the grip. */
    float up(float y) {
        return (y - grip) * scale / 16;
    }

    float back(float z) {
        return z * scale / 16;
    }

    static int tier(ItemStack s) {
        return s.getItem() instanceof ItemRiftWeapon ? Math.min(TIERS - 1, ((ItemRiftWeapon) s.getItem()).weapon(s).rarity.ordinal()) : 0;
    }

    // ---- models

    private String id(int tier) {
        return WeaponType.values()[ordinal()].id() + "_" + tier;
    }

    /** Draws the weapon with its grip at the origin, haft up +y. h is whoever has hold of it, or null. The caller has set up light. */
    void draw(Hands h, int tier, float scale) {
        Mesh m = Mesh.of(id(tier));
        Habits.pose(m, this, tier, h);
        m.draw(grip, scale);
    }

    /** The arrow points along -z from its nock. */
    static void drawArrow(float scale) {
        GlStateManager.pushMatrix();
        GlStateManager.rotate(-90, 1, 0, 0);
        Mesh.of("arrow").draw(0, scale);
        GlStateManager.popMatrix();
    }
}
