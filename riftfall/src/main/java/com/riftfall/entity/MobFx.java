package com.riftfall.entity;

import com.riftfall.Riftfall;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.EnumParticleTypes;

import java.util.Random;

/** What each enemy sounds like, and what comes off it. The particle half runs on the client only and sends nothing. */
public final class MobFx {
    public static final int SAY = 0, HURT = 1, DEATH = 2, STEP = 3, ARRIVE = 4;
    private static final String OWN = Riftfall.ID + ":";

    private MobFx() {}

    public static String voice(MobKind kind, int what) {
        String[] v = voices(kind);
        return v[what];
    }

    private static String[] of(String say, String hurt, String death, String step, String arrive) {
        return new String[]{say, hurt, death, step, arrive};
    }

    private static final String[][] ALL = new String[MobKind.values().length][];

    private static String[] voices(MobKind k) {
        String[] v = ALL[k.ordinal()];
        return v != null ? v : (ALL[k.ordinal()] = make(k));
    }

    private static String[] make(MobKind k) {
        switch (k) {
            case HUSK: return of(OWN + "mob.tick", OWN + "mob.clamp", OWN + "mob.coins", OWN + "mob.roots", OWN + "mob.grind");
            case BONE_ARCHER: return of(OWN + "mob.slot", OWN + "mob.slot", OWN + "mob.paper", OWN + "mob.roots", OWN + "mob.slot");
            case BLASTLING: return of(OWN + "mob.rubber", OWN + "mob.rubber", OWN + "mob.letgo", null, OWN + "mob.inflate");
            case WEAVER: return of(OWN + "mob.skitter", OWN + "mob.canopy", OWN + "mob.canopy", OWN + "mob.skitter", OWN + "mob.canopy");
            case GRAVEKNIGHT: return of(OWN + "mob.hum", OWN + "mob.drop", OWN + "mob.crash", OWN + "mob.roots", OWN + "mob.crash");
            case CULTIST: return of(OWN + "mob.beep", OWN + "mob.drop", OWN + "mob.lamp", null, OWN + "mob.roots");
            case EMBERLING: return of(OWN + "mob.buzz", OWN + "mob.zap", OWN + "mob.dive", null, OWN + "mob.buzz");
            case ASHEN_GUARD: return of(OWN + "mob.freewheel", OWN + "mob.bars", OWN + "mob.crash", null, OWN + "mob.freewheel");
            case CINDERMAGE: return of(OWN + "mob.croak", OWN + "mob.croak", OWN + "mob.spit", OWN + "mob.ooze", OWN + "mob.croak");
            case SLAGBOMB: return of(OWN + "mob.ooze", OWN + "mob.ooze", OWN + "mob.zap", OWN + "mob.ooze", OWN + "mob.ooze");
            case FORGE_GOLEM: return of(OWN + "mob.growl", OWN + "mob.leaves", OWN + "mob.bars", OWN + "mob.leaves", OWN + "mob.bars");
            case FLAMECALLER: return of(OWN + "mob.line", OWN + "mob.drawer", OWN + "mob.crash", OWN + "mob.claws", OWN + "mob.drawer");
            case VOIDLING: return of(OWN + "mob.claws", OWN + "mob.lid", OWN + "mob.settle", OWN + "mob.claws", OWN + "mob.lid");
            case STALKER: return of(OWN + "mob.flex", OWN + "mob.flex", OWN + "mob.rush", OWN + "mob.flex", OWN + "mob.shatter");
            case NULL_SEER: return of(OWN + "mob.heart", OWN + "mob.breath", OWN + "mob.flatline", null, OWN + "mob.breath");
            case HERALD: return of(OWN + "mob.lamp", OWN + "mob.leaves", OWN + "mob.lamp", OWN + "mob.roots", OWN + "mob.lamp");
            case SENTINEL: return of(OWN + "mob.pipes", OWN + "mob.tub", OWN + "mob.tub", OWN + "mob.claws", OWN + "mob.tub");
            case DREADNOUGHT: return of(OWN + "mob.chain", OWN + "mob.leaves", OWN + "mob.chain", OWN + "mob.chain", OWN + "mob.chain");
            case DUMMY: return of(null, OWN + "boss.res.spring", OWN + "mob.settle", null, null);
            case ANCHOR: return of(OWN + "tannoy", "dig.glass", OWN + "tannoy.break", null, OWN + "tannoy");
            case GRAVEWARDEN: return of(OWN + "boss.chef.say", OWN + "boss.chef.hurt", OWN + "boss.chef.roar", OWN + "mob.grind", OWN + "boss.rumble");
            case TRAM: return of(OWN + "boss.tram.chime", OWN + "boss.tram.hurt", OWN + "boss.tram.horn", OWN + "boss.tram.pass", OWN + "boss.rumble");
            case RESIDENTS: return of(OWN + "boss.res.say", OWN + "boss.res.hurt", OWN + "boss.res.aye", OWN + "boss.res.hand", OWN + "boss.rumble");
            case FORGEMASTER: return of(OWN + "boss.queen.say", OWN + "boss.queen.hurt", OWN + "boss.queen.scream", OWN + "mob.claws", OWN + "boss.rumble");
            case PUMP: return of(OWN + "boss.pump.say", OWN + "boss.pump.hurt", OWN + "boss.pump.stop", null, OWN + "boss.rumble");
            case SWAN: return of(OWN + "boss.swan.hiss", OWN + "boss.swan.hurt", OWN + "boss.swan.cry", OWN + "boss.swan.paddle", OWN + "boss.swan.water");
            case MATRON: return of(OWN + "boss.matron.coo", OWN + "boss.matron.hurt", OWN + "boss.matron.hush", OWN + "boss.matron.castor", OWN + "boss.matron.tune");
            case GROUNDSKEEPER: return of(OWN + "boss.keep.say", OWN + "boss.keep.hurt", OWN + "boss.keep.stall", OWN + "boss.keep.idle", OWN + "boss.rumble");
            default: return of(OWN + "boss.care.groan", OWN + "boss.care.shut", OWN + "boss.care.groan", OWN + "mob.grind", OWN + "boss.rumble");
        }
    }

    // ---- client side

    private static void puff(EntityRiftMob e, Random r, EnumParticleTypes t, double y, double out, double wide, double rise) {
        double a = Math.toRadians(e.renderYawOffset);
        e.worldObj.spawnParticle(t, e.posX - Math.sin(a) * out + (r.nextDouble() - .5) * wide, e.posY + y + (r.nextDouble() - .5) * wide * .5, e.posZ + Math.cos(a) * out + (r.nextDouble() - .5) * wide, 0, rise, 0);
    }

    /** A mote of one colour. The colour goes where the speed would. */
    private static void mote(EntityRiftMob e, Random r, double y, double wide, int c) {
        e.worldObj.spawnParticle(EnumParticleTypes.REDSTONE, e.posX + (r.nextDouble() - .5) * wide, e.posY + y + (r.nextDouble() - .5) * wide * .5, e.posZ + (r.nextDouble() - .5) * wide, Math.max(.001, (c >> 16 & 255) / 255.), (c >> 8 & 255) / 255., (c & 255) / 255.);
    }

    private static void chips(EntityRiftMob e, Random r, Block b, double y, double wide, double speed) {
        e.worldObj.spawnParticle(EnumParticleTypes.BLOCK_CRACK, e.posX + (r.nextDouble() - .5) * wide, e.posY + y, e.posZ + (r.nextDouble() - .5) * wide,
                (r.nextDouble() - .5) * speed, r.nextDouble() * speed, (r.nextDouble() - .5) * speed, Block.getStateId(b.getDefaultState()));
    }

    static void living(EntityRiftMob e, Random r) {
        if (e.arriving > 0) {
            arriving(e, r);
            return;
        }
        if (e.flag(EntityRiftMob.F_ALOFT)) return;
        boolean wind = e.flag(EntityRiftMob.F_WINDUP), rush = e.flag(EntityRiftMob.F_RUSH);
        double h = e.height, w = e.width;
        switch (e.kind) {
            case ANCHOR:
                if (Tannoy.age(e) == 0) e.worldObj.playSound(e.posX, e.posY + 1.5, e.posZ, OWN + "tannoy", 1.4f, 1, false);
                break;
            case BLASTLING:
                if (wind) mote(e, r, h * .6, 1.3, 0xFFE084);
                break;
            case GRAVEKNIGHT:
                if (wind && r.nextInt(2) == 0) chips(e, r, Blocks.stone, .1, w, .1);
                break;
            case CULTIST:
                if (e.ticksExisted % 3 == 0 && Math.abs(e.motionX) + Math.abs(e.motionZ) > .04) chips(e, r, Blocks.dirt, .05, .7, .08);
                break;
            case EMBERLING:
                if (rush) mote(e, r, .5, .3, 0xFFD060);
                break;
            case ASHEN_GUARD:
                if (wind) {
                    // The back wheel, going round on the spot.
                    double a = Math.toRadians(e.renderYawOffset);
                    e.worldObj.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, e.posX + Math.sin(a) * .7, e.posY + .1, e.posZ - Math.cos(a) * .7, Math.sin(a) * .12, .04, -Math.cos(a) * .12);
                }
                if (rush) for (int i = 0; i < 2; i++) puff(e, r, EnumParticleTypes.FLAME, 1.2, .9, .4, .03);
                else if (r.nextInt(9) == 0) puff(e, r, EnumParticleTypes.SMOKE_NORMAL, 1.3, .9, .3, .03);
                break;
            case SLAGBOMB:
                if (r.nextInt(wind ? 1 : 7) == 0) mote(e, r, .7, w * 1.1, 0xFFC860);
                if (wind && r.nextInt(3) == 0) puff(e, r, EnumParticleTypes.CRIT_MAGIC, .8, 0, w * 1.2, .1);
                break;
            case FORGE_GOLEM:
                if (r.nextInt(14) == 0) chips(e, r, Blocks.leaves2, h * .7, w, .05);
                break;
            case FLAMECALLER:
                if (r.nextInt(wind ? 2 : 12) == 0) puff(e, r, EnumParticleTypes.DRIP_LAVA, 1, .6, .3, 0);
                break;
            case VOIDLING:
                if (rush) chips(e, r, Blocks.stone, .1, .5, .1);
                break;
            case STALKER:
                if (e.ticksExisted % 2 == 0 && Math.abs(e.motionX) + Math.abs(e.motionZ) > .03) chips(e, r, Blocks.stone, .1, .9, .15);
                break;
            case NULL_SEER:
                if (r.nextInt(wind ? 1 : 6) == 0) mote(e, r, 1.4, wind ? .7 : .5, 0xC8AEE8);
                break;
            case HERALD: {
                // Round the edge of what it is looking after.
                double a = e.ticksExisted * .16;
                if (e.ticksExisted % 2 == 0) e.worldObj.spawnParticle(EnumParticleTypes.REDSTONE, e.posX + Math.cos(a) * 1.1, e.posY + .2, e.posZ + Math.sin(a) * 1.1, 1, .86, .5);
                break;
            }
            case SENTINEL:
                if (r.nextInt(6) == 0) puff(e, r, EnumParticleTypes.DRIP_WATER, 1.2, 0, 1.6, 0);
                if (rush) for (int i = 0; i < 4; i++) puff(e, r, EnumParticleTypes.WATER_SPLASH, 1.3, -.6, 1, .1);
                break;
            case DREADNOUGHT:
                if (r.nextInt(rush ? 1 : 8) == 0) chips(e, r, Blocks.dirt, .5, w, .06);
                break;
            case GRAVEWARDEN:
                // Steam off the hob, and smoke once the oven is open.
                if (r.nextInt(2) == 0) puff(e, r, EnumParticleTypes.SMOKE_NORMAL, 2.9, 0, 3, .05);
                if (((EntityRiftBoss) e).phase() > 1 && r.nextInt(3) == 0) puff(e, r, r.nextInt(3) == 0 ? EnumParticleTypes.LAVA : EnumParticleTypes.FLAME, 1.2, 1.5, 2, .03);
                break;
            case TRAM:
                // Off the bow at the top of it, and out of the hole it stands in.
                if (r.nextInt(4) == 0) puff(e, r, EnumParticleTypes.FIREWORKS_SPARK, 8.6, -1, .8, .02);
                if (r.nextInt(4) == 0) puff(e, r, EnumParticleTypes.SMOKE_NORMAL, .2, 0, 5, .04);
                break;
            case RESIDENTS:
                // What comes out of the seat whenever somebody shifts in it.
                if (r.nextInt(5) == 0) puff(e, r, EnumParticleTypes.CLOUD, 1.2, 0, 4, 0);
                if (r.nextInt(3) == 0) mote(e, r, 5.6, 3.4, ((EntityRiftBoss) e).phase() > 1 ? 0xFF5030 : 0xFFC860);
                break;
            case FORGEMASTER:
                if (r.nextInt(((EntityRiftBoss) e).phase() > 1 ? 2 : 6) == 0) puff(e, r, EnumParticleTypes.FIREWORKS_SPARK, h * .5, -1.8, 3, .02);
                break;
            case SOVEREIGN:
                if (r.nextInt(3) == 0) chips(e, r, Blocks.stone, h * r.nextDouble(), 3.6, .02);
                if (e.move() == 1 && wind) for (int i = 0; i < 6; i++) chips(e, r, Blocks.stone, .2, 4, .4);
                break;
            case PUMP:
                // Every joint of it leaks a little.
                if (r.nextInt(5) == 0) puff(e, r, EnumParticleTypes.CLOUD, 1 + 6 * r.nextDouble(), 0, 5.4, .02);
                break;
            case SWAN:
                // It brings its own water, and leaves some of it behind.
                if (r.nextInt(3) == 0) puff(e, r, EnumParticleTypes.WATER_WAKE, .15, 0, w * 1.6, .02);
                if (wind && e.move() == 2) for (int i = 0; i < 9; i++) puff(e, r, EnumParticleTypes.WATER_SPLASH, .3, i % 3 - 1, 3.4, .25);
                if (wind && e.move() == 4) for (int i = 0; i < 6; i++) puff(e, r, EnumParticleTypes.WATER_SPLASH, .2, 0, 9, .1);
                if (wind && e.move() == BossBrain.CHANGE) chips(e, r, Blocks.quartz_block, h * r.nextDouble(), w, .3);
                break;
            case MATRON:
                // It is kept very warm in there.
                if (r.nextInt(5) == 0) mote(e, r, 1.4, 2.4, 0xFFB45A);
                if (wind && e.move() == 2) for (int i = 0; i < 2; i++) puff(e, r, EnumParticleTypes.CLOUD, .5, 1.6, 2, .02);
                if (wind && e.move() == BossBrain.CHANGE) for (int i = 0; i < 3; i++) puff(e, r, EnumParticleTypes.CLOUD, 1.2, 0, 3.6, .04);
                break;
            case GROUNDSKEEPER:
                // Out of the exhaust, and off everything it goes over.
                if (r.nextInt(3) == 0) puff(e, r, EnumParticleTypes.SMOKE_NORMAL, 2.6, -1.6, 1, .05);
                if (e.ticksExisted % 2 == 0 && Math.abs(e.motionX) + Math.abs(e.motionZ) > .03) chips(e, r, Blocks.leaves, .1, 4, .2);
                break;
            default:
        }
    }

    private static void arriving(EntityRiftMob e, Random r) {
        double w = e.width;
        float t = 1 - e.arriving / (float) Math.max(1, e.kind.arrive);
        switch (e.kind) {
            case HUSK:
            case CULTIST:
            case HERALD:
            case VOIDLING:
                // Up through the paving.
                if (t < .7f) for (int i = 0; i < 2; i++) chips(e, r, e.kind == MobKind.VOIDLING ? Blocks.stone : Blocks.dirt, .1, w * 1.3, .22);
                break;
            case STALKER:
                for (int i = t > .48f && t < .6f ? 14 : r.nextInt(2); i > 0; i--) chips(e, r, Blocks.stone, .1, 1.1, .4);
                break;
            case BONE_ARCHER:
                if (t < .55f) chips(e, r, Blocks.stone, .1, w * 1.6, .25);
                break;
            case SLAGBOMB:
                if (t < .5f) mote(e, r, .2, w, 0xFFC860);
                landed(e, r, t, .62f, Blocks.dirt);
                break;
            case WEAVER: landed(e, r, t, .34f, Blocks.stone); break;
            case GRAVEKNIGHT: landed(e, r, t, .40f, Blocks.stone); break;
            case FLAMECALLER: landed(e, r, t, .34f, Blocks.stone); break;
            case ASHEN_GUARD: landed(e, r, t, .42f, Blocks.dirt); break;
            case CINDERMAGE: landed(e, r, t, .55f, Blocks.dirt); break;
            case FORGE_GOLEM:
                landed(e, r, t, .35f, Blocks.stone);
                if (t > .45f) chips(e, r, Blocks.leaves2, e.height * r.nextDouble(), w * 1.3, .1);
                break;
            case SENTINEL:
                landed(e, r, t, .5f, Blocks.stone);
                if (t > .5f && t < .75f) for (int i = 0; i < 6; i++) puff(e, r, EnumParticleTypes.WATER_SPLASH, .8, 0, 2, .2);
                break;
            case DREADNOUGHT:
                if (r.nextInt(3) == 0) chips(e, r, Blocks.dirt, 2, w, .02);
                break;
            case GRAVEWARDEN:
                if (t < .32f) for (int i = 0; i < 5; i++) chips(e, r, Blocks.stone, .1, 6, .3);
                else if (t < .7f) for (int i = 0; i < 3; i++) puff(e, r, EnumParticleTypes.CLOUD, 1.6, 0, 4, .06);
                break;
            case RESIDENTS:
                if (t > .42f && t < .78f) for (int i = 0; i < 2; i++) puff(e, r, EnumParticleTypes.CLOUD, 1.5, 0, 3.4, .08);
                break;
            case FORGEMASTER:
                if (t < .12f || t > .78f && t < .95f) for (int i = 0; i < 4; i++) chips(e, r, Blocks.stone, .1, 4, .3);
                break;
            case SOVEREIGN:
                if (t < .08f || t > .4f && t < .84f) for (int i = 0; i < 7; i++) chips(e, r, Blocks.stone, .1, 5.4, .45);
                break;
            case PUMP:
                if (t < .5f) for (int i = 0; i < 6; i++) chips(e, r, i % 3 == 0 ? Blocks.iron_block : Blocks.stone, .1, 5.6, .35);
                else if (t > .72f && t < .8f) puff(e, r, EnumParticleTypes.CLOUD, 3, 0, 5, .12);
                break;
            case SWAN:
                if (t > .12f && t < .55f) for (int i = 0; i < 14; i++) puff(e, r, EnumParticleTypes.WATER_SPLASH, .2, 0, 4, .3);
                break;
            case MATRON:
                if (t < .1f || t > .3f && t < .5f) for (int i = 0; i < 3; i++) puff(e, r, EnumParticleTypes.CLOUD, .3, 0, 3.4, .03);
                break;
            case GROUNDSKEEPER:
                if (t < .34f) for (int i = 0; i < 6; i++) chips(e, r, i % 3 == 0 ? Blocks.dirt : Blocks.leaves, .1 + t * 9 * r.nextDouble(), 4.6, .3);
                else if (t > .36f && t < .52f || t > .58f) puff(e, r, EnumParticleTypes.SMOKE_LARGE, 2.6, -1.6, .8, .06);
                break;
            default:
        }
    }

    /** Once, on the tick its feet reach the floor. The moments are the ones in the client's arrive(). */
    private static void landed(EntityRiftMob e, Random r, float t, float when, Block b) {
        if (t < when || t - 1f / Math.max(1, e.kind.arrive) >= when) return;
        for (int i = 0; i < 40; i++) chips(e, r, b, .1, e.width * 2.4, .4);
    }

    static void dying(EntityRiftMob e, Random r) {
        int t = e.deathTime;
        double w = e.width, h = e.height;
        Block b = body(e.kind);
        if (b != null && (t < 5 || t > 12 && t < 18 || e.kind.boss() && t < 90)) for (int i = 0; i < 4; i++) chips(e, r, b, h * r.nextDouble() * (t < 5 ? 1 : .3), w, .3);
        switch (e.kind) {
            case HUSK:
                // Everything anybody ever put in it.
                if (t < 14) for (int i = 0; i < 2; i++) e.worldObj.spawnParticle(EnumParticleTypes.ITEM_CRACK, e.posX, e.posY + h * .7, e.posZ, (r.nextDouble() - .5) * .3, .2, (r.nextDouble() - .5) * .3, Item.getIdFromItem(Items.gold_nugget));
                break;
            case BONE_ARCHER:
                if (t > 2 && t < 14) for (int i = 0; i < 3; i++) e.worldObj.spawnParticle(EnumParticleTypes.ITEM_CRACK, e.posX, e.posY + h * .8, e.posZ, (r.nextDouble() - .5) * .3, .3, (r.nextDouble() - .5) * .3, Item.getIdFromItem(Items.paper));
                break;
            case BLASTLING:
                if (t < 20 && t % 3 == 0) puff(e, r, EnumParticleTypes.CLOUD, h * .5, 0, .5, 0);
                break;
            case EMBERLING:
            case GRAVEKNIGHT:
            case FLAMECALLER:
                if (r.nextInt(2) == 0) puff(e, r, EnumParticleTypes.SMOKE_NORMAL, .4, 0, w, .04);
                if (t < 8) puff(e, r, EnumParticleTypes.CRIT_MAGIC, h * .6, 0, w, .1);
                break;
            case SLAGBOMB:
                if (t < 20) mote(e, r, .4, w * 1.6, 0xFFC860);
                if (r.nextInt(2) == 0) puff(e, r, EnumParticleTypes.SMOKE_LARGE, .3, 0, w, .04);
                break;
            case ASHEN_GUARD:
                if (t > 6 && t < 14) puff(e, r, EnumParticleTypes.LAVA, .5, .6, .6, 0);
                break;
            case CINDERMAGE:
                if (t < 8) for (int i = 0; i < 2; i++) puff(e, r, EnumParticleTypes.SLIME, .8, .6, .5, .1);
                break;
            case FORGE_GOLEM:
                if (t > 8) for (int i = 0; i < 4; i++) chips(e, r, Blocks.leaves2, h * .5 * r.nextDouble(), w * 1.5, .15);
                break;
            case STALKER:
                if (t < 18) for (int i = 0; i < 4; i++) puff(e, r, EnumParticleTypes.WATER_SPLASH, .4, 0, .6, .3);
                break;
            case SENTINEL:
                if (t < 8) for (int i = 0; i < 12; i++) puff(e, r, EnumParticleTypes.WATER_SPLASH, .6, 0, 2.4, .2);
                break;
            case NULL_SEER:
                if (t < 12) mote(e, r, 1.7, .5, 0xC8AEE8);
                break;
            case DREADNOUGHT:
                if (t > 9 && t < 14) for (int i = 0; i < 10; i++) chips(e, r, Blocks.dirt, .2, 2, .3);
                break;
            case SWAN:
                if (t > 50 && t < 104) for (int i = 0; i < 5; i++) puff(e, r, i == 0 ? EnumParticleTypes.CLOUD : EnumParticleTypes.WATER_SPLASH, .2, 0, 4, .08);
                break;
            case TRAM:
                if (t > 44 && t < 52) for (int i = 0; i < 8; i++) puff(e, r, EnumParticleTypes.CLOUD, .5, 3.5, 5, .05);
                if (t > 60 && t < 104) mote(e, r, 3 + (t - 60) * .07, 4, 0xFFD870);
                break;
            case MATRON:
                if (t > 60 && t < 66) for (int i = 0; i < 6; i++) puff(e, r, EnumParticleTypes.CLOUD, 2, 0, 4, .04);
                break;
            case RESIDENTS:
                if (t > 52 && t < 66) for (int i = 0; i < 5; i++) puff(e, r, EnumParticleTypes.CLOUD, .8, 0, 5, .06);
                break;
            default:
        }
        if (t == e.deathTicks() - 1) for (int i = 0; i < 6; i++) puff(e, r, EnumParticleTypes.SMOKE_NORMAL, .15, 0, w * 1.4, .02);
    }

    /** What the pieces are made of. */
    private static Block body(MobKind k) {
        switch (k) {
            case BLASTLING: return Blocks.melon_block;
            case GRAVEKNIGHT:
            case VOIDLING:
            case STALKER:
            case SOVEREIGN: return Blocks.stone;
            case FORGE_GOLEM: return Blocks.leaves2;
            case GROUNDSKEEPER: return Blocks.leaves;
            case PUMP: return Blocks.netherrack;
            case HUSK:
            case CULTIST:
            case HERALD:
            case DREADNOUGHT: return Blocks.dirt;
            case RESIDENTS: return Blocks.wool;
            case TRAM: return Blocks.iron_block;
            case SWAN:
            case MATRON:
            case SENTINEL: return Blocks.quartz_block;
            case ANCHOR:
            case GRAVEWARDEN:
            case FORGEMASTER: return Blocks.iron_block;
            default: return null;
        }
    }
}
