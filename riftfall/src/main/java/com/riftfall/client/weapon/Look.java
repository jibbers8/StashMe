package com.riftfall.client.weapon;

import com.riftfall.Riftfall;
import com.riftfall.core.WeaponType;
import com.riftfall.item.ItemRiftWeapon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.item.ItemStack;

/**
 * How each weapon is built and held. Heights are model units along the haft, matching tools/riftart/weapons.py; everything
 * else is in blocks. Drawn sizes are true to the world: the maul really is as tall as its owner.
 */
enum Look {
    OATHBLADE(.95f, .72f, -.5f, 99, 7, 23, 6, 1.3f, 0xE6E7DA),
    WORLDSPLITTER(.66f, .8f, -6, 6, 4, 27, -7, 1.6f, 0xE6E7DA),
    GALEBOW(.78f, .82f, 8, 99, 0, 16, 5, 1, 0xD9B577),
    TWIN_FANGS(.62f, 1, -1, 99, 5, 13, 7, .7f, 0xC3C7BA),
    CINDER_STAFF(.9f, .68f, 0, -9, 20, 29, 5, .9f, 0xF7A63C),
    STORM_MACE(.68f, .95f, 0, 99, 13, 22, 4, 1.5f, 0xE9CF5B),
    FROSTBRAND(.66f, .92f, -4, 99, 8, 31, 8, .6f, 0xC9E4EA),
    SOUL_SCYTHE(.8f, .72f, -4, 5, 14, 25, -14, 1.9f, 0xD3D6C9),
    GRAVEHAMMER(.68f, .8f, -6, 6, 17, 29, 0, 2.2f, 0xB39B74),
    VOID_REPEATER(.72f, .85f, 0, 99, 14, 23, 5, 1, 0xAAA396),
    STARWAND(.62f, 1.05f, -1, 99, 6, 18, 8, .8f, 0xF0CF8A);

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

    private final IBakedModel[] held = new IBakedModel[TIERS];
    private static IBakedModel arrow;
    private static ModelManager loaded;
    private static boolean fresh;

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
        return (z - 8) * scale / 16;
    }

    static int tier(ItemStack s) {
        return s.getItem() instanceof ItemRiftWeapon ? Math.min(TIERS - 1, ((ItemRiftWeapon) s.getItem()).weapon(s).rarity.ordinal()) : 0;
    }

    // ---- models

    static ModelResourceLocation part(String name) {
        return new ModelResourceLocation(Riftfall.ID + ":" + name, "inventory");
    }

    static String finish(String name, int tier) {
        return tier == 0 ? name : name + "_" + tier;
    }

    /** The bow is strung in code, so its held model has no string. */
    static String heldName(WeaponType t) {
        return t == WeaponType.GALEBOW ? "galebow_stave" : t.id() + "_held";
    }

    static void reloaded() {
        fresh = false;
    }

    private static void load() {
        ModelManager m = Minecraft.getMinecraft().getRenderItem().getItemModelMesher().getModelManager();
        if (fresh && loaded == m) return;
        loaded = m;
        fresh = true;
        for (WeaponType t : WeaponType.values())
            for (int i = 0; i < TIERS; i++) ALL[t.ordinal()].held[i] = m.getModel(part(finish(heldName(t), i)));
        arrow = m.getModel(part("fowling_arrow"));
    }

    /** Draws the weapon with its grip at the origin, haft up +y. The caller has set up light. */
    void draw(ItemStack s, int tier, float scale) {
        load();
        model(held[tier], s, grip, scale);
    }

    /** The arrow points along -z from its nock. */
    static void drawArrow(ItemStack s, float scale) {
        load();
        GlStateManager.pushMatrix();
        GlStateManager.rotate(-90, 1, 0, 0);
        model(arrow, s, -6, scale);
        GlStateManager.popMatrix();
    }

    static void model(IBakedModel m, ItemStack s, float grip, float scale) {
        Minecraft mc = Minecraft.getMinecraft();
        RenderItem r = mc.getRenderItem();
        mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        mc.getTextureManager().getTexture(TextureMap.locationBlocksTexture).setBlurMipmap(false, false);
        GlStateManager.pushMatrix();
        GlStateManager.enableRescaleNormal();
        GlStateManager.alphaFunc(516, .1f);
        // RenderItem halves everything and centres it on the block.
        GlStateManager.scale(scale * 2, scale * 2, scale * 2);
        GlStateManager.translate(0, (8 - grip) / 32, 0);
        r.renderItem(s, m);
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
        mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        mc.getTextureManager().getTexture(TextureMap.locationBlocksTexture).restoreLastBlurMipmap();
    }
}
