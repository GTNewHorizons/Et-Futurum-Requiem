package ganymedes01.etfuturum.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import ganymedes01.etfuturum.entities.EntityRabbit;

public class ModelRabbit extends ModelBase {

    /** RabbitRenderer draws babies smaller than adults, but their heads are nearly as big. */
    public static final float BABY_SIZE = 0.4F;
    private static final float BABY_HEAD_SIZE = 0.57F;

    /** With the nose and the ears. */
    private final ModelRenderer head;
    /** With the tail. */
    private final ModelRenderer body;
    /** The feet, with the thighs as their children. */
    private final ModelRenderer hindLegLeft;
    private final ModelRenderer hindLegRight;
    private final ModelRenderer frontLegLeft;
    private final ModelRenderer frontLegRight;

    public ModelRabbit() {
        textureWidth = 64;
        textureHeight = 32;

        head = new ModelRenderer(this, 32, 0);
        head.setRotationPoint(0F, 16F, -1F);
        head.addBox(-2.5F, -4F, -5F, 5, 4, 5);
        head.setTextureOffset(32, 9)
            .addBox(-0.5F, -2.5F, -5.5F, 1, 1, 1);
        head.addChild(createEar(58, 1.3F, -15F));
        head.addChild(createEar(52, -1.3F, 15F));

        body = new ModelRenderer(this, 0, 0);
        body.setRotationPoint(0F, 17.75F, 3.15F);
        body.addBox(-3F, -2.5F, -5F, 6, 5, 10);
        body.setTextureOffset(52, 6)
            .addBox(-1.5F, -0.7F, 4.4F, 3, 3, 2);
        body.rotateAngleX = radians(-20F);

        hindLegLeft = createHindLeg(3F, 26, 30);
        hindLegRight = createHindLeg(-3F, 8, 16);
        frontLegLeft = createFrontLeg(3F, 8);
        frontLegRight = createFrontLeg(-3F, 0);
    }

    private ModelRenderer createEar(int textureX, float x, float yaw) {
        ModelRenderer ear = new ModelRenderer(this, textureX, 0);
        ear.setRotationPoint(x, -4F, -0.85F);
        ear.addBox(-1F, -5F, -0.5F, 2, 5, 1);
        ear.rotateAngleY = radians(yaw);
        return ear;
    }

    private ModelRenderer createHindLeg(float x, int footTextureX, int thighTextureX) {
        ModelRenderer foot = new ModelRenderer(this, footTextureX, 24);
        foot.setRotationPoint(x, 17.5F, 3.7F);
        foot.addBox(-1F, 5.5F, -3.7F, 2, 1, 7);
        ModelRenderer thigh = new ModelRenderer(this, thighTextureX, 15);
        thigh.addBox(-1F, 0F, 0F, 2, 4, 5);
        thigh.rotateAngleX = radians(-21F);
        foot.addChild(thigh);
        return foot;
    }

    private ModelRenderer createFrontLeg(float x, int textureX) {
        ModelRenderer leg = new ModelRenderer(this, textureX, 15);
        leg.setRotationPoint(x, 17F, -1F);
        leg.addBox(-1F, 0F, -1F, 2, 7, 2);
        return leg;
    }

    private static float radians(float degrees) {
        return (float) Math.toRadians(degrees);
    }

    @Override
    public void setLivingAnimations(EntityLivingBase entity, float limbSwing, float limbSwingAmount,
        float partialTicks) {
        float stretch = MathHelper.sin((float) Math.PI * ((EntityRabbit) entity).getHopProgress(partialTicks));
        hindLegLeft.rotateAngleX = hindLegRight.rotateAngleX = radians(50F * stretch);
        frontLegLeft.rotateAngleX = frontLegRight.rotateAngleX = radians(-11F - 40F * stretch);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch,
        float scale) {
        body.render(scale);
        hindLegLeft.render(scale);
        hindLegRight.render(scale);
        frontLegLeft.render(scale);
        frontLegRight.render(scale);

        head.rotateAngleX = radians(headPitch);
        head.rotateAngleY = radians(headYaw);
        GL11.glPushMatrix();
        if (isChild) { // bigger, but still at the end of its neck
            float size = BABY_HEAD_SIZE / BABY_SIZE;
            GL11.glTranslatef(0F, (1F - size) * head.rotationPointY * scale, (1F - size) * head.rotationPointZ * scale);
            GL11.glScalef(size, size, size);
        }
        head.render(scale);
        GL11.glPopMatrix();
    }
}
