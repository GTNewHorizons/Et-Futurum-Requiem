package ganymedes01.etfuturum.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

import org.lwjgl.opengl.GL11;

import ganymedes01.etfuturum.client.OpenGLHelper;
import ganymedes01.etfuturum.entities.EntityArmourStand;
import ganymedes01.etfuturum.entities.EntityArmourStand.Part;

/** The wood. RenderBiped hangs what is on the head and in the hand on bipedHead and bipedRightArm. */
public class ModelArmorStand extends ModelBiped {

    private final ModelRenderer neck;
    private final ModelRenderer basePlate;
    private boolean small;

    public ModelArmorStand() {
        super(0F, 0F, 64, 64);

        bipedHead = new WoodPart(0, 0, 0.75F); // empty, the neck is thinner than this when small
        bipedHead.setRotationPoint(0F, 1F, 0F);
        neck = new ModelRenderer(this, 0, 0);
        neck.addBox(-1F, -7F, -1F, 2, 7, 2);

        bipedBody = new WoodPart(0, 26, 0.5F);
        bipedBody.addBox(-6F, 0F, -1.5F, 12, 3, 3);
        bipedBody.setTextureOffset(16, 0)
            .addBox(-3F, 3F, -1F, 2, 7, 2);
        bipedBody.setTextureOffset(48, 16)
            .addBox(1F, 3F, -1F, 2, 7, 2);
        bipedBody.setTextureOffset(0, 48)
            .addBox(-4F, 10F, -1F, 8, 2, 2);

        bipedRightArm = new WoodPart(24, 0, 0.5F);
        bipedRightArm.addBox(-2F, -2F, -1F, 2, 12, 2);
        bipedRightArm.setRotationPoint(-5F, 2F, 0F);
        bipedLeftArm = new WoodPart(32, 16, 0.5F);
        bipedLeftArm.mirror = true;
        bipedLeftArm.addBox(0F, -2F, -1F, 2, 12, 2);
        bipedLeftArm.setRotationPoint(5F, 2F, 0F);

        bipedRightLeg = new WoodPart(8, 0, 0.5F);
        bipedRightLeg.addBox(-1F, 0F, -1F, 2, 11, 2);
        bipedRightLeg.setRotationPoint(-1.9F, 12F, 0F);
        bipedLeftLeg = new WoodPart(40, 16, 0.5F);
        bipedLeftLeg.mirror = true;
        bipedLeftLeg.addBox(-1F, 0F, -1F, 2, 11, 2);
        bipedLeftLeg.setRotationPoint(1.9F, 12F, 0F);

        basePlate = new WoodPart(0, 32, 0.5F);
        basePlate.addBox(-6F, -1F, -6F, 12, 1, 12);
        basePlate.setRotationPoint(0F, 24F, 0F);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch,
        float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, age, headYaw, headPitch, scale, entity);
        EntityArmourStand stand = (EntityArmourStand) entity;

        GL11.glPushMatrix();
        bipedHead.postRender(scale);
        if (small) {
            OpenGLHelper.scale(2F / 3F, 1F, 2F / 3F);
        }
        neck.render(scale);
        GL11.glPopMatrix();

        bipedBody.render(scale);
        bipedRightLeg.render(scale);
        bipedLeftLeg.render(scale);
        if (stand.hasArms()) {
            bipedRightArm.render(scale);
            bipedLeftArm.render(scale);
        }
        if (!stand.hasNoBasePlate()) {
            basePlate.render(scale);
        }
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch,
        float scale, Entity entity) {
        EntityArmourStand stand = (EntityArmourStand) entity;
        small = stand.isSmall();
        pose(this, stand);
        basePlate.rotateAngleY = (float) -Math.toRadians(stand.rotationYaw); // in line with the world
    }

    static void pose(ModelBiped model, EntityArmourStand stand) {
        turn(model.bipedHead, stand, Part.HEAD);
        turn(model.bipedBody, stand, Part.BODY);
        turn(model.bipedLeftArm, stand, Part.LEFT_ARM);
        turn(model.bipedRightArm, stand, Part.RIGHT_ARM);
        turn(model.bipedLeftLeg, stand, Part.LEFT_LEG);
        turn(model.bipedRightLeg, stand, Part.RIGHT_LEG);
    }

    private static void turn(ModelRenderer renderer, EntityArmourStand stand, Part part) {
        renderer.rotateAngleX = (float) Math.toRadians(stand.getAngle(part, 0));
        renderer.rotateAngleY = (float) Math.toRadians(stand.getAngle(part, 1));
        renderer.rotateAngleZ = (float) Math.toRadians(stand.getAngle(part, 2));
    }

    /** Shrinks itself, and what RenderBiped hangs on it, on small stands. */
    private class WoodPart extends ModelRenderer {

        private final float smallScale;

        private WoodPart(int textureX, int textureY, float smallScale) {
            super((ModelBase) ModelArmorStand.this, textureX, textureY);
            this.smallScale = smallScale;
        }

        @Override
        public void render(float scale) {
            GL11.glPushMatrix();
            shrink(scale);
            super.render(scale);
            GL11.glPopMatrix();
        }

        @Override
        public void postRender(float scale) {
            shrink(scale);
            super.postRender(scale);
        }

        private void shrink(float scale) {
            if (small) {
                OpenGLHelper.translate(0F, 12F * scale, 0F);
                OpenGLHelper.scale(smallScale, smallScale, smallScale);
            }
        }
    }
}
