package ganymedes01.etfuturum.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

public class ModelShulkerBullet extends ModelBase {

    private final ModelRenderer plates;

    public ModelShulkerBullet() {
        plates = new ModelRenderer(this);
        plates.setTextureOffset(0, 0)
            .addBox(-4F, -4F, -1F, 8, 8, 2);
        plates.setTextureOffset(0, 10)
            .addBox(-1F, -4F, -4F, 2, 8, 8);
        plates.setTextureOffset(20, 0)
            .addBox(-4F, -1F, -4F, 8, 2, 8);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch,
        float scale) {
        plates.render(scale);
    }
}
