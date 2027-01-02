package ganymedes01.etfuturum.mixins.early.signs;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntitySign;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ganymedes01.etfuturum.ducks.ISign;

/**
 * Enable sign waxing, back text, and dye color update logic
 * Also applies to modded signs since TileEntityWoodSign extends TileEntitySign
 *
 * @author mosesyu1028
 */
@Mixin(TileEntitySign.class)
public abstract class MixinTileEntitySign implements ISign {

    @Unique
    private boolean waxed;
    @Unique
    private int dyeId = -1;
    @Unique
    private String[] signBackText = new String[] { "", "", "", "" };

    @Override
    public boolean isWaxed() {
        return waxed;
    }

    @Override
    public void setWaxed(boolean waxed) {
        this.waxed = waxed;
    }

    @Override
    public int getDyeId() {
        return dyeId;
    }

    @Override
    public void setDyeId(int dyeId) {
        this.dyeId = dyeId;
    }

    @Override
    public String[] getSignText(boolean front) {
        TileEntitySign self = (TileEntitySign) (Object) this;
        if (front) {
            return self.signText;
        }
        if (signBackText == null) {
            signBackText = new String[] { "", "", "", "" };
        }
        return signBackText;
    }

    @Inject(method = "writeToNBT", at = @At("TAIL"))
    private void onWriteToNBT(NBTTagCompound nbt, CallbackInfo ci) {
        nbt.setBoolean("Waxed", waxed);
        nbt.setInteger("DyeId", dyeId);
        if (signBackText != null) {
            for (int i = 0; i < 4; i++) {
                nbt.setString("BackText" + (i + 1), signBackText[i] != null ? signBackText[i] : "");
            }
        }
    }

    @Inject(method = "readFromNBT", at = @At("TAIL"))
    private void onReadFromNBT(NBTTagCompound nbt, CallbackInfo ci) {
        waxed = nbt.getBoolean("Waxed");
        dyeId = nbt.hasKey("DyeId") ? nbt.getInteger("DyeId") : -1;
        if (signBackText == null) {
            signBackText = new String[] { "", "", "", "" };
        }
        String[] frontText = getSignText(true);
        for (int i = 0; i < 4; i++) {
            // Vanilla cuts the front after 15 characters, formatting codes included
            String front = nbt.getString("Text" + (i + 1));
            frontText[i] = front.length() > MAX_LINE_LENGTH ? front.substring(0, MAX_LINE_LENGTH) : front;
            String key = "BackText" + (i + 1);
            signBackText[i] = nbt.hasKey(key) ? nbt.getString(key) : "";
        }
    }
}
