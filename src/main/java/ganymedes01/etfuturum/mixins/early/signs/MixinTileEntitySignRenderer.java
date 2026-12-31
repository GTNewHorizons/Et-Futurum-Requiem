package ganymedes01.etfuturum.mixins.early.signs;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.tileentity.TileEntitySignRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ganymedes01.etfuturum.ducks.ISign;

/**
 * Render back text and apply dye color on signs
 * 
 * @author mosesyu1028
 */
@Mixin(TileEntitySignRenderer.class)
public class MixinTileEntitySignRenderer {

    @Unique
    private String[] etfuturum$originalSignText;
    @Unique
    private int etfuturum$originalLineBeingEdited = -1;

    /**
     * Before vanilla renders front text, apply dye to signText including
     * the >< cursor on the edited line, then hide lineBeingEdited
     * so vanilla doesn't add its own undyed cursor.
     */
    @Inject(method = "renderTileEntityAt(Lnet/minecraft/tileentity/TileEntity;DDDF)V", at = @At("HEAD"))
    private void etfuturum$applyDyeToFrontText(TileEntity te, double x, double y, double z, float partialTicks,
        CallbackInfo ci) {
        if (!(te instanceof TileEntitySign sign) || !(te instanceof ISign iSign)) return;

        etfuturum$originalSignText = new String[4];
        int editLine = sign.lineBeingEdited;
        for (int i = 0; i < 4; i++) {
            etfuturum$originalSignText[i] = sign.signText[i];

            if (i == editLine) {
                sign.signText[i] = "> " + sign.signText[i] + "§r <";
                etfuturum$originalLineBeingEdited = editLine;
                sign.lineBeingEdited = -1; // removes cursor from vanilla rendering
            }
            sign.signText[i] = iSign.applyDyeBaseColor(sign.signText[i]);
        }
    }

    @Inject(method = "renderTileEntityAt(Lnet/minecraft/tileentity/TileEntity;DDDF)V", at = @At("TAIL"))
    private void etfuturum$restoreFrontText(TileEntity te, double x, double y, double z, float partialTicks,
        CallbackInfo ci) {
        if (!(te instanceof TileEntitySign sign) || !(te instanceof ISign iSign)) return;

        if (etfuturum$originalSignText != null) {
            for (int i = 0; i < 4; i++) {
                sign.signText[i] = etfuturum$originalSignText[i];
            }
            etfuturum$originalSignText = null;
        }
        if (etfuturum$originalLineBeingEdited >= 0) {
            sign.lineBeingEdited = etfuturum$originalLineBeingEdited;
            etfuturum$originalLineBeingEdited = -1;
        }
    }

    /** The matrix is still set up for the front text here, so only step to the other face of the board. */
    @Inject(
        method = "renderTileEntityAt(Lnet/minecraft/tileentity/TileEntitySign;DDDF)V",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glPopMatrix()V", ordinal = 1, remap = false))
    private void etfuturum$renderBackText(TileEntitySign sign, double x, double y, double z, float partialTicks,
        CallbackInfo ci) {
        if (!(sign instanceof ISign iSign)) return;

        GL11.glTranslatef(0.0F, 0.0F, -8.4F);
        GL11.glRotatef(180.0F, 0.0F, 1.0F, 0.0F);
        GL11.glDepthMask(false);
        FontRenderer font = ((TileEntitySignRenderer) (Object) this).func_147498_b();
        String[] backText = iSign.getSignText(false);
        for (int i = 0; i < backText.length; ++i) {
            String line = backText[i];
            if (i == etfuturum$originalLineBeingEdited) {
                line = "> " + line + "§r <";
            }
            line = iSign.applyDyeBaseColor(line);
            font.drawString(line, -font.getStringWidth(line) / 2, i * 10 - backText.length * 5, 0);
        }
        GL11.glDepthMask(true);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
