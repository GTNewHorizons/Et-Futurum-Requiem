package ganymedes01.etfuturum.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;

import ganymedes01.etfuturum.entities.EntityShulker;

/** Stands on y = 24, with y pointing down. The shulker box draws the base and the lid too. */
public class ModelShulker extends ModelBase {

    public ModelRenderer base;
    public ModelRenderer lid;
    private final ModelRenderer head;

    private float open;
    private double rise;

    public ModelShulker() {
        textureWidth = 64;
        textureHeight = 64;

        base = new ModelRenderer(this, 0, 28);
        base.addBox(-8F, -8F, -8F, 16, 8, 16);
        base.setRotationPoint(0F, 24F, 0F);

        lid = new ModelRenderer(this, 0, 0);
        lid.addBox(-8F, -16F, -8F, 16, 12, 16);
        lid.setRotationPoint(0F, 24F, 0F);

        head = new ModelRenderer(this, 0, 52);
        head.addBox(-3F, -12F, -3F, 6, 6, 6);
        head.setRotationPoint(0F, 24F, 0F);
    }

    @Override
    public void setLivingAnimations(EntityLivingBase entity, float limbSwing, float limbSwingAmount,
        float partialTicks) {
        EntityShulker shulker = (EntityShulker) entity;
        open = shulker.getLid(partialTicks);
        rise = shulker.getLidRise(partialTicks);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch,
        float scale, Entity entity) {
        head.rotateAngleY = (float) Math.toRadians(headYaw);

        lid.rotationPointY = 24F - 16F * (float) rise;
        if (open > 0.5F) {
            lid.rotationPointY -= 0.7F * MathHelper.sin(age * 0.1F);
        }
        lid.rotateAngleY = 2F * (float) (Math.PI * rise * rise * rise * rise); // one full turn, most of it at the end
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch,
        float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, age, headYaw, headPitch, scale, entity);
        base.render(scale);
        lid.render(scale);
        head.render(scale);
    }
}
