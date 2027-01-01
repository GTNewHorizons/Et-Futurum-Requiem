package ganymedes01.etfuturum.client.renderer.entity;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import ganymedes01.etfuturum.client.model.ModelRabbit;
import ganymedes01.etfuturum.entities.EntityRabbit;

public class RabbitRenderer extends RenderLiving {

    /** In the order of the saved type numbers. */
    private static final ResourceLocation[] TEXTURES = { texture("brown"), texture("white"), texture("black"),
        texture("white_splotched"), texture("gold"), texture("salt") };
    private static final ResourceLocation TOAST = texture("toast");

    public RabbitRenderer() {
        super(new ModelRabbit(), 0.3F);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("textures/entity/rabbit/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        EntityRabbit rabbit = (EntityRabbit) entity;
        String name = EnumChatFormatting.getTextWithoutFormattingCodes(rabbit.getCustomNameTag());
        if ("Toast".equals(name)) return TOAST;
        int type = rabbit.getRabbitType();
        return TEXTURES[type >= 0 && type < TEXTURES.length ? type : 0];
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partialTicks) {
        float size = entity.isChild() ? ModelRabbit.BABY_SIZE : 0.6F;
        GL11.glScalef(size, size, size);
    }
}
