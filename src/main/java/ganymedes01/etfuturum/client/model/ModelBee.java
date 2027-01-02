package ganymedes01.etfuturum.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

import ganymedes01.etfuturum.entities.EntityBee;

/** Adults and babies have the same parts, but in other shapes and places. */
public class ModelBee extends ModelBase {

    private static final float FULL_TURN = (float) Math.PI * 2;
    /** Ticks for one bob up and down. */
    private static final float BOB = 35;
    private static final float WING_BEATS_PER_TICK = 6.7F / 20;
    /** How far the antennae are in front of the face, or both would flicker. */
    private static final float GAP = 0.01F;

    private final boolean baby;
    /** Everything hangs on this point in the middle of the bee, so that it can turn over. */
    private final ModelRenderer middle;
    private final float middleY;
    private final ModelRenderer stinger;
    private final ModelRenderer[] antennae;
    private final ModelRenderer leftWing;
    private final ModelRenderer rightWing;
    private final ModelRenderer[] legs = new ModelRenderer[3];
    private float roll;

    public ModelBee(boolean baby) {
        this.baby = baby;
        textureWidth = textureHeight = baby ? 32 : 64;
        if (baby) {
            middleY = 19.7F;
            middle = new ModelRenderer(this, 0, 0);
            middle.setRotationPoint(0, middleY, -1.9F);
            middle.addBox(-2, -0.7F, -0.1F, 4, 4, 5);
            stinger = part(13, 2, 0, 1.3F, 4.9F);
            stinger.addBox(0, 0, 0, 0, 1, 1);
            antennae = new ModelRenderer[] { part(6, 12, 1, 0.3F, -0.1F - GAP), part(0, 12, -2, 0.3F, -0.1F - GAP) };
            for (ModelRenderer antenna : antennae) {
                antenna.addBox(0, -2, -2, 1, 2, 2);
            }
            leftWing = part(-3, 9, 1, -0.7F, 0.9F);
            leftWing.mirror = true;
            leftWing.addBox(0, 0, 0, 3, 0, 3);
            rightWing = part(3, 9, -1, -0.7F, 0.9F);
            rightWing.addBox(-3, 0, 0, 3, 0, 3);
            for (int i = 0; i < 3; i++) {
                legs[i] = part(13, i, 0, 3.3F, 1.9F + i);
                legs[i].addBox(-1.5F, 0, 0, 3, 1, 0);
            }
        } else {
            middleY = 19;
            middle = new ModelRenderer(this, 0, 0);
            middle.setRotationPoint(0, middleY, 0);
            middle.addBox(-3.5F, -4, -5, 7, 7, 10);
            stinger = part(26, 7, 0, -1, 5);
            stinger.addBox(0, 0, 0, 0, 1, 2);
            antennae = new ModelRenderer[] { part(2, 0, 1.5F, -2, -5 - GAP), part(2, 3, -2.5F, -2, -5 - GAP) };
            for (ModelRenderer antenna : antennae) {
                antenna.addBox(0, -2, -3, 1, 2, 3);
            }
            leftWing = part(0, 18, 1.5F, -4, -3);
            leftWing.mirror = true;
            leftWing.addBox(0, 0, 0, 9, 0, 6);
            rightWing = part(0, 18, -1.5F, -4, -3);
            rightWing.addBox(-9, 0, 0, 9, 0, 6);
            for (int i = 0; i < 3; i++) {
                legs[i] = part(26, 1 + 2 * i, 0, 3, 2 * i - 2);
                legs[i].addBox(-3.5F, 0, 0, 7, 2, 0);
            }
        }
    }

    /** A part whose joint is at this place, seen from the middle of the bee. */
    private ModelRenderer part(int textureX, int textureY, float x, float y, float z) {
        ModelRenderer part = new ModelRenderer(this, textureX, textureY);
        part.setRotationPoint(x, y, z);
        middle.addChild(part);
        return part;
    }

    @Override
    public void setLivingAnimations(EntityLivingBase entity, float limbSwing, float limbSwingAmount,
        float partialTicks) {
        roll = ((EntityBee) entity).getRoll(partialTicks);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch,
        float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, age, yaw, pitch, scale, entity);
        middle.render(scale);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float age, float yaw, float pitch,
        float scale, Entity entity) {
        EntityBee bee = (EntityBee) entity;
        boolean sitting = bee.onGround && bee.posX == bee.prevPosX && bee.posZ == bee.prevPosZ;
        stinger.showModel = !bee.hasStung();

        // Flat on the body the wings would flicker, so they never lie down all the way
        float beat = degrees(sitting ? 1 : 27 * wave(age * WING_BEATS_PER_TICK));
        float turn = !sitting ? 0 : degrees(baby ? 20 : -15);
        rightWing.rotateAngleX = leftWing.rotateAngleX = baby ? degrees(12.5F) : 0;
        rightWing.rotateAngleY = turn;
        leftWing.rotateAngleY = -turn;
        rightWing.rotateAngleZ = beat;
        leftWing.rotateAngleZ = -beat;

        boolean bobbing = !sitting && !bee.isAngry();
        float bob = bobbing ? wave(age / BOB) : 0;
        middle.rotationPointY = middleY - 0.9F * bob;
        float tilt = bobbing ? degrees(5.5F + 4.5F * bob) : 0;
        middle.rotateAngleX = tilt + (degrees(180) - tilt) * roll;
        for (ModelRenderer antenna : antennae) {
            antenna.rotateAngleX = baby ? 0 : degrees(5) * bob;
        }
        legs[0].rotateAngleX = sitting ? 0 : bobbing ? degrees(22 - 18 * bob) : degrees(45);
        legs[1].rotateAngleX = sitting ? 0 : degrees(45);
        legs[2].rotateAngleX = sitting ? 0 : degrees(45 - 9 * bob);
    }

    /** From -1 to 1 and back once in every turn. */
    private static float wave(float turns) {
        return (float) Math.cos(turns * FULL_TURN);
    }

    private static float degrees(float degrees) {
        return (float) Math.toRadians(degrees);
    }
}
