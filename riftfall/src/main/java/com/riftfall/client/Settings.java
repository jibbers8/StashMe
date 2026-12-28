package com.riftfall.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.common.config.Configuration;

import java.io.File;

/** Choices that belong to this computer rather than to a world: config/riftfall-client.cfg. */
final class Settings {
    /** False keeps Minecraft's own title and only adds a button to it. */
    static boolean ownTitle = true;
    static boolean hints = true;
    /** One bit for each hint already understood. */
    static int learnt;
    /** Last address joined, to save typing it twice. */
    static String address = "";
    /** What on the Seedling is being saved up for, or empty. */
    static String goal = "";
    private static Configuration file;

    private Settings() {}

    static void load() {
        file = new Configuration(new File(Minecraft.getMinecraft().mcDataDir, "config/riftfall-client.cfg"));
        ownTitle = file.getBoolean("riftfallTitle", "menus", true, "Whether Riftfall has its own title screen. If false, Minecraft's stays and gains a Riftfall button.");
        hints = file.getBoolean("hints", "menus", true, "Whether keys are explained as they become useful.");
        learnt = file.getInt("hintsLearnt", "menus", 0, 0, Integer.MAX_VALUE, "Which hints have been seen to. Set to 0 to see them again.");
        address = file.getString("lastAddress", "menus", "", "Where the last game with friends was.");
        goal = file.getString("savingFor", "menus", "", "What on the Seedling is being saved up for.");
        Feel.shake = file.getFloat("cameraShake", "menus", 1, 0, 1, "How much blows, dashes and falls move the camera. 0 is not at all. Also on the screen behind Escape during a run.");
        if (file.hasChanged()) file.save();
    }

    static void save() {
        if (file == null) return;
        file.get("menus", "cameraShake", "1.0").set(Float.toString(Feel.shake));
        file.get("menus", "hintsLearnt", 0).set(learnt);
        file.get("menus", "lastAddress", "").set(address);
        file.get("menus", "savingFor", "").set(goal);
        if (file.hasChanged()) file.save();
    }
}
