package com.hoard.game.client.tale;

import com.hoard.engine.land.LandFile;
import com.hoard.game.Hoard;
import com.hoard.game.client.roam.Feud;
import com.hoard.game.client.Mine;
import com.hoard.game.client.Noises;
import com.hoard.game.client.ui.Controls;
import com.hoard.game.client.ui.Hold;
import com.hoard.game.client.ui.Show;
import com.hoard.game.hero.Kit;
import com.hoard.game.world.HoardWorld;
import com.hoard.rpg.quarrel.Lines;
import com.hoard.rpg.glass.Bag;
import com.hoard.rpg.glass.Chart;
import com.hoard.rpg.glass.HearthPage;
import com.hoard.rpg.glass.PackBoard;
import com.hoard.rpg.glass.ShopPage;
import com.hoard.rpg.story.Quests;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Opens the pages that need to know what we carry, and keeps the map. */
public final class Bags {
    private static final Bag BAG = new Bag();
    private static volatile Chart chart;
    private static volatile boolean asked;
    private int ticks;

    static {
        BAG.tale = Ours.TALE;
        BAG.asks = new Bag.Asks() {
            @Override
            public void ask(String what, String id, int slot) {
                Mine.ask(what, id, slot, what.equals("upgrade") ? Kit.price(Mine.KIT.level(id), Ours.TALE.flag("freed.kiln")) : 0);
            }

            @Override
            public void buy(String shop, String id) {
                Ours.send("shop", "shop", shop, "id", id);
            }

            @Override
            public void follow(String quest) {
                Ours.TALE.followed = quest;
                Ours.send("follow", "id", quest);
            }

            @Override
            public void go(int hearth) {
                NBTTagCompound t = new NBTTagCompound();
                t.setInteger("n", hearth);
                t.setString("do", "go");
                com.hoard.game.client.ui.Curtain.drop();
                com.hoard.game.net.Wire.toServer("hearth", t);
            }

            @Override
            public void dream(String dragon, int hearth) {
                NBTTagCompound t = new NBTTagCompound();
                t.setInteger("n", hearth);
                t.setString("id", dragon);
                com.hoard.game.client.ui.Curtain.drop();
                com.hoard.game.net.Wire.toServer("dream", t);
            }
        };
    }

    /** What we have now. */
    static Bag fill() {
        Kit k = Mine.KIT;
        BAG.weapons.clear();
        BAG.weapons.putAll(k.weapons);
        BAG.hand = k.hand.clone();
        BAG.held = k.held;
        BAG.worn = k.worn.clone();
        BAG.ready = k.ready.clone();
        BAG.armour = k.armour;
        BAG.armours.clear();
        BAG.armours.addAll(k.armours);
        BAG.charms.clear();
        BAG.charms.addAll(k.charms);
        BAG.spells.clear();
        BAG.spells.addAll(k.spells);
        BAG.skills.clear();
        BAG.skills.addAll(k.skills);
        BAG.points = k.points;
        BAG.dragon = Ours.dragon;
        BAG.stage = Ours.stage;
        BAG.ends = k.ends;
        BAG.flasks = k.flasks;
        BAG.flasksMost = k.flasksMost;
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        if (p != null) {
            BAG.x = p.posX;
            BAG.z = p.posZ;
            BAG.yaw = p.rotationYaw;
        }
        if (chart != null) chart.green(Ours.TALE.flag("freed.hawthorn"));
        Quests.Quest q = Ours.TALE.now();
        BAG.way = q == null ? null : Tells.where(q.step(Ours.TALE.step(q.id)).where);
        return BAG;
    }

    private static volatile int failed;

    static Chart chart() {
        if (chart == null && !asked) {
            asked = true;
            Thread t = new Thread("Hoard map") {
                @Override
                public void run() {
                    try {
                        LandFile l = Hoard.land();
                        if (l != null) chart = new Chart(l);
                    } catch (Throwable e) {
                        Hoard.LOG.error("The map could not be drawn", e);
                        // Twice more, and then it is not going to.
                        if (++failed < 3) asked = false;
                    }
                }
            };
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            t.start();
        }
        return chart;
    }

    /** What we have seen of the country, as the server last wrote it down. */
    static void seen(byte[] b) {
        Chart c = chart;
        if (b.length != Chart.ACROSS * Chart.ACROSS / 8) return;
        if (c == null) {
            before = b;
            return;
        }
        System.arraycopy(b, 0, c.seen, 0, b.length);
        c.stale();
    }

    private static byte[] before;
    static byte[] trod = new byte[0];

    static void forget() {
        trod = new byte[0];
        before = null;
        Chart c = chart;
        if (c == null) return;
        java.util.Arrays.fill(c.seen, (byte) 0);
        c.stale();
    }

    public static void pack(int page) {
        pack(page, null);
    }

    private static void pack(int page, Runnable after) {
        fill();
        Noises.near("ui.open", .8f, 1);
        PackBoard p = new PackBoard(BAG, chart(), Hoard.places(), page);
        p.after = after;
        Show.open(p);
    }

    static void hearth(final int n) {
        fill();
        Show.open(new HearthPage(BAG, chart(), Hoard.places(), n, new HearthPage.Acts() {
            @Override
            public void pack(int page) {
                Bags.pack(page, () -> Bags.hearth(n));
            }

            @Override
            public void burn() {
                NBTTagCompound t = new NBTTagCompound();
                t.setInteger("n", n);
                t.setString("do", "burn");
                com.hoard.game.net.Wire.toServer("hearth", t);
            }

            @Override
            public boolean evening() {
                return Sky.hour == 1;
            }

            @Override
            public void sit() {
                Sky.hour = 1 - Sky.hour;
            }
        }));
    }

    static void shop(final String shop, final Folk.One who) {
        fill();
        Show.open(new ShopPage(shop, who.who.called, BAG, new ShopPage.Acts() {
            @Override
            public int price(int level) {
                return Kit.price(level, Ours.TALE.flag("freed.kiln"));
            }

            @Override
            public int cost(com.hoard.rpg.Shops.Ware v) {
                return Feud.price(shop, v.cost);
            }

            @Override
            public String dear() {
                return Feud.price(shop, 200) > 205 ? Lines.of("dear " + (shop.equals("inn") ? "innkeep" : shop)).get(0) : "";
            }

            @Override
            public void clang() {
                Noises.near("anvil", 1, .94f + (float) Math.random() * .08f);
                who.act("work");
            }

            @Override
            public void out() {
                Show.open(null);
            }
        }));
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || !HoardWorld.is(mc.theWorld)) return;
        // Whatever we asked for has come: the page shows it at once.
        if (mc.currentScreen instanceof Show) fill();
        Chart c = chart();
        if (c != null) {
            if (Show.now() instanceof PackBoard) ((PackBoard) Show.now()).dry(c, Hoard.places());
            else if (Show.now() instanceof HearthPage) ((HearthPage) Show.now()).dry(c, Hoard.places());
            if (before != null) {
                seen(before);
                before = null;
            }
            if (++ticks % 10 == 0) {
                if (Chart.walk(c.seen, mc.thePlayer.posX, mc.thePlayer.posZ, 72)) c.stale();
                if (mc.thePlayer.onGround) trod = Chart.tread(trod, mc.thePlayer.posX, mc.thePlayer.posZ);
            }
            if (c.trod != trod) {
                c.trod = trod;
                c.stale();
            }
        }
        boolean pack = false, map = false;
        while (Controls.PACK.isPressed()) pack = true;
        while (Controls.MAP.isPressed()) map = true;
        if (mc.currentScreen != null || Hold.on() || Mine.dying()) return;
        if (pack) pack(-1);
        else if (map) pack(PackBoard.MAP);
    }
}
