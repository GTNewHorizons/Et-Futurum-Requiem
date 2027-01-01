package ganymedes01.etfuturum.compat;

import com.gtnewhorizons.postea.api.TileEntityReplacementManager;
import com.gtnewhorizons.postea.utility.BlockInfo;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.core.utils.Utils;

public final class PosteaTransformers {

    private PosteaTransformers() {}

    public static void registerTransformers() {
        if (ModBlocks.GLOW_LICHEN.isEnabled()) {
            registerGlowLichen();
        }
    }

    private static void registerGlowLichen() {
        TileEntityReplacementManager.tileEntityTransformer(
            Utils.getUnlocalisedName("glow_lichen"),
            (tag, world, chunk) -> new BlockInfo(ModBlocks.GLOW_LICHEN.get(), tag.getInteger("State")));
    }
}
