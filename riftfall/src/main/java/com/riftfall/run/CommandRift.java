package com.riftfall.run;

import com.riftfall.Riftfall;
import com.riftfall.core.Boons;
import com.riftfall.core.Relics;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;

import java.util.ArrayList;
import java.util.List;

public class CommandRift extends CommandBase {
    private static final String[] PLAYER = {"invite", "accept", "leave", "abandon", "help"};
    private static final String[] ADMIN = {"boon", "relic", "gold", "shards", "floor", "boss", "win"};

    @Override
    public String getCommandName() {
        return "rift";
    }

    @Override
    public String getCommandUsage(ICommandSender s) {
        return "/rift [invite <player> | accept | leave | abandon]";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender s) {
        return true;
    }

    @Override
    public void processCommand(ICommandSender s, String[] a) throws CommandException {
        EntityPlayerMP p = getCommandSenderAsPlayer(s);
        if (a.length == 0) {
            if (Riftfall.commandStart || RunManager.find(p) != null) RunManager.openMenu(p);
            else RunManager.tell(p, "Craft a City Planter to find the way down.");
            return;
        }
        RunPlayer rp = RunManager.runOf(p.getUniqueID()) == null ? null : RunManager.find(p);
        String c = a[0].toLowerCase();
        if (c.equals("invite") && a.length == 2) RunManager.tell(p, RunManager.invite(p, getPlayer(s, a[1])));
        else if (c.equals("accept")) RunManager.tell(p, RunManager.accept(p));
        else if (c.equals("leave")) RunManager.tell(p, RunManager.leaveParty(p));
        else if (c.equals("abandon")) {
            if (rp == null) RunManager.tell(p, "You are not down there.");
            else rp.run.abandon(rp);
        } else if (s.canCommandSenderUseCommand(2, "rift") && admin(p, rp, c, a)) {
            notifyOperators(s, this, "Used /rift " + c);
        } else throw new WrongUsageException(getCommandUsage(s));
    }

    /** Testing shortcuts for operators. */
    private boolean admin(EntityPlayerMP p, RunPlayer rp, String c, String[] a) throws CommandException {
        if (c.equals("shards") && a.length == 2) {
            Profile f = Profile.load(p);
            f.shards = Math.max(0, f.shards + parseInt(a[1]));
            f.save(p);
            return true;
        }
        if (rp == null) return false;
        if (c.equals("boon") && a.length == 2 && Boons.get(a[1]) != null) rp.gainBoon(a[1]);
        else if (c.equals("relic") && a.length == 2 && Relics.get(a[1]) != null) rp.gainRelic(a[1]);
        else if (c.equals("gold") && a.length == 2) rp.gold = Math.max(0, rp.gold + parseInt(a[1]));
        else if (c.equals("floor") && a.length == 2) rp.run.enterFloor(parseInt(a[1], 1, 99) - 1);
        else if (c.equals("boss")) rp.run.toBoss();
        else if (c.equals("win") && rp.run.fight() != null) rp.run.fight().forceWin();
        else return false;
        rp.bloom();
        return true;
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender s, String[] a, BlockPos pos) {
        if (a.length == 1) {
            List<String> l = new ArrayList<String>(java.util.Arrays.asList(PLAYER));
            if (s.canCommandSenderUseCommand(2, "rift")) l.addAll(java.util.Arrays.asList(ADMIN));
            return getListOfStringsMatchingLastWord(a, l);
        }
        if (a.length != 2) return null;
        if (a[0].equals("invite")) return getListOfStringsMatchingLastWord(a, MinecraftServer.getServer().getAllUsernames());
        List<String> ids = new ArrayList<String>();
        if (a[0].equals("boon")) for (com.riftfall.core.Boon b : Boons.all()) ids.add(b.id);
        if (a[0].equals("relic")) for (com.riftfall.core.Relic r : Relics.all()) ids.add(r.id);
        return getListOfStringsMatchingLastWord(a, ids);
    }
}
