package ganymedes01.etfuturum.mixins.late.backhand;

import net.minecraft.block.Block;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.client.renderer.item.ItemLanternRenderer;
import xonin.backhand.api.core.BackhandUtils;

/** Mirrors the third-person lantern pose for Backhand's offhand. */
@Mixin(ModelBiped.class)
public class MixinModelBipedOffhand {

    @Shadow
    public ModelRenderer bipedLeftArm;

    @Shadow
    public boolean aimedBow;

    @Inject(method = "setRotationAngles", at = @At("RETURN"))
    private void etfu$holdOffhandLanternOut(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scaleFactor, Entity entityIn, CallbackInfo ci) {
        if (ItemLanternRenderer.renderingFirstPersonArm || this.aimedBow || !(entityIn instanceof EntityPlayer)) {
            return;
        }
        ItemStack offhand = BackhandUtils.getOffhandItem((EntityPlayer) entityIn);
        if (offhand == null) {
            return;
        }
        Block block = Block.getBlockFromItem(offhand.getItem());
        if (block == ModBlocks.LANTERN.get() || block == ModBlocks.SOUL_LANTERN.get()) {
            float sway = ItemLanternRenderer.ARM_SWAY_SPEED * ageInTicks;
            this.bipedLeftArm.rotateAngleX = ItemLanternRenderer.LANTERN_ARM_PITCH
                + MathHelper.sin(sway) * ItemLanternRenderer.ARM_SWAY_AMOUNT
                + MathHelper.cos(limbSwing * 0.6662F) * limbSwingAmount * ItemLanternRenderer.ARM_WALK_SWAY_AMOUNT;
            this.bipedLeftArm.rotateAngleZ = -MathHelper.cos(sway) * ItemLanternRenderer.ARM_SWAY_AMOUNT;
        }
    }
}
