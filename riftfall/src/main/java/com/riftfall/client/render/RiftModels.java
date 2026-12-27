package com.riftfall.client.render;

import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelEnderman;
import net.minecraft.client.model.ModelIronGolem;
import net.minecraft.client.model.ModelSkeleton;
import net.minecraft.client.model.ModelWitch;
import net.minecraft.client.model.ModelZombie;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;

/** Vanilla models with their casts to vanilla entities removed, and windup poses added. */
final class RiftModels {
    private RiftModels() {}

    /** Arms at the sides, weapon hand raised while winding up. */
    private static void armed(ModelBiped m, EntityRiftMob e, float limbSwing, float limbAmount, float age) {
        Anim a = Anim.of(e);
        float blow = a.blow(m.swingProgress), walk = MathHelper.cos(limbSwing * .6662f) * limbAmount;
        float sway = MathHelper.cos(age * .09f) * .05f + .05f;
        m.bipedRightArm.rotateAngleX = Anim.pose(-walk - .15f, -2.5f, -.7f, a.windup, blow);
        m.bipedRightArm.rotateAngleY = -.35f * blow;
        m.bipedRightArm.rotateAngleZ = sway;
        m.bipedLeftArm.rotateAngleX = Anim.pose(walk, .5f, .6f, a.windup, blow);
        m.bipedLeftArm.rotateAngleY = 0;
        m.bipedLeftArm.rotateAngleZ = -sway;
    }

    static final class Zombie extends ModelZombie {
        Zombie(float size, boolean armor) {
            super(size, armor);
        }

        @Override
        public void setRotationAngles(float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale, Entity e) {
            super.setRotationAngles(limbSwing, limbAmount, age, yaw, pitch, scale, e);
            EntityRiftMob m = (EntityRiftMob) e;
            if (m.kind != MobKind.HUSK) armed(this, m, limbSwing, limbAmount, age);
        }
    }

    static final class Skeleton extends ModelSkeleton {
        Skeleton(float size, boolean armor) {
            super(size, armor);
        }

        @Override
        public void setLivingAnimations(EntityLivingBase e, float limbSwing, float limbAmount, float partial) {
            // Vanilla casts to EntitySkeleton here.
        }

        @Override
        public void setRotationAngles(float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale, Entity e) {
            super.setRotationAngles(limbSwing, limbAmount, age, yaw, pitch, scale, e);
            EntityRiftMob m = (EntityRiftMob) e;
            if (m.kind == MobKind.DREADNOUGHT) {
                armed(this, m, limbSwing, limbAmount, age);
                return;
            }
            float aim = Anim.of(m).windup, half = (float) Math.PI / 2, bob = MathHelper.sin(age * .067f) * .05f;
            if (m.kind == MobKind.BONE_ARCHER) {
                bipedRightArm.rotateAngleX = -.9f + (bipedHead.rotateAngleX - half + .9f) * aim + bob;
                bipedRightArm.rotateAngleY = -.1f + bipedHead.rotateAngleY * aim;
                bipedLeftArm.rotateAngleX = -.7f + (bipedHead.rotateAngleX - half + .7f) * aim - bob;
                bipedLeftArm.rotateAngleY = .5f + bipedHead.rotateAngleY * aim;
            } else {
                // Casters hold their focus out and push it forward.
                bipedRightArm.rotateAngleX = -.8f - .9f * aim + bob;
                bipedRightArm.rotateAngleY = -.15f;
                bipedLeftArm.rotateAngleX = -.2f - 1.4f * aim - bob;
                bipedLeftArm.rotateAngleY = .15f;
            }
            bipedRightArm.rotateAngleZ = 0;
            bipedLeftArm.rotateAngleZ = 0;
        }
    }

    static final class Golem extends ModelIronGolem {
        @Override
        public void setLivingAnimations(EntityLivingBase e, float limbSwing, float limbAmount, float partial) {
            Anim a = Anim.of((EntityRiftMob) e);
            float blow = a.blow(swingProgress), wave = triangle(limbSwing, 13f);
            ironGolemRightArm.rotateAngleX = Anim.pose((-.2f + 1.5f * wave) * limbAmount, -2.4f, -.5f, a.windup, blow);
            ironGolemLeftArm.rotateAngleX = Anim.pose((-.2f - 1.5f * wave) * limbAmount, -2.4f, -.5f, a.windup, blow);
        }

        private static float triangle(float v, float period) {
            return (Math.abs(v % period - period * .5f) - period * .25f) / (period * .25f);
        }
    }

    static final class Enderman extends ModelEnderman {
        Enderman() {
            super(0f);
        }

        @Override
        public void setRotationAngles(float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale, Entity e) {
            float blow = Anim.of((EntityRiftMob) e).blow(swingProgress);
            isAttacking = blow > .05f;
            super.setRotationAngles(limbSwing, limbAmount, age, yaw, pitch, scale, e);
            bipedRightArm.rotateAngleX -= 1.4f * blow;
            bipedLeftArm.rotateAngleX -= 1.4f * blow;
        }
    }

    static final class Witch extends ModelWitch {
        Witch() {
            super(0f);
        }

        @Override
        public void setRotationAngles(float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale, Entity e) {
            super.setRotationAngles(limbSwing, limbAmount, age, yaw, pitch, scale, e);
            Anim a = Anim.of((EntityRiftMob) e);
            villagerArms.rotateAngleX = Anim.pose(-.75f, -2.1f, -1.2f, a.windup, a.blow(swingProgress));
        }
    }
}
