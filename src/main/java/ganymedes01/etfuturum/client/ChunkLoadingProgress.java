package ganymedes01.etfuturum.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.util.MathHelper;

import com.cardinalstar.cubicchunks.world.ICubicWorld;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.compat.ModsList;

@SideOnly(Side.CLIENT)
public class ChunkLoadingProgress {

    public static float getRawProgress() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) {
            return 0.0F;
        }
        int renderDist = mc.gameSettings.renderDistanceChunks;
        int expected = (renderDist * 2 + 1) * (renderDist * 2 + 1);
        int loaded = mc.theWorld.getChunkProvider()
            .getLoadedChunkCount();
        return Math.min(1.0F, (float) loaded / expected);
    }

    public static boolean isTerrainReady(Minecraft mc) {
        if (mc.thePlayer == null || mc.theWorld == null) return false;
        int x = getPlayerChunkX();
        int y = MathHelper.floor_double(mc.thePlayer.posY) >> 4;
        int z = getPlayerChunkZ();
        if (!isChunkLoaded(x, z)) return false;
        if (ModsList.CUBIC_CHUNKS.isLoaded()) {
            ICubicWorld world = (ICubicWorld) mc.theWorld;
            if (y < world.getMinHeight() >> 4 || y >= world.getMaxHeight() >> 4) return true;
            // The column can arrive before the player's cube
            if (world.getCubeCache()
                .getLoadedCube(x, y, z) == null) return false;
        } else if (y < 0 || y >= mc.theWorld.getHeight() >> 4) return true;
        if (ModsList.ANGELICA.isLoaded()) return AngelicaTerrain.isReady(mc, x, y, z);

        boolean centerReady = false;
        for (WorldRenderer section : mc.renderGlobal.worldRenderers) {
            if (!section.isInFrustum) continue;
            int dx = (section.posX >> 4) - x;
            int dy = (section.posY >> 4) - y;
            int dz = (section.posZ >> 4) - z;
            if (Math.abs(dx) > 1 || Math.abs(dy) > 1 || Math.abs(dz) > 1) continue;
            if (section.needsUpdate) return false;
            if (dx == 0 && dy == 0 && dz == 0) centerReady = true;
        }
        return centerReady;
    }

    public static boolean isChunkLoaded(int chunkX, int chunkZ) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) {
            return false;
        }
        // ChunkProviderClient.chunkExists() always returns true, even for an EmptyChunk
        return !mc.theWorld.getChunkFromChunkCoords(chunkX, chunkZ)
            .isEmpty();
    }

    public static int getPlayerChunkX() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer != null) {
            return MathHelper.floor_double(mc.thePlayer.posX) >> 4;
        }
        if (mc.theWorld != null) {
            return mc.theWorld.getSpawnPoint().posX >> 4;
        }
        return 0;
    }

    public static int getPlayerChunkZ() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer != null) {
            return MathHelper.floor_double(mc.thePlayer.posZ) >> 4;
        }
        if (mc.theWorld != null) {
            return mc.theWorld.getSpawnPoint().posZ >> 4;
        }
        return 0;
    }
}
