package com.hoard.game.client.tale;

import com.hoard.engine.glass.Hud;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.client.Mine;
import com.hoard.game.client.Music;
import com.hoard.game.client.ui.Glass;
import com.hoard.game.fight.Blow;
import com.hoard.game.foe.EntityFoe;
import com.hoard.rpg.Family;
import com.hoard.rpg.Spell;
import com.hoard.rpg.story.Quests;
import com.hoard.rpg.story.Spot;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;

/** Tells the glass how we are, how they are, and what we are meant to be doing. */
final class Tells implements Glass.Teller {
    private boolean dead;

    @Override
    public void tell(Hud.Now n, float partial) {
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        n.focus = Mine.focus();
        n.stamina = Mine.stamina();
        n.owed = Mine.owed() / Math.max(1, Mine.maxHealth());
        n.flasks = Mine.KIT.flasks;
        n.flasksMost = Mine.KIT.flasksMost;
        n.coins = Mine.KIT.ends;
        n.held = Mine.KIT.held;
        for (int i = 0; i < 2; i++) n.weapons[i] = Mine.KIT.hand[i].isEmpty() ? null : Mine.KIT.hand[i];
        for (int i = 0; i < 3; i++) {
            Spell s = Mine.KIT.ready(i);
            n.spells[i] = s == null ? null : s.id;
            n.ready[i] = Mine.ready(s);
            n.cost[i] = s == null || Mine.nextFree() ? 0 : s.cost / 100f;
        }
        n.draw = Mine.KIT.bare() ? 0 : Mine.KIT.weapon().family == Family.BOW || Mine.KIT.weapon().family == Family.STAFF ? Mine.draw() : 0;
        n.dragon = Ours.stage > 0 ? "dragon." + Ours.stage : null;
        n.left = Mine.kneels();
        n.pull = Mine.pulled();
        n.puller = Mine.puller();
        n.dying = Mine.dying() && n.left < 0;
        if (n.dying != dead) Music.only((dead = n.dying) ? "dead" : null);
        foes(n, p);
        quest(n, p);
        Mutter.tell(n, partial);
        // Whoever has something to say has a light over their head; not while we are shown something.
        if (com.hoard.game.client.ui.Hold.on()) return;
        for (Folk.One o : Folk.here()) {
            double far = p.getDistance(o.x, o.y, o.z);
            if (far > 40 || far < 2.4 || o.at("seat fenn") || o.who.news(Ours.TALE) == null) continue;
            float[] at = Glass.see(o.x, o.eyes() + .75, o.z);
            if (at[2] < 1 || Camera.clear(p.posX, p.posY + p.getEyeHeight(), p.posZ, o.x, o.eyes() + .5, o.z) < far - 1.2) continue;
            n.tips.add(new float[]{at[0], at[1], (float) Math.min(1, (40 - far) / 10)});
        }
    }

    private static void foes(Hud.Now n, EntityPlayerSP p) {
        n.fight = false;
        for (Object o : Minecraft.getMinecraft().theWorld.loadedEntityList) {
            if (!(o instanceof EntityFoe)) continue;
            EntityFoe e = (EntityFoe) o;
            if (e.isDead || e.health01() <= 0 || e.ours()) continue;
            double far = p.getDistanceToEntity((Entity) e);
            if (e.knowsUs() && far < 22) n.fight = true;
            boolean boss = e.boss();
            if (boss ? !e.knowsUs() || far > 120 : far > (com.hoard.game.client.Onslaught.on() && e != Mine.target() ? 7 : 34)) continue;
            // Only of those we have to do with: hurt lately, being fought, or off balance.
            float a = boss ? 1 : e == Mine.target() ? 1 : Math.max(0, Math.min(1, 5 - e.hurtAgo()));
            if (e.broken() || e.prime() != Blow.Prime.NONE) a = 1;
            if (a <= 0) continue;
            Hud.Foe f = new Hud.Foe();
            f.name = e.title();
            f.health = e.health01();
            f.poise = e.poise01();
            f.broken = e.broken() && e.kind.grand();
            f.prime = e.prime() == null ? 0 : e.prime().ordinal();
            f.boss = boss;
            if (com.hoard.rpg.Lord.of(e.kind.id) != null) f.arms = com.hoard.rpg.glass.Cloth.shield(com.hoard.rpg.House.of(e.kind.id));
            f.alpha = a * (float) Math.min(1, (34 - far) / 6);
            if (!boss) {
                float[] at = Glass.see(e.posX, e.posY + e.height + .45, e.posZ);
                if (at[2] < .4f) continue;
                f.x = at[0];
                f.y = at[1];
            } else f.alpha = 1;
            n.foes.add(f);
        }
        EntityFoe t = Mine.target();
        n.aim = t != null && t.broken() ? 2 : 0;
    }

    /** What to do, and which way it lies. */
    private static void quest(Hud.Now n, EntityPlayerSP p) {
        Quests.Quest q = Ours.TALE.now();
        n.wayFar = -1;
        if (q == null) {
            n.quest = n.questStep = "";
            return;
        }
        Quests.Step s = q.step(Ours.TALE.step(q.id));
        n.quest = q.name;
        n.questStep = s.words(Ours.TALE) + (s.many > 1 && s.many > Ours.TALE.count(q.id) && !s.deed.equals("killed") ? "  (" + Ours.TALE.count(q.id) + " of " + s.many + ")" : "");
        n.questIcon = Ours.icon(q);
        // Out by the sun it follows her: eighty blocks of dragon, and one loses her.
        double[] her = com.hoard.game.client.Sunward.face(), at = her != null ? her : where(s.where);
        if (at == null) return;
        double far = Math.sqrt((at[0] - p.posX) * (at[0] - p.posX) + (at[2] - p.posZ) * (at[2] - p.posZ));
        float[] v = Glass.see(at[0], at[1] + 2.4, at[2]);
        int w = n.wide, h = n.high;
        n.wayFar = (float) far;
        n.wayInside = v[2] > 0 && v[0] > 16 && v[0] < w - 16 && v[1] > 30 && v[1] < h - 60;
        if (n.wayInside) {
            n.wayX = v[0];
            n.wayY = v[1];
            return;
        }
        // Off the edge of what we see: it waits at the side it is on.
        double yaw = Math.toRadians(p.rotationYaw), dx = at[0] - p.posX, dz = at[2] - p.posZ, side = -dx * Math.cos(yaw) - dz * Math.sin(yaw), ahead = -dx * Math.sin(yaw) + dz * Math.cos(yaw);
        double a = Math.atan2(side, ahead);
        if (Math.abs(a) < .6) {
            n.wayX = Math.max(16, Math.min(w - 16, v[0]));
            n.wayY = Math.max(30, Math.min(h - 60, v[1]));
        } else {
            n.wayX = a > 0 ? w - 14 : 14;
            n.wayY = (float) (h * .42 + Math.min(1, (Math.abs(a) - .6) / 2) * h * .2);
        }
    }

    /** Of a mark, or of somebody. */
    static double[] where(String where) {
        if (where.equals("beacon 3") && net.minecraft.client.Minecraft.getMinecraft().thePlayer != null) {
            // Of the six, the nearest we have not been past.
            net.minecraft.entity.Entity p = net.minecraft.client.Minecraft.getMinecraft().thePlayer;
            com.hoard.engine.land.Places.Place best = null;
            for (com.hoard.engine.land.Places.Place b : com.hoard.game.Hoard.places().like("beacon ")) if (!Ours.TALE.flag(b.name.replace(' ', '.')) && (best == null || p.getDistanceSq(b.x, b.y, b.z) < p.getDistanceSq(best.x, best.y, best.z))) best = b;
            if (best != null) where = best.name;
        }
        if (where.equals("who:runa") && Ours.TALE.step("fire") == 3 && !com.hoard.game.client.Candle.burns()) {
            // It is out, or has never been lit: then the nearest fire it can be lit at. Whoever is nearer to her than to that can knock without.
            net.minecraft.entity.Entity p = net.minecraft.client.Minecraft.getMinecraft().thePlayer;
            double[] best = null;
            if (p != null) for (Places.Place l : Hoard.places().like("long lamp ")) if (l.name.endsWith(" 1") || Ours.TALE.flag("lamp." + l.name.substring(10))) {
                double d = p.getDistanceSq(l.x, l.y, l.z);
                if (best == null || d < best[3]) best = new double[]{l.x, l.y - 2, l.z, d};
            }
            double[] her = Folk.where("runa");
            if (best != null && (her == null || best[3] < p.getDistanceSq(her[0], her[1], her[2]))) return new double[]{best[0], best[1], best[2]};
        }
        if (where.startsWith("who:")) {
            // Of several, the first who has something to say to us; or else the first who is there at all.
            double[] any = null;
            for (String id : where.substring(4).split(",")) {
                double[] at = Folk.where(id);
                if (at == null) continue;
                if (com.hoard.rpg.story.People.of(id).news(Ours.TALE) != null) return at;
                if (any == null) any = at;
            }
            return any;
        }
        if (where.startsWith("seat ") || where.startsWith("lair ")) {
            // Once it is over, it is no longer the place that matters but whoever is waiting there to be spoken to, wherever that has come to.
            String id = where.substring(5);
            if (Ours.TALE.flag("down." + id)) {
                double[] them = id.equals("dirge") && Muster.stands() ? Muster.front() : Folk.where("lord." + id);
                if (them != null) return them;
            }
        }
        Spot at = Spot.of(where);
        Places.Place m = Hoard.places().one(at.mark);
        return m == null ? null : new double[]{m.x + at.dx, m.y, m.z + at.dz};
    }
}
