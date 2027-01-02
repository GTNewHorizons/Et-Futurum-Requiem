package ganymedes01.etfuturum.client.renderer.block;

import javax.vecmath.Point2f;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizons.angelica.api.ThreadSafeISBRH;

import ganymedes01.etfuturum.blocks.IEmissiveLayerBlock;

@ThreadSafeISBRH(perThread = false)
public class BlockEmissiveLayerRenderer extends BlockModelBase {

    public BlockEmissiveLayerRenderer(int modelID) {
        super(modelID);
    }

    @Override
    protected void renderInventoryModel(Block block, int meta, int modelId, RenderBlocks renderer, double minX,
        double minY, double minZ, double maxX, double maxY, double maxZ) {
        if (!(block instanceof IEmissiveLayerBlock)) {
            throw new IllegalArgumentException(
                "Block using emissive layer renderer must implement IEmissiveLayerBlock!");
        }

        if (((IEmissiveLayerBlock) block).isMetaNormalBlock(meta)) {
            super.renderInventoryModel(block, meta, modelId, renderer, minX, minY, minZ, maxX, maxY, maxZ);
            return;
        }

        boolean emissiveLayerAbove = ((IEmissiveLayerBlock) block).isSecondLayerAbove(meta);

        renderStandardInventoryCubeEmissive(
            block,
            meta,
            modelId,
            renderer,
            !emissiveLayerAbove,
            minX,
            minY,
            minZ,
            maxX,
            maxY,
            maxZ);
        renderStandardInventoryCubeEmissive(
            block,
            meta,
            modelId,
            renderer,
            emissiveLayerAbove,
            minX,
            minY,
            minZ,
            maxX,
            maxY,
            maxZ);
    }

    protected void renderStandardInventoryCubeEmissive(Block block, int meta, int modelId, RenderBlocks renderer,
        boolean emissive, double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        final Tessellator tessellator = Tessellator.instance;
        tessellator.draw();
        tessellator.startDrawingQuads();
        if (emissive) {
            int m = ((IEmissiveLayerBlock) block).getEmissiveLayerColor(meta);
            float f = (float) (m >> 16 & 255) / 255.0F;
            float f1 = (float) (m >> 8 & 255) / 255.0F;
            float f2 = (float) (m & 255) / 255.0F;

            tessellator.setColorOpaque_F(f, f1, f2);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            if (((IEmissiveLayerBlock) block).itemBlockGlows(meta)) {
                int brightness = ((IEmissiveLayerBlock) block).getEmissiveMinBrightness(meta);
                setLighting(brightenTo(brightness, brightness));
            }
        }

        renderer.setRenderBounds(minX, minY, minZ, maxX, maxY, maxZ);
        for (int side = 0; side < 6; side++) {
            renderInventoryFace(
                renderer,
                block,
                side,
                getIconOrEmissiveLayerIcon(block, renderer, side, meta, emissive));
        }
        tessellator.draw();
        tessellator.startDrawingQuads();
        if (emissive) {
            tessellator.setColorOpaque_F(1, 1, 1);
            if (((IEmissiveLayerBlock) block).itemBlockGlows(meta)) {
                resetLighting();
            }
        }
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        if (((IEmissiveLayerBlock) block).isMetaNormalBlock(world.getBlockMetadata(x, y, z))) {
            return super.renderWorldBlock(world, x, y, z, block, modelId, renderer);
        }

        boolean emissiveLayerAbove = ((IEmissiveLayerBlock) block).isSecondLayerAbove(world.getBlockMetadata(x, y, z));

        return renderStandardWorldCubeWithEmissiveness(
            world,
            x,
            y,
            z,
            block,
            modelId,
            renderer,
            !emissiveLayerAbove,
            block.getBlockBoundsMinX(),
            block.getBlockBoundsMinY(),
            block.getBlockBoundsMinZ(),
            block.getBlockBoundsMaxX(),
            block.getBlockBoundsMaxY(),
            block.getBlockBoundsMaxZ()) &&

            renderStandardWorldCubeWithEmissiveness(
                world,
                x,
                y,
                z,
                block,
                modelId,
                renderer,
                emissiveLayerAbove,
                block.getBlockBoundsMinX(),
                block.getBlockBoundsMinY(),
                block.getBlockBoundsMinZ(),
                block.getBlockBoundsMaxX(),
                block.getBlockBoundsMaxY(),
                block.getBlockBoundsMaxZ());
    }

    protected boolean renderStandardWorldCubeWithEmissiveness(IBlockAccess world, int x, int y, int z, Block block,
        int modelId, RenderBlocks renderer, boolean emissive, double minX, double minY, double minZ, double maxF,
        double maxY, double maxZ) {
        if (!(block instanceof IEmissiveLayerBlock)) {
            throw new IllegalArgumentException(
                "Block using emissive layer renderer must implement IEmissiveLayerBlock!");
        }

        if (!emissive) {
            return super.renderStandardWorldCube(
                world,
                x,
                y,
                z,
                block,
                modelId,
                renderer,
                minX,
                minY,
                minZ,
                maxF,
                maxY,
                maxZ);
        }

        renderer.setRenderBounds(minX, minY, minZ, maxF, maxY, maxZ);
        IEmissiveLayerBlock layer = (IEmissiveLayerBlock) block;
        int meta = world.getBlockMetadata(x, y, z);
        boolean shaded = layer.doesEmissiveLayerHaveDirShading(meta);
        for (int side = 0; side < 6; side++) {
            renderFace(
                renderer,
                block,
                side,
                x,
                y,
                z,
                0,
                0,
                0,
                layer.getSecondLayerIcon(side, meta),
                layer.getEmissiveLayerColor(meta),
                shaded ? SIDE_SHADE[side] : 1.0F,
                layer.getEmissiveMinBrightness(world, x, y, z));
        }
        return true;
    }

    private static final Point2f lastBrightness = new Point2f(0, 0);

    public static void setLighting(int lighting) {
        storeLighting();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lighting % 65536.0F, lighting / 65536.0F);
    }

    public static void storeLighting() {
        lastBrightness.set(OpenGlHelper.lastBrightnessX, OpenGlHelper.lastBrightnessY);
    }

    public static void resetLighting() {
        Point2f p = lastBrightness;

        if (p != null) {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, p.x, p.y);
        }
    }

    private IIcon getIconOrEmissiveLayerIcon(Block block, RenderBlocks renderer, int side, int meta, boolean emissive) {
        return emissive ? ((IEmissiveLayerBlock) block).getSecondLayerIcon(side, meta)
            : renderer.getBlockIconFromSideAndMetadata(block, side, meta);
    }
}
