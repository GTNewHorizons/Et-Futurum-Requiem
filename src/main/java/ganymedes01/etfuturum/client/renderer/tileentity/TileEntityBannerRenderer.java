package ganymedes01.etfuturum.client.renderer.tileentity;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.client.BannerTextures;
import ganymedes01.etfuturum.client.OpenGLHelper;
import ganymedes01.etfuturum.client.model.ModelBanner;
import ganymedes01.etfuturum.tileentities.TileEntityBanner;

@SideOnly(Side.CLIENT)
public class TileEntityBannerRenderer extends TileEntitySpecialRenderer {

    private final ModelBanner model = new ModelBanner();
    private final BannerTextures textures = new BannerTextures();

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks) {
        TileEntityBanner banner = (TileEntityBanner) tile;
        int meta = 0;
        float phase = 0;
        if (banner.hasWorldObj()) { // not as an item
            meta = banner.getBlockMetadata();
            long ticks = 7L * banner.xCoord + 9L * banner.yCoord
                + 13L * banner.zCoord
                + banner.getWorldObj()
                    .getTotalWorldTime();
            phase = (Math.floorMod(ticks, 100L) + partialTicks) / 100;
        }
        float tilt = (-0.0125F + 0.01F * MathHelper.cos(phase * 2 * (float) Math.PI)) * (float) Math.PI;

        textures.bind(banner.getBaseColor(), banner.getPatternList());
        OpenGLHelper.pushMatrix();
        OpenGLHelper.translate(x + 0.5, y, z + 0.5);
        if (banner.isStanding) {
            OpenGLHelper.rotate(-meta * 22.5F, 0, 1, 0);
        } else {
            OpenGLHelper.rotate(getWallAngle(meta), 0, 1, 0);
            OpenGLHelper.translate(0, -23.5F * ModelBanner.PIXEL, -10.5F * ModelBanner.PIXEL);
        }
        OpenGLHelper.scale(1, -1, -1);
        model.render(banner.isStanding, tilt);
        OpenGLHelper.popMatrix();
    }

    private static float getWallAngle(int meta) {
        return switch (meta) {
            case 2 -> 180;
            case 4 -> -90;
            case 5 -> 90;
            default -> 0;
        };
    }
}
