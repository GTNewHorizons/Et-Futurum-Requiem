package ganymedes01.etfuturum.client;

import net.minecraft.client.Minecraft;

import org.embeddedt.embeddium.impl.render.chunk.map.ChunkTrackerHolder;
import org.embeddedt.embeddium.impl.render.viewport.Viewport;
import org.embeddedt.embeddium.impl.util.PositionUtil;

import com.gtnewhorizons.angelica.rendering.celeritas.AngelicaRenderSectionManager;
import com.gtnewhorizons.angelica.rendering.celeritas.CeleritasWorldRenderer;

import ganymedes01.etfuturum.compat.ModsList;
import it.unimi.dsi.fastutil.longs.LongCollection;

final class AngelicaTerrain {

    private AngelicaTerrain() {}

    static boolean isReady(Minecraft mc, int x, int y, int z) {
        CeleritasWorldRenderer renderer = CeleritasWorldRenderer.getInstanceOrNull();
        if (renderer == null || renderer.getWorld() != mc.theWorld
            || renderer.getRenderSectionManager() == null
            || !renderer.isSectionReady(x, y, z)) return false;
        AngelicaRenderSectionManager manager = renderer.getRenderSectionManager();
        Viewport view = renderer.getLastViewport();
        if (view == null || !manager.isSectionVisible(x, y, z)) return false;

        // Cubic Chunks tracks individual sections and never populates the ready column list
        boolean cubic = ModsList.CUBIC_CHUNKS.isLoaded();
        LongCollection tracked = ChunkTrackerHolder.get(mc.theWorld)
            .getReadyChunks();
        for (int sx = x - 1; sx <= x + 1; sx++) {
            for (int sz = z - 1; sz <= z + 1; sz++) {
                if (!cubic && !tracked.contains(PositionUtil.packChunk(sx, sz))) return false;
                for (int sy = y - 1; sy <= y + 1; sy++) {
                    if (manager.isSectionVisible(sx, sy, sz)
                        && view.isBoxVisible((sx << 4) + 8, (sy << 4) + 8, (sz << 4) + 8, 8)
                        && !renderer.isSectionReady(sx, sy, sz)) return false;
                }
            }
        }
        return true;
    }
}
