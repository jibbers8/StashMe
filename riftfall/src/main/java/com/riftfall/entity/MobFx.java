package com.riftfall.entity;

import com.riftfall.Riftfall;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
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
            case HUSK: return of(OWN + "mob.gurgle", "mob.zombie.hurt", "game.player.swim.splash", "game.player.swim", "game.player.swim.splash");
            case BONE_ARCHER: return of("dig.wood", "dig.wood", OWN + "mob.splinter", "step.wood", "random.door_open");
            case BLASTLING: return of(null, "dig.cloth", OWN + "mob.wheeze", null, OWN + "mob.gurgle");
            case WEAVER: return of("mob.spider.say", "dig.stone", OWN + "mob.shatter", "mob.spider.step", "mob.spider.say");
            case GRAVEKNIGHT: return of(OWN + "mob.grind", "dig.stone", OWN + "mob.shatter", "step.stone", OWN + "mob.grind");
            case CULTIST: return of(OWN + "mob.pipe", "dig.cloth", OWN + "mob.wheeze", null, OWN + "mob.pipe");
            case EMBERLING: return of("fire.fire", OWN + "mob.clink", OWN + "mob.shatter", OWN + "mob.clink", "random.fizz");
            case ASHEN_GUARD: return of("mob.villager.no", "mob.villager.hit", OWN + "mob.clank", OWN + "mob.clink", OWN + "mob.rumble");
            case CINDERMAGE: return of(OWN + "mob.wheeze", "dig.cloth", OWN + "mob.wheeze", OWN + "mob.clink", OWN + "mob.clank");
            case SLAGBOMB: return of("liquid.lavapop", "random.fizz", "random.fizz", "mob.slime.small", "liquid.lavapop");
            case FORGE_GOLEM: return of(OWN + "mob.grind", "dig.stone", OWN + "mob.shatter", "mob.irongolem.walk", OWN + "mob.grind");
            case FLAMECALLER: return of("fire.fire", OWN + "mob.clank", OWN + "mob.clank", OWN + "mob.clink", OWN + "mob.clank");
            case VOIDLING: return of(OWN + "mob.knock", "mob.silverfish.hit", OWN + "mob.splinter", "mob.silverfish.step", OWN + "mob.knock");
            case STALKER: return of(OWN + "rope", "mob.villager.hit", "dig.cloth", "step.ladder", OWN + "rope");
            case NULL_SEER: return of(OWN + "rope", "dig.cloth", OWN + "rope", null, OWN + "rope");
            case HERALD: return of(OWN + "mob.chain", "dig.cloth", OWN + "mob.clank", null, OWN + "mob.chain");
            case SENTINEL: return of(OWN + "mob.gurgle", "dig.stone", OWN + "mob.shatter", "step.stone", "random.explode");
            case DREADNOUGHT: return of(OWN + "mob.chain", OWN + "mob.clank", OWN + "mob.clank", null, OWN + "mob.chain");
            case ANCHOR: return of(OWN + "tannoy", "dig.glass", OWN + "tannoy.break", null, OWN + "tannoy");
            case GRAVEWARDEN: return of(OWN + "boss.chef.say", OWN + "boss.chef.hurt", OWN + "boss.chef.roar", OWN + "mob.grind", OWN + "boss.rumble");
            case FORGEMASTER: return of(OWN + "boss.queen.say", OWN + "boss.queen.hurt", OWN + "boss.queen.scream", OWN + "mob.clink", OWN + "boss.rumble");
            default: return of(OWN + "boss.care.groan", OWN + "boss.care.shut", OWN + "boss.care.groan", OWN + "mob.grind", OWN + "boss.rumble");
        }
    }

    // ---- client side

    private static void puff(EntityRiftMob e, Random r, EnumParticleTypes t, double y, double out, double wide, double rise) {
        double a = Math.toRadians(e.renderYawOffset);
        e.worldObj.spawnParticle(t, e.posX - Math.sin(a) * out + (r.nextDouble() - .5) * wide, e.posY + y + (r.nextDouble() - .5) * wide * .5, e.posZ + Math.cos(a) * out + (r.nextDouble() - .5) * wide, 0, rise, 0);
    }

    /** What is in the Bloat. The colour goes where the speed would. */
    private static void gas(EntityRiftMob e, Random r, double wide) {
        e.worldObj.spawnParticle(EnumParticleTypes.SPELL_MOB_AMBIENT, e.posX + (r.nextDouble() - .5) * wide, e.posY + e.height * .5 + (r.nextDouble() - .5) * wide * .7, e.posZ + (r.nextDouble() - .5) * wide, .60, .72, .40);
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
            case HUSK:
                if (r.nextInt(5) == 0) puff(e, r, EnumParticleTypes.DRIP_WATER, h * .7, .3, w, 0);
                break;
            case BLASTLING:
                if (wind || r.nextInt(8) == 0) gas(e, r, .5);
                break;
            case EMBERLING:
                if (r.nextInt(rush ? 1 : 7) == 0) puff(e, r, rush ? EnumParticleTypes.FLAME : EnumParticleTypes.SMOKE_NORMAL, .5, 0, .4, .02);
                break;
            case ASHEN_GUARD:
                if (rush) for (int i = 0; i < 3; i++) puff(e, r, EnumParticleTypes.FLAME, .9, .7, .6, .05);
                else if (r.nextInt(6) == 0) puff(e, r, EnumParticleTypes.SMOKE_NORMAL, 1, .7, .5, .03);
                if (!rush && r.nextInt(16) == 0) puff(e, r, EnumParticleTypes.FLAME, .95, .7, .5, .02);
                break;
            case CINDERMAGE:
                if (wind) {
                    // Drawn in, not blown out.
                    double a = Math.toRadians(e.renderYawOffset), d = 1 + r.nextDouble();
                    e.worldObj.spawnParticle(EnumParticleTypes.FLAME, e.posX - Math.sin(a) * (1 + d), e.posY + .9, e.posZ + Math.cos(a) * (1 + d), Math.sin(a) * d * .09, 0, -Math.cos(a) * d * .09);
                } else if (r.nextInt(8) == 0) puff(e, r, EnumParticleTypes.SMOKE_NORMAL, .8, 1, .1, .02);
                break;
            case SLAGBOMB:
                if (r.nextInt(wind ? 2 : 10) == 0) puff(e, r, wind ? EnumParticleTypes.LAVA : EnumParticleTypes.SMOKE_NORMAL, .4, 0, w, .02);
                if (r.nextInt(9) == 0) puff(e, r, EnumParticleTypes.DRIP_LAVA, .6, 0, w, 0);
                break;
            case FORGE_GOLEM:
                if (r.nextInt(5) == 0) puff(e, r, EnumParticleTypes.SMOKE_NORMAL, h + .1, .1, .2, .04);
                break;
            case FLAMECALLER:
                if (r.nextInt(3) == 0) puff(e, r, EnumParticleTypes.SMOKE_NORMAL, h + .05, 0, .3, .05);
                if (wind && r.nextInt(2) == 0) puff(e, r, EnumParticleTypes.LAVA, .3, .9, .2, 0);
                break;
            case HERALD: {
                double a = e.ticksExisted * .16;
                if (e.ticksExisted % 2 == 0) e.worldObj.spawnParticle(EnumParticleTypes.CLOUD, e.posX + Math.cos(a) * .9, e.posY + 1.3, e.posZ + Math.sin(a) * .9, 0, .02, 0);
                break;
            }
            case SENTINEL:
                if (r.nextInt(6) == 0) puff(e, r, EnumParticleTypes.DRIP_WATER, 1.6, 1.4, .1, 0);
                if (rush) chips(e, r, Blocks.stone, .4, w, .1);
                break;
            case VOIDLING:
                if (rush) chips(e, r, Blocks.planks, .2, .4, .1);
                break;
            case GRAVEKNIGHT:
                if (wind && r.nextInt(2) == 0) chips(e, r, Blocks.stone, .1, w, .1);
                break;
            case GRAVEWARDEN:
                // Steam off the hob, and smoke once the oven is open.
                if (r.nextInt(2) == 0) puff(e, r, EnumParticleTypes.SMOKE_NORMAL, 2.9, 0, 3, .05);
                if (((EntityRiftBoss) e).phase() > 1 && r.nextInt(3) == 0) puff(e, r, r.nextInt(3) == 0 ? EnumParticleTypes.LAVA : EnumParticleTypes.FLAME, 1.2, 1.5, 2, .03);
                break;
            case FORGEMASTER:
                if (r.nextInt(((EntityRiftBoss) e).phase() > 1 ? 2 : 6) == 0) puff(e, r, EnumParticleTypes.FIREWORKS_SPARK, h * .5, -1.8, 3, .02);
                break;
            case SOVEREIGN:
                if (r.nextInt(3) == 0) chips(e, r, Blocks.stone, h * r.nextDouble(), 3.6, .02);
                if (e.move() == 1 && wind) for (int i = 0; i < 6; i++) chips(e, r, Blocks.stone, .2, 4, .4);
                break;
            default:
        }
    }

    private static void arriving(EntityRiftMob e, Random r) {
        double w = e.width;
        float t = 1 - e.arriving / (float) Math.max(1, e.kind.arrive);
        switch (e.kind) {
            case HUSK:
                for (int i = 0; i < 3; i++) puff(e, r, EnumParticleTypes.WATER_SPLASH, .1, 0, 1.2, .1);
                if (r.nextInt(3) == 0) puff(e, r, EnumParticleTypes.WATER_BUBBLE, .1, 0, 1, .1);
                break;
            case GRAVEKNIGHT:
            case BONE_ARCHER:
                if (t < .85f) chips(e, r, e.kind == MobKind.GRAVEKNIGHT ? Blocks.stone : Blocks.dirt, .1, w * 1.6, .25);
                break;
            case BLASTLING:
                puff(e, r, EnumParticleTypes.WATER_SPLASH, .1, 0, 1, .1);
                break;
            case CULTIST:
                if (r.nextInt(3) == 0) puff(e, r, EnumParticleTypes.CLOUD, .1, 0, 1, .02);
                break;
            case EMBERLING:
            case SLAGBOMB:
                if (r.nextInt(2) == 0) puff(e, r, EnumParticleTypes.LAVA, .2, 0, .6, 0);
                puff(e, r, EnumParticleTypes.SMOKE_NORMAL, .2, 0, w, .03);
                break;
            case FORGE_GOLEM:
            case FLAMECALLER:
            case CINDERMAGE:
            case ASHEN_GUARD:
                puff(e, r, t < .6f ? EnumParticleTypes.SMOKE_LARGE : EnumParticleTypes.SMOKE_NORMAL, .2, 0, w * 1.4, .03);
                if (r.nextInt(3) == 0) puff(e, r, EnumParticleTypes.FLAME, .2, 0, w * 1.2, .06);
                break;
            case VOIDLING:
                if (t < .5f) for (int i = 0; i < 3; i++) chips(e, r, Blocks.planks, .1, .8, .25);
                break;
            case SENTINEL:
                if (e.arriving == e.kind.arrive / 2) for (int i = 0; i < 60; i++) chips(e, r, Blocks.stone, .1, 2.6, .5);
                break;
            case GRAVEWARDEN:
                if (t < .32f) for (int i = 0; i < 5; i++) chips(e, r, Blocks.stone, .1, 6, .3);
                else if (t < .7f) for (int i = 0; i < 3; i++) puff(e, r, EnumParticleTypes.CLOUD, 1.6, 0, 4, .06);
                break;
            case FORGEMASTER:
                if (t < .12f || t > .78f && t < .95f) for (int i = 0; i < 4; i++) chips(e, r, Blocks.stone, .1, 4, .3);
                break;
            case SOVEREIGN:
                if (t < .08f || t > .4f && t < .84f) for (int i = 0; i < 7; i++) chips(e, r, Blocks.stone, .1, 5.4, .45);
                break;
            default:
        }
    }

    static void dying(EntityRiftMob e, Random r) {
        int t = e.deathTime;
        double w = e.width, h = e.height;
        Block b = body(e.kind);
        if (b != null && (t < 5 || t > 12 && t < 18 || e.kind.boss() && t < 90)) for (int i = 0; i < 4; i++) chips(e, r, b, h * r.nextDouble() * (t < 5 ? 1 : .3), w, .3);
        switch (e.kind) {
            case HUSK:
                for (int i = 0; i < 4; i++) puff(e, r, EnumParticleTypes.WATER_SPLASH, .1 + h * .5 * Math.max(0, 1 - t / 14.), 0, w * 1.3, .1);
                break;
            case BLASTLING:
                for (int i = t == 1 && e.flag(EntityRiftMob.F_WINDUP) ? 40 : t < 24 ? 2 : 0; i > 0; i--) gas(e, r, t == 1 ? 3 : .6);
                break;
            case EMBERLING:
            case SLAGBOMB:
            case ASHEN_GUARD:
            case CINDERMAGE:
            case FLAMECALLER:
            case FORGE_GOLEM:
                if (r.nextInt(2) == 0) puff(e, r, EnumParticleTypes.SMOKE_LARGE, .3, 0, w, .04);
                if (t < 6) puff(e, r, EnumParticleTypes.LAVA, .5, 0, w, 0);
                break;
            case NULL_SEER:
            case STALKER:
            case CULTIST:
            case HERALD:
                if (t > 12 && t < 20) puff(e, r, EnumParticleTypes.CLOUD, .1, 0, w * 1.4, .01);
                break;
            default:
        }
        if (t == e.deathTicks() - 1) for (int i = 0; i < 6; i++) puff(e, r, EnumParticleTypes.SMOKE_NORMAL, .15, 0, w * 1.4, .02);
    }

    /** What the pieces are made of. */
    private static Block body(MobKind k) {
        switch (k) {
            case WEAVER:
            case GRAVEKNIGHT:
            case SOVEREIGN:
            case SENTINEL: return Blocks.stone;
            case BONE_ARCHER:
            case VOIDLING: return Blocks.planks;
            case FORGE_GOLEM:
            case FLAMECALLER: return Blocks.hardened_clay;
            case EMBERLING:
            case SLAGBOMB: return Blocks.coal_block;
            case DREADNOUGHT:
            case ANCHOR:
            case FORGEMASTER:
            case GRAVEWARDEN: return Blocks.iron_block;
            default: return null;
        }
    }
}
