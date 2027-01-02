package ganymedes01.etfuturum.client.renderer.entity;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import ganymedes01.etfuturum.client.model.ModelShulkerBullet;

public class ShulkerBulletRenderer extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation("textures/entity/shulker/spark.png");

    private final ModelShulkerBullet model = new ModelShulkerBullet();

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        float age = entity.ticksExisted + partialTicks;
        GL11.glPushMatrix();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glTranslated(x, y + 0.15D, z);
        GL11.glRotatef(180F * MathHelper.sin(age * 0.1F), 0F, 1F, 0F);
        GL11.glRotatef(180F * MathHelper.cos(age * 0.1F), 1F, 0F, 0F);
        GL11.glRotatef(360F * MathHelper.sin(age * 0.15F), 0F, 0F, 1F);
        GL11.glScalef(0.5F, 0.5F, 0.5F);
        bindEntityTexture(entity);
        model.render(entity, 0F, 0F, age, 0F, 0F, 0.0625F);

        // The faint outer layer
        GL11.glScalef(1.5F, 1.5F, 1.5F);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1F, 1F, 1F, 0.15F);
        model.render(entity, 0F, 0F, age, 0F, 0F, 0.0625F);
        GL11.glColor4f(1F, 1F, 1F, 1F);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
