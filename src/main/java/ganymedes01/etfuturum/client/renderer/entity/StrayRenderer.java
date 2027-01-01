package ganymedes01.etfuturum.client.renderer.entity;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelSkeleton;
import net.minecraft.client.model.ModelZombie;
import net.minecraft.client.renderer.entity.RenderSkeleton;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

public class StrayRenderer extends RenderSkeleton {

    private static final ResourceLocation SKIN = new ResourceLocation("textures/entity/skeleton/stray.png");
    private static final ResourceLocation CLOTHES = new ResourceLocation("textures/entity/skeleton/stray_overlay.png");
    /** How many pixels the clothes stick out. */
    private static final float CLOTHES_SIZE = 0.25F;

    public StrayRenderer() {
        mainModel = modelBipedMain = new ModelClothedSkeleton();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return SKIN;
    }

    /** Drawn as one model because vanilla needs all four of its extra layers for the armour. */
    private class ModelClothedSkeleton extends ModelSkeleton {

        private final ModelBiped clothes = new ModelZombie(CLOTHES_SIZE, true);

        @Override
        public void render(Entity entity, float limbSwing, float limbSwingAmount, float age, float headYaw,
            float headPitch, float scale) {
            super.render(entity, limbSwing, limbSwingAmount, age, headYaw, headPitch, scale);
            if (entity.isInvisible()) return;

            clothes.onGround = onGround;
            clothes.isRiding = isRiding;
            clothes.isChild = isChild;
            bindTexture(CLOTHES);
            clothes.render(entity, limbSwing, limbSwingAmount, age, headYaw, headPitch, scale);
        }
    }
}
