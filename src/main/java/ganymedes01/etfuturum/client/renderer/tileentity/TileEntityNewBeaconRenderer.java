package ganymedes01.etfuturum.client.renderer.tileentity;

import java.util.List;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.tileentities.TileEntityNewBeacon;
import ganymedes01.etfuturum.tileentities.TileEntityNewBeacon.BeamPiece;

@SideOnly(Side.CLIENT)
public class TileEntityNewBeaconRenderer extends TileEntitySpecialRenderer {

    private static final ResourceLocation BEAM = new ResourceLocation("textures/entity/beacon_beam.png");
    private static final int BEAM_TOP = 2048;
    private static final double INNER_RADIUS = 0.2;
    private static final double GLOW_RADIUS = 0.25;
    /** From here on the beam gets wider, so that it stays visible. */
    private static final double WIDENING_DISTANCE = 96;

    private static final int FULL_BRIGHTNESS = 0xF000F0;
    private static final double DEGREES_PER_TICK = 2.25;
    private static final double TEXTURES_PER_TICK = 0.2;

    /** Angelica hooks this method by its name. */
    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks) {
        TileEntityNewBeacon beacon = (TileEntityNewBeacon) tile;
        if (beacon.func_146002_i() <= 0) return;

        bindTexture(BEAM);
        double distance = MathHelper.sqrt_double((x + 0.5) * (x + 0.5) + (z + 0.5) * (z + 0.5));
        double width = Math.max(1, distance / WIDENING_DISTANCE);
        long worldTime = beacon.getWorldObj()
            .getTotalWorldTime();
        List<BeamPiece> beam = beacon.getBeam();
        for (int i = 0; i < beam.size(); i++) {
            BeamPiece piece = beam.get(i);
            int top = i + 1 < beam.size() ? beam.get(i + 1).bottom : BEAM_TOP - beacon.yCoord;
            renderBeamSegment(
                x,
                y,
                z,
                partialTicks,
                1,
                worldTime,
                piece.bottom,
                top - piece.bottom,
                piece.color,
                INNER_RADIUS * width,
                GLOW_RADIUS * width);
        }
    }

    /** Draws one piece of a beam with the bound texture, downwards if the height is negative. */
    public static void renderBeamSegment(double x, double y, double z, double partialTicks, double textureScale,
        double worldTime, int yOffset, int height, float[] color, double innerRadius, double glowRadius) {
        double time = worldTime + partialTicks;
        double scroll = time * TEXTURES_PER_TICK % 1;
        if (height > 0) scroll = -scroll;

        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y, z + 0.5);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);

        // The radius of the inner tube goes to its corners
        GL11.glPushMatrix();
        GL11.glRotated(time * DEGREES_PER_TICK % 360, 0, 1, 0);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDepthMask(true);
        double innerRepeats = textureScale * 0.5 / innerRadius;
        drawTube(innerRadius / Math.sqrt(2), yOffset, height, innerRepeats, scroll, color, 1);
        GL11.glPopMatrix();

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);
        drawTube(glowRadius, yOffset, height, textureScale, scroll, color, 1 / 8F);

        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    /** The four sides of a square tube around the y axis. */
    private static void drawTube(double halfWidth, int bottom, int height, double repeatsPerBlock, double scroll,
        float[] color, float alpha) {
        int top = bottom + height;
        double bottomV = bottom * repeatsPerBlock + scroll;
        double topV = top * repeatsPerBlock + scroll;
        double[] cornersX = { -halfWidth, halfWidth, halfWidth, -halfWidth };
        double[] cornersZ = { -halfWidth, -halfWidth, halfWidth, halfWidth };

        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setBrightness(FULL_BRIGHTNESS);
        tessellator.setColorRGBA_F(color[0], color[1], color[2], alpha);
        for (int i = 0; i < 4; i++) {
            int next = (i + 1) % 4;
            tessellator.addVertexWithUV(cornersX[i], bottom, cornersZ[i], 0, bottomV);
            tessellator.addVertexWithUV(cornersX[next], bottom, cornersZ[next], 1, bottomV);
            tessellator.addVertexWithUV(cornersX[next], top, cornersZ[next], 1, topV);
            tessellator.addVertexWithUV(cornersX[i], top, cornersZ[i], 0, topV);
        }
        tessellator.draw();
    }
}
