package com.hoard.game.client.roam;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** Four of the dead with a fifth on their shoulders, going the wrong way with great courtesy. */
final class Coffin extends Play {
    private final Body[] four = new Body[4];
    private Stuff box;
    /** Whoever is in it: only his voice, and as much of him as the box has. */
    private Body him;
    private double cx, cz;
    private float ways, lid;

    Coffin() {
        super("coffin");
        least = 9;
        most = 46;
    }

    @Override
    void set() {
        for (int i = 0; i < 4; i++) {
            four[i] = put("bones", i % 2 == 0 ? -.55 : .55, i < 2 ? -.75 : .75, 0);
            four[i].held = true;
            // Two of them have it on the other shoulder.
            four[i].mood(Motion.CARRY);
            four[i].m.mood = Motion.CARRY;
            four[i].m.moodIn = 1;
            four[i].girth = .5;
        }
        him = put("bones", 0, 0, 0);
        him.hidden = him.held = true;
        him.girth = 0;
        box = new Stuff("coffin", x, y + 1.45, z, yaw);
        cx = x;
        cz = z;
        ways = yaw;
        lid = 0;
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        double far = Math.hypot(p.posX - cx, p.posZ - cz);
        float pace = 0;
        switch (beat) {
            case 1:
                pace = .9f;
                if (far < 6.5 || t > 16) {
                    four[0].say(far < 12 ? "After you." : "Is it this way?");
                    beat(far < 12 ? 2 : 3);
                }
                break;
            case 2:
                if (when(2.4, dt)) four[1].say("No, no. After you, sir.");
                if (when(5, dt)) four[2].say("We're in no hurry, sir. Any of us.");
                if (t > 7.6f) beat(3);
                break;
            case 3:
                // Somebody knocks. It is from the inside.
                if (when(.6, dt) || when(.85, dt) || when(1.1, dt)) Noises.at("step.wood", cx, y + 1.8, cz, 1.4f, .7f);
                lid += ((t > 1.7f && t < 7.4f ? 1 : 0) - lid) * Math.min(1, dt * 6);
                if (when(2.4, dt)) him.say("Left at the willow. I told you. I did tell you.");
                if (when(6, dt)) four[3].say("He's never been wrong yet.");
                if (when(7.5, dt)) Noises.at("chest", cx, y + 1.8, cz, 1, .8f);
                if (t > 8.6f) beat(4);
                break;
            case 4:
                // Round they go, all four, with very small steps.
                float left = net.minecraft.util.MathHelper.wrapAngleTo180_float(yaw + 180 - ways);
                ways += Math.max(-34 * dt, Math.min(34 * dt, left));
                if (Math.abs(left) < 1) {
                    if (far < 14) four[2].say("Mind how you go, sir. We didn't.");
                    end();
                    beat(5);
                }
                break;
            case 5:
                pace = 1;
                break;
            default:
        }
        double r = Math.toRadians(ways), nx = cx - Math.sin(r) * pace * dt, nz = cz + Math.cos(r) * pace * dt;
        if (Math.abs(floor(nx, nz) - box.y + 1.45) < 1.4) {
            cx = nx;
            cz = nz;
        }
        for (int i = 0; i < 4; i++) {
            double right = i % 2 == 0 ? -.55 : .55, on = i < 2 ? .75 : -.75, px = cx - Math.cos(r) * right - Math.sin(r) * on, pz = cz - Math.sin(r) * right + Math.cos(r) * on;
            Body b = four[i];
            double moved = Math.hypot(px - b.x, pz - b.z);
            b.m.walked += moved;
            b.m.forward = b.speed = dt > 0 ? (float) (moved / dt) : 0;
            b.y += (floor(px, pz) - b.y) * Math.min(1, dt * 12);
            b.x = px;
            b.z = pz;
            b.yaw = ways;
            b.watches = beat == 2 && i < 2;
        }
        him.x = cx;
        him.y = box.y - .9;
        him.z = cz;
        box.x = cx;
        box.z = cz;
        box.yaw = ways;
        box.y += ((four[0].y + four[1].y + four[2].y + four[3].y) / 4 + 1.45 + Math.abs(Math.sin(four[0].m.walked * 3)) * .04 - box.y) * Math.min(1, dt * 14);
    }

    @Override
    void show(Stage s, float dt) {
        // His head comes up under the lid as far as his eyes.
        box.pose.clear().turn("lid", 0, 0, 38 * lid).move("him", 0, 7 * lid - 1, 0).settle();
        box.show(s);
    }

    @Override
    void struck(Body b) {
        b.say("That's all right, sir. It's been worse.");
    }
}
