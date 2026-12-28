package ganymedes01.etfuturum.client.model;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;

import ganymedes01.etfuturum.entities.EntityArmourStand;

/** Vanilla's armour, moved a little to fit the wood. */
public class ModelArmorStandArmor extends ModelBiped {

    public ModelArmorStandArmor(float size) {
        super(size);
        bipedHead.rotationPointY = 1F;
        bipedRightLeg.rotationPointY = 11F;
        bipedLeftLeg.rotationPointY = 11F;

        // Vanilla shrinks the hat layer with the body, so on a small stand it only fits as part of the head
        bipedHead.setTextureOffset(32, 0)
            .addBox(-4F, -8F, -4F, 8, 8, 8, size + 0.5F);
        bipedHeadwear.cubeList.clear();
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch,
        float scale, Entity entity) {
        ModelArmorStand.pose(this, (EntityArmourStand) entity);
    }
}
