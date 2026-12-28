package ganymedes01.etfuturum.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

public class ModelEndermite extends ModelBase {

    private static final float TICKS_PER_SWING = 7F;
    /** How far each part's swing is behind that of the part before it. */
    private static final float DELAY = radians(27F);

    /** From the head to the tail, like the numbers below. */
    private final ModelRenderer[] parts = { createPart(0, 4, 3, 2, -3.5F), createPart(5, 6, 4, 5, 0F),
        createPart(14, 3, 3, 1, 3F), createPart(18, 1, 2, 1, 4F) };
    private static final float[] TURN = { radians(5.4F), radians(3.6F), radians(1.8F), radians(3.6F) };
    /** In pixels to each side. */
    private static final float[] SLIDE = { 0.63F, 0.31F, 0F, 0.31F };

    private static float radians(float degrees) {
        return degrees * (float) Math.PI / 180F;
    }

    /** Stands on the ground and turns around its middle, which is at z. */
    private ModelRenderer createPart(int textureY, int width, int height, int length, float z) {
        ModelRenderer part = new ModelRenderer(this, 0, textureY);
        part.setRotationPoint(0F, 24F, z);
        part.addBox(-width / 2F, -height, -length / 2F, width, height, length);
        return part;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch,
        float scale) {
        float swing = age / TICKS_PER_SWING * 2F * (float) Math.PI;
        for (int i = 0; i < parts.length; i++) {
            float partSwing = swing - i * DELAY;
            parts[i].rotateAngleY = MathHelper.cos(partSwing) * TURN[i];
            parts[i].rotationPointX = MathHelper.sin(partSwing) * SLIDE[i];
            parts[i].render(scale);
        }
    }
}
