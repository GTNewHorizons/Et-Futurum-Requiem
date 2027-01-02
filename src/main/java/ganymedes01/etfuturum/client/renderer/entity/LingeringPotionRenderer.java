package ganymedes01.etfuturum.client.renderer.entity;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import ganymedes01.etfuturum.ModItems;
import ganymedes01.etfuturum.client.OpenGLHelper;
import ganymedes01.etfuturum.entities.EntityLingeringPotion;

public class LingeringPotionRenderer extends RenderSnowball {

    public LingeringPotionRenderer() {
        super(ModItems.LINGERING_POTION.get());
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float p_76986_8_, float p_76986_9_) {
        if (!(entity instanceof EntityLingeringPotion)) return;

        ItemStack stack = ((EntityLingeringPotion) entity).getStack();
        if (stack == null || stack.getItem() == null) return;

        int passes;
        if (stack.getItem()
            .requiresMultipleRenderPasses())
            passes = stack.getItem()
                .getRenderPasses(0);
        else passes = 1;

        OpenGLHelper.pushMatrix();
        OpenGLHelper.translate(x, y, z);
        OpenGLHelper.enableRescaleNormal();
        OpenGLHelper.scale(0.5F, 0.5F, 0.5F);
        bindEntityTexture(entity);

        for (int pass = 0; pass < passes; pass++) {
            IIcon icon = stack.getItem()
                .getIcon(stack, pass);

            if (icon != null) {
                OpenGLHelper.pushMatrix();
                OpenGLHelper.colour(
                    stack.getItem()
                        .getColorFromItemStack(stack, pass));
                func_77026_a(Tessellator.instance, icon); // Draws it facing the camera
                OpenGLHelper.popMatrix();
            }
        }

        OpenGLHelper.colour(1, 1, 1);
        OpenGLHelper.disableRescaleNormal();
        OpenGLHelper.popMatrix();
    }
}
