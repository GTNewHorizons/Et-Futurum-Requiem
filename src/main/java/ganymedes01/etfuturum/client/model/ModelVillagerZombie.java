package ganymedes01.etfuturum.client.model;

import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.ModelZombieVillager;

/** Vanilla's zombie villager with the body, the arms and the legs of a villager. */
public class ModelVillagerZombie extends ModelZombieVillager {

    public ModelVillagerZombie() {
        textureWidth = 64;
        textureHeight = 64;

        bipedHead = new ModelRenderer(this, 0, 0);
        bipedHead.addBox(-4F, -10F, -4F, 8, 10, 8);
        // Nose
        bipedHead.setTextureOffset(24, 0)
            .addBox(-1F, -3F, -6F, 2, 4, 2);
        bipedHeadwear.showModel = false;

        bipedBody = new ModelRenderer(this, 16, 20);
        bipedBody.addBox(-4F, 0F, -3F, 8, 12, 6);
        // Coat
        bipedBody.setTextureOffset(0, 38)
            .addBox(-4F, 0F, -3F, 8, 18, 6, 0.5F);

        bipedRightArm = new ModelRenderer(this, 44, 38);
        bipedRightArm.setRotationPoint(-5F, 2F, 0F);
        bipedRightArm.addBox(-3F, -2F, -2F, 4, 12, 4);

        bipedLeftArm = new ModelRenderer(this, 44, 38);
        bipedLeftArm.mirror = true;
        bipedLeftArm.setRotationPoint(5F, 2F, 0F);
        bipedLeftArm.addBox(-1F, -2F, -2F, 4, 12, 4);

        bipedRightLeg = new ModelRenderer(this, 0, 22);
        bipedRightLeg.setRotationPoint(-2F, 12F, 0F);
        bipedRightLeg.addBox(-2F, 0F, -2F, 4, 12, 4);

        bipedLeftLeg = new ModelRenderer(this, 0, 22);
        bipedLeftLeg.mirror = true;
        bipedLeftLeg.setRotationPoint(2F, 12F, 0F);
        bipedLeftLeg.addBox(-2F, 0F, -2F, 4, 12, 4);
    }
}
