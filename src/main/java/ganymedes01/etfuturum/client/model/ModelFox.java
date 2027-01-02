package ganymedes01.etfuturum.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import ganymedes01.etfuturum.entities.EntityFox;

public class ModelFox extends ModelBase {

    /** With the ears and the nose. FoxRenderer hangs the held item on it. */
    public final ModelRenderer head;
    /** With the tail as its child. */
    private final ModelRenderer body;
    private final ModelRenderer tail;
    private final ModelRenderer backLegRight;
    private final ModelRenderer backLegLeft;
    private final ModelRenderer frontLegRight;
    private final ModelRenderer frontLegLeft;

    public ModelFox() {
        textureWidth = 48;
        textureHeight = 32;

        head = new ModelRenderer(this, 1, 5);
        head.addBox(-3F, -2F, -5F, 8, 6, 6);
        head.setTextureOffset(8, 1)
            .addBox(-3F, -4F, -4F, 2, 2, 1);
        head.setTextureOffset(15, 1)
            .addBox(3F, -4F, -4F, 2, 2, 1);
        head.setTextureOffset(6, 18)
            .addBox(-1F, 2F, -8F, 4, 2, 3);

        body = new ModelRenderer(this, 24, 15);
        body.addBox(-3F, 4F, -3F, 6, 11, 6);
        tail = new ModelRenderer(this, 30, 0);
        tail.addBox(-2F, 0F, -2.5F, 4, 9, 5);
        body.addChild(tail);

        backLegRight = createLeg(13);
        backLegLeft = createLeg(4);
        frontLegRight = createLeg(13);
        frontLegLeft = createLeg(4);
    }

    private ModelRenderer createLeg(int textureX) {
        ModelRenderer leg = new ModelRenderer(this, textureX, 24);
        leg.addBox(-1F, 0F, -1F, 2, 6, 2);
        return leg;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch,
        float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, age, headYaw, headPitch, scale, entity);
        if (!isChild) {
            head.render(scale);
            renderBody(scale);
            return;
        }

        GL11.glPushMatrix();
        GL11.glScalef(0.75F, 0.75F, 0.75F);
        GL11.glTranslatef(0F, 8F * scale, 3.35F * scale);
        head.render(scale);
        GL11.glPopMatrix();

        GL11.glPushMatrix();
        GL11.glScalef(0.5F, 0.5F, 0.5F);
        GL11.glTranslatef(0F, 24F * scale, 0F);
        renderBody(scale);
        GL11.glPopMatrix();
    }

    private void renderBody(float scale) {
        body.render(scale);
        backLegRight.render(scale);
        backLegLeft.render(scale);
        frontLegRight.render(scale);
        frontLegLeft.render(scale);
    }

    /** Puts everything in place for the pose. */
    @Override
    public void setLivingAnimations(EntityLivingBase entity, float limbSwing, float limbSwingAmount,
        float partialTicks) {
        EntityFox fox = (EntityFox) entity;
        float sunk = fox.getBodyRotationHeightOffset(partialTicks);
        boolean asleep = fox.isPlayerSleeping();

        head.setRotationPoint(-1F, 16.5F + sunk, -3F);
        head.rotateAngleZ = fox.getHeadRoll(partialTicks);
        body.setRotationPoint(0F, 16.5F + sunk, -6F);
        setAngles(body, 90F, 0F);
        tail.setRotationPoint(0F, 15F, 1F);
        setAngles(tail, -3F, 0F);

        float swing = MathHelper.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
        setLeg(backLegRight, -2F, 18F, 7F, swing);
        setLeg(backLegLeft, 2F, 18F, 7F, -swing);
        setLeg(frontLegRight, -2F, 18F, 0F, -swing);
        setLeg(frontLegLeft, 2F, 18F, 0F, swing);
        backLegRight.showModel = backLegLeft.showModel = !asleep;
        frontLegRight.showModel = frontLegLeft.showModel = !asleep;

        if (fox.isInSneakingPose()) {
            setAngles(body, 96F, 0F);
        } else if (asleep) {
            head.setRotationPoint(1F, 19.5F, -3F);
            body.setRotationPoint(0.5F, 21F, isChild ? -2F : -6F);
            setAngles(body, 90F, -90F);
            tail.setRotationPoint(0F, 15.75F, -1.8F);
            setAngles(tail, isChild ? -125F : -150F, 0F);
        } else if (fox.isSitting()) {
            if (isChild) {
                head.setRotationPoint(-1F, 13F, -3.75F);
            } else {
                head.setRotationPoint(-1F, 10F, -0.25F);
            }
            body.setRotationPoint(0F, 9.2F, -3.4F);
            setAngles(body, 30F, 0F);
            tail.setRotationPoint(0F, 14F, -0.5F);
            setAngles(tail, 45F, 0F);
            setLeg(backLegRight, -2F, 21.6F, 6.25F, (float) Math.toRadians(-75D));
            setLeg(backLegLeft, 2F, 21.6F, 6.25F, (float) Math.toRadians(-75D));
            frontLegRight.rotateAngleX = frontLegLeft.rotateAngleX = (float) Math.toRadians(-15D);
        }
    }

    /** Adds the head and the small movements. */
    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch,
        float scale, Entity entity) {
        EntityFox fox = (EntityFox) entity;
        head.rotateAngleX = 0F;
        head.rotateAngleY = 0F;
        float wiggle = 0F;

        if (fox.isPlayerSleeping()) {
            head.rotateAngleY = (float) Math.toRadians(-120D);
            head.rotateAngleZ = MathHelper.cos(age * 0.05F) * 0.045F; // breathing
        } else if (fox.isStuckInSnow()) {
            float paddle = MathHelper.cos(age * 0.6662F) * 0.1F;
            backLegRight.rotateAngleX = frontLegLeft.rotateAngleX = paddle;
            backLegLeft.rotateAngleX = frontLegRight.rotateAngleX = -paddle;
        } else if (fox.isInSneakingPose()) {
            wiggle = MathHelper.cos(age) * 0.01F;
        } else {
            head.rotateAngleX = (float) Math.toRadians(headPitch);
            head.rotateAngleY = (float) Math.toRadians(headYaw);
        }

        body.rotateAngleY = wiggle;
        backLegRight.rotateAngleZ = backLegLeft.rotateAngleZ = wiggle;
        frontLegRight.rotateAngleZ = frontLegLeft.rotateAngleZ = wiggle;
    }

    private static void setAngles(ModelRenderer part, float x, float z) {
        part.rotateAngleX = (float) Math.toRadians(x);
        part.rotateAngleZ = (float) Math.toRadians(z);
    }

    private static void setLeg(ModelRenderer leg, float x, float y, float z, float angle) {
        leg.setRotationPoint(x, y, z);
        leg.rotateAngleX = angle;
    }
}
