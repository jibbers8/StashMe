package com.hoard.game.fight;

import com.hoard.game.hero.Hero;
import com.hoard.game.net.Wire;
import com.hoard.rpg.Down;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/** Down on our knees, and up again with a friend's help: {@link Down} says when, and here it is done. Alone nobody ever gets here. */
public final class Downs {
    private Downs() {
    }

    static void register() {
        // "who" is the one he takes hold of, or -1 when he lets go; "out": one who is down has had enough of waiting.
        Wire.onServer("pull", (p, t) -> {
            Fighter f = Fighter.of(p);
            if (!t.getBoolean("out")) f.pulls = f.isDying() ? -1 : t.getInteger("who");
            else if (f.down != null && f.down.left() < Down.LASTS / 20f - 1) out(f);
        });
    }

    /** How many friends of his are on their feet. */
    private static int standing(Fighter f) {
        int n = 0;
        for (EntityPlayer o : f.p.worldObj.playerEntities) if (o != f.p && o instanceof EntityPlayerMP && o.isEntityAlive() && !o.isSpectator() && !Fighter.of((EntityPlayerMP) o).isDying()) n++;
        return n;
    }

    /** His health is gone. True if he only goes down. */
    static boolean begin(Fighter f, Entity by) {
        if (!Down.goes(standing(f), f.p.posY > 0)) return false;
        f.down = new Down();
        f.by = by == null ? "" : by.getName();
        f.pulls = -1;
        f.finishing = null;
        tell(f, "");
        return true;
    }

    static void tick(Fighter f) {
        String who = "";
        for (EntityPlayer o : f.p.worldObj.playerEntities) {
            if (o == f.p || !(o instanceof EntityPlayerMP)) continue;
            Fighter g = Fighter.of((EntityPlayerMP) o);
            if (g.pulls != f.p.getEntityId()) continue;
            if (g.isDying() || o.getDistanceToEntity(f.p) > Down.REACH) g.pulls = -1;
            else who = o.getName();
        }
        float was = f.down.pulled();
        Down.Now now = f.down.tick(!who.isEmpty(), standing(f), f.p.posY > 0);
        if (now == Down.Now.OUT) out(f);
        else if (now == Down.Now.UP) up(f, who);
        else if (f.now % 5 == 0 || was > 0 != f.down.pulled() > 0) tell(f, who);
    }

    private static void tell(Fighter f, String who) {
        NBTTagCompound t = new NBTTagCompound();
        t.setFloat("left", f.down.left());
        t.setFloat("pull", f.down.pulled());
        t.setString("who", who);
        Wire.to(f.p, "down", t);
    }

    /** Nobody came. From here it goes as it does for somebody who is alone. */
    private static void out(Fighter f) {
        f.down = null;
        f.die(f.by);
    }

    private static void up(Fighter f, String who) {
        f.down = null;
        f.dying = -1;
        Hero.of(f.p).page("fight").removeTag("fell");
        f.p.setHealth(f.p.getMaxHealth() * Down.PART);
        f.stamina = 100;
        f.owed = 0;
        f.mercyUntil = f.now + 40;
        for (EntityPlayer o : f.p.worldObj.playerEntities) if (o instanceof EntityPlayerMP && Fighter.of((EntityPlayerMP) o).pulls == f.p.getEntityId()) Fighter.of((EntityPlayerMP) o).pulls = -1;
        NBTTagCompound t = new NBTTagCompound();
        t.setString("who", who);
        Wire.to(f.p, "raised", t);
        f.vigour();
    }

    /** What they were fighting is over: whoever is still on his knees gets up to see it. */
    public static void all(World w) {
        for (EntityPlayer o : w.playerEntities) if (o instanceof EntityPlayerMP && Fighter.of((EntityPlayerMP) o).down != null) up(Fighter.of((EntityPlayerMP) o), "");
    }
}
