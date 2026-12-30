package ganymedes01.etfuturum.mixins.early.lanternpose.client;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import cpw.mods.fml.common.Loader;
import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.client.renderer.item.ItemLanternRenderer;
import xonin.backhand.client.utils.BackhandRenderHelper;

/** Renders a held lantern in the first-person arm frame. */
@Mixin(value = ItemRenderer.class, priority = 900)
public abstract class MixinItemRenderer {

    @Shadow
    private ItemStack itemToRender;

    @Unique
    private ItemStack etfu$heldLantern;

    @Unique
    private final RenderBlocks etfu$renderBlocks = new RenderBlocks();

    @Inject(method = "renderItemInFirstPerson", at = @At("HEAD"))
    private void etfu$armInsteadOfLantern(float partialTicks, CallbackInfo ci) {
        ItemLanternRenderer.firstPersonMainHand = (Object) this == Minecraft.getMinecraft().entityRenderer.itemRenderer;
        if (!ItemLanternRenderer.firstPersonMainHand
            && !(Loader.isModLoaded("backhand") && (Object) this == BackhandRenderHelper.itemRenderer)) {
            return;
        }
        ItemStack held = this.itemToRender;
        if (held == null || Minecraft.getMinecraft().thePlayer.isInvisible()) {
            return;
        }
        Block block = Block.getBlockFromItem(held.getItem());
        if (block != ModBlocks.LANTERN.get() && block != ModBlocks.SOUL_LANTERN.get()) {
            return;
        }
        // Make vanilla render the empty-hand arm; keep the stack to restore afterwards.
        this.etfu$heldLantern = held;
        this.itemToRender = null;
    }

    @ModifyExpressionValue(
        method = "renderItemInFirstPerson",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityClientPlayerMP;isInvisible()Z"))
    private boolean etfu$allowLanternArm(boolean invisible) {
        return this.etfu$heldLantern == null || ItemLanternRenderer.firstPersonMainHand ? invisible
            : Minecraft.getMinecraft().thePlayer.isInvisible();
    }

    /** Draws the first-person arm and attaches the lantern when held. */
    @Redirect(
        method = "renderItemInFirstPerson",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/RenderPlayer;renderFirstPersonArm(Lnet/minecraft/entity/player/EntityPlayer;)V",
            ordinal = 1))
    private void etfu$armAndLantern(RenderPlayer renderPlayer, EntityPlayer player) {
        if (this.etfu$heldLantern == null) {
            renderPlayer.renderFirstPersonArm(player);
            return;
        }
        ItemLanternRenderer.applyFirstPersonArmOffset();
        ItemLanternRenderer.renderingFirstPersonArm = true;
        try {
            renderPlayer.renderFirstPersonArm(player);
        } finally {
            ItemLanternRenderer.renderingFirstPersonArm = false;
        }
        Block block = Block.getBlockFromItem(this.etfu$heldLantern.getItem());
        if (block != null) {
            ItemLanternRenderer.drawFirstPersonHangingLantern(this.etfu$renderBlocks, block);
        }
    }

    @Inject(method = "renderItemInFirstPerson", at = @At("RETURN"))
    private void etfu$restoreLantern(float partialTicks, CallbackInfo ci) {
        if (this.etfu$heldLantern != null) {
            this.itemToRender = this.etfu$heldLantern;
            this.etfu$heldLantern = null;
        }
    }
}
