package ganymedes01.etfuturum.compat;

import net.minecraft.tileentity.TileEntity;

import ganymedes01.etfuturum.tileentities.TileEntitySmoker;
import gregtech.common.pollution.FurnacePollution;
import gregtech.common.pollution.PollutionConfig;
import gregtech.common.pollution.PollutionHelper;

public final class CompatGregTech {

    private CompatGregTech() {}

    /** Call every tick while the blast furnace or smoker burns. */
    public static void addFurnacePollution(TileEntity te) {
        if (PollutionConfig.furnacesPollute) {
            FurnacePollution type = te instanceof TileEntitySmoker ? FurnacePollution.SMOKER
                : FurnacePollution.BLAST_FURNACE;
            PollutionHelper.furnaceAddPollutionOnUpdate(te.getWorldObj(), te.xCoord, te.zCoord, type.getPollution());
        }
    }
}
