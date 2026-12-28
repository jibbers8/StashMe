package com.riftfall.client.weapon;

import com.riftfall.core.Ability;

/** What the hands do for a skill, whatever they happen to be holding. The poses are in poses.txt under SKILL. */
enum Casts {
    /** Up, and down on whoever is underneath. */
    BUFFER(17.5f, 25, true, true),
    SPLIT(11.5f, 18, true, true),
    WHIRL(0, 60, true, true),
    GUARD(0, 10, false, false),
    LOOSE(2, 8, false, false),
    HURL(4, 9, false, false),
    /** Pointed at the sky until it comes down. */
    CALL(25, 31, false, true),
    RAISE(3, 11, false, false),
    STAB(3, 6, false, true),
    BLOSSOM(5, 31, true, true),
    CLENCH(3, 13, false, false),
    PLANT(5.5f, 10, false, false),
    DRAPE(5, 10, false, false),
    WIPE(4.5f, 9, false, true),
    STAND(3, 11, false, false),
    /** The weapon stays out of it. */
    PUSH(3, 9, false, false);

    /** Ticks from the press until it lands, and until the hands are done. */
    final float hit, end;
    /** Swings wait for it, rather than it for them. */
    final boolean heavy;
    /** Cuts the air as it goes. */
    final boolean cuts;

    Casts(float hit, float end, boolean heavy, boolean cuts) {
        this.hit = hit;
        this.end = end;
        this.heavy = heavy;
        this.cuts = cuts;
    }

    static Casts of(Ability a) {
        switch (a) {
            case JUDGEMENT: return BUFFER;
            case CATACLYSM: return SPLIT;
            case WHIRLWIND: return WHIRL;
            case SHIELD_RUSH: return GUARD;
            case VOLLEY:
            case ARROW_STORM: return LOOSE;
            case FIREBALL: return HURL;
            case METEOR: return CALL;
            case CHAIN_LIGHTNING:
            case TEMPEST: return RAISE;
            case SHADOWSTEP: return STAB;
            case DEATH_BLOSSOM: return BLOSSOM;
            case BLOOD_RAGE: return CLENCH;
            case HEALING_TOTEM: return PLANT;
            case SMOKE_VEIL: return DRAPE;
            case VAULT: return WIPE;
            case BULWARK: return STAND;
            default: return PUSH;
        }
    }
}
