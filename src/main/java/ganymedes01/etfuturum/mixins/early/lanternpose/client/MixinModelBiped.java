package ganymedes01.etfuturum.mixins.early.lanternpose.client;

import net.minecraft.block.Block;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.client.renderer.item.ItemLanternRenderer;

/** Poses the right arm while carrying a lantern. */
@Mixin(ModelBiped.class)
public class MixinModelBiped {

    @Shadow
    public ModelRenderer bipedRightArm;

    @Shadow
    public boolean aimedBow;

    @Inject(method = "setRotationAngles", at = @At("RETURN"))
    private void etfu$holdLanternOut(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scaleFactor, Entity entityIn, CallbackInfo ci) {
        // The first-person arm shares this model, so skip the third-person pose during its draw.
        if (ItemLanternRenderer.renderingFirstPersonArm) {
            this.bipedRightArm.rotateAngleZ += ItemLanternRenderer.FIRST_PERSON_ARM_TILT;
            return;
        }
        if (this.aimedBow || !(entityIn instanceof EntityLivingBase)) {
            return;
        }
        ItemStack held = ((EntityLivingBase) entityIn).getHeldItem();
        if (held == null) {
            return;
        }
        Block block = Block.getBlockFromItem(held.getItem());
        if (block == ModBlocks.LANTERN.get() || block == ModBlocks.SOUL_LANTERN.get()) {
            float sway = ItemLanternRenderer.ARM_SWAY_SPEED * ageInTicks;
            this.bipedRightArm.rotateAngleX = ItemLanternRenderer.LANTERN_ARM_PITCH
                + MathHelper.sin(sway) * ItemLanternRenderer.ARM_SWAY_AMOUNT
                + MathHelper.cos(limbSwing * 0.6662F) * limbSwingAmount * ItemLanternRenderer.ARM_WALK_SWAY_AMOUNT;
            this.bipedRightArm.rotateAngleZ = MathHelper.cos(sway) * ItemLanternRenderer.ARM_SWAY_AMOUNT;
        }
    }
}
