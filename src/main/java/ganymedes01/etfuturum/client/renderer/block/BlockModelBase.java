package ganymedes01.etfuturum.client.renderer.block;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import ganymedes01.etfuturum.client.OpenGLHelper;

public abstract class BlockModelBase implements ISimpleBlockRenderingHandler {

    protected static final float[] SIDE_SHADE = { 0.5F, 1.0F, 0.8F, 0.8F, 0.6F, 0.6F };

    private final int modelID;
    private boolean inventory3D = true;

    protected BlockModelBase(int modelID) {
        this.modelID = modelID;
    }

    @Override
    public void renderInventoryBlock(Block block, int meta, int modelID, RenderBlocks renderer) {
        final Tessellator tessellator = Tessellator.instance;
        if (block.getRenderBlockPass() == 1) {
            OpenGLHelper.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            OpenGLHelper.enableBlend();
        }
        OpenGLHelper.translate(-0.5F, -0.5F, -0.5F);

        tessellator.startDrawingQuads();
        renderInventoryModel(
            block,
            meta,
            modelID,
            renderer,
            block.getBlockBoundsMinX(),
            block.getBlockBoundsMinY(),
            block.getBlockBoundsMinZ(),
            block.getBlockBoundsMaxX(),
            block.getBlockBoundsMaxY(),
            block.getBlockBoundsMaxZ());
        tessellator.draw();

        OpenGLHelper.translate(0.5F, 0.5F, 0.5F);
        OpenGLHelper.disableBlend();
    }

    protected void renderInventoryModel(Block block, int meta, int modelId, RenderBlocks renderer, double minX,
        double minY, double minZ, double maxX, double maxY, double maxZ) {
        renderStandardInventoryCube(
            block,
            meta,
            modelID,
            renderer,
            block.getBlockBoundsMinX(),
            block.getBlockBoundsMinY(),
            block.getBlockBoundsMinZ(),
            block.getBlockBoundsMaxX(),
            block.getBlockBoundsMaxY(),
            block.getBlockBoundsMaxZ());
    }

    protected void renderStandardInventoryCube(Block block, int meta, int modelId, RenderBlocks renderer, double minX,
        double minY, double minZ, double maxX, double maxY, double maxZ) {
        renderer.setRenderBounds(minX, minY, minZ, maxX, maxY, maxZ);
        for (int side = 0; side < 6; side++) {
            renderInventoryFace(renderer, block, side, renderer.getBlockIconFromSideAndMetadata(block, side, meta));
        }
    }

    protected void renderInventoryFace(RenderBlocks renderer, Block block, int side, IIcon icon) {
        ForgeDirection direction = ForgeDirection.getOrientation(side);
        Tessellator.instance.setNormal(direction.offsetX, direction.offsetY, direction.offsetZ);
        drawFace(renderer, block, side, 0, 0, 0, icon);
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        return renderStandardWorldCube(
            world,
            x,
            y,
            z,
            block,
            modelId,
            renderer,
            block.getBlockBoundsMinX(),
            block.getBlockBoundsMinY(),
            block.getBlockBoundsMinZ(),
            block.getBlockBoundsMaxX(),
            block.getBlockBoundsMaxY(),
            block.getBlockBoundsMaxZ());
    }

    protected boolean renderStandardWorldCube(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer, double minX, double minY, double minZ, double maxF, double maxY, double maxZ) {
        renderer.setRenderBounds(minX, minY, minZ, maxF, maxY, maxZ);
        return renderer.renderStandardBlock(block, x, y, z);
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return inventory3D;
    }

    @Override
    public int getRenderId() {
        return modelID;
    }

    public BlockModelBase set2DInventory() {
        inventory3D = false;
        return this;
    }

    public void drawStraightCrossedSquares(RenderBlocks renderer, Block block, double dx, double dy, double dz) {
        drawStraightCrossedSquares(renderer, block, dx, dy, dz, 0, 0, 0);
    }

    public void drawStraightCrossedSquares(RenderBlocks renderer, Block block, double dx, double dy, double dz,
        double offx, double offy, double offz) {
        double minX = renderer.renderMinX;
        double minY = renderer.renderMinY;
        double minZ = renderer.renderMinZ;
        double maxX = renderer.renderMaxX;
        double maxY = renderer.renderMaxY;
        double maxZ = renderer.renderMaxZ;

        renderer.setRenderBounds(0.5, 0, 0, 0.5, 1, 1);
        renderFaceXNeg(renderer, block, dx + offx, dy + offy, dz + offz);
        renderFaceXPos(renderer, block, dx + offx, dy + offy, dz + offz);

        renderer.setRenderBounds(0, 0, 0.5, 1, 1, 0.5);
        renderFaceZNeg(renderer, block, dx + offx, dy + offy, dz + offz);
        renderFaceZPos(renderer, block, dx + offx, dy + offy, dz + offz);

        renderer.setRenderBounds(minX, minY, minZ, maxX, maxY, maxZ);
    }

    public void renderRawFace(RenderBlocks renderer, Block block, double x, double y, double z, double startX,
        double endX, double startY, double endY, double startZ, double endZ, double startU, double startV, double endU,
        double endV, IIcon iicon, float r, float g, float b) {
        renderRawFace(
            renderer,
            block,
            x,
            y,
            z,
            startX,
            endX,
            startY,
            endY,
            startZ,
            endZ,
            startU,
            startV,
            endU,
            endV,
            iicon,
            0,
            r,
            g,
            b);
    }

    public void renderRawFace(RenderBlocks renderer, Block block, double x, double y, double z, double startX,
        double endX, double startY, double endY, double startZ, double endZ, double startU, double startV, double endU,
        double endV, IIcon iicon) {
        renderRawFace(
            renderer,
            block,
            x,
            y,
            z,
            startX,
            endX,
            startY,
            endY,
            startZ,
            endZ,
            startU,
            startV,
            endU,
            endV,
            iicon,
            0);
    }

    public void renderRawFace(RenderBlocks renderer, Block block, double x, double y, double z, double startX,
        double endX, double startY, double endY, double startZ, double endZ, double startU, double startV, double endU,
        double endV, IIcon iicon, int rotate) {
        renderRawFace(
            renderer,
            block,
            x,
            y,
            z,
            startX,
            endX,
            startY,
            endY,
            startZ,
            endZ,
            startU,
            startV,
            endU,
            endV,
            iicon,
            rotate,
            1,
            1,
            1);
    }

    public void renderRawFace(RenderBlocks renderer, Block block, double x, double y, double z, double startX,
        double endX, double startY, double endY, double startZ, double endZ, double startU, double startV, double endU,
        double endV, IIcon iicon, int rotate, float r, float g, float b) {
        final Tessellator tessellator = Tessellator.instance;
        double startUInterpolated;
        double startVInterpolated;
        double endUInterpolated;
        double endVInterpolated;
        double startUInterpolated2;
        double startVInterpolated2;
        double endUInterpolated2;
        double endVInterpolated2;

        double endX1 = endX;
        double startX2 = startX;
        double endX2 = endX;
        double endZ1 = endZ;
        double startZ2 = startZ;
        double endZ2 = endZ;

        switch (rotate) {
            case 1:
                endUInterpolated2 = startUInterpolated = iicon.getInterpolatedU(startU);
                startVInterpolated2 = startVInterpolated = iicon.getInterpolatedV(startV);
                startUInterpolated2 = endUInterpolated = iicon.getInterpolatedU(endU);
                endVInterpolated2 = endVInterpolated = iicon.getInterpolatedV(endV);
                endZ2 = startZ;
                endZ1 = endZ;
                startZ2 = endZ;
                break;
            case 2:
                startUInterpolated2 = endUInterpolated = iicon.getInterpolatedU(startU);
                endVInterpolated2 = endVInterpolated = iicon.getInterpolatedV(startV);
                endUInterpolated2 = startUInterpolated = iicon.getInterpolatedU(endU);
                startVInterpolated2 = startVInterpolated = iicon.getInterpolatedV(endV);
                endX2 = startX;
                endX1 = endX;
                startX2 = endX;
                break;
            case 3:
                endUInterpolated2 = endUInterpolated = iicon.getInterpolatedU(endU);
                startVInterpolated2 = endVInterpolated = iicon.getInterpolatedV(endV);
                startUInterpolated2 = startUInterpolated = iicon.getInterpolatedU(startU);
                endVInterpolated2 = startVInterpolated = iicon.getInterpolatedV(startV);
                break;
            case 0:
            default:
                endUInterpolated2 = endUInterpolated = iicon.getInterpolatedU(startU);
                startVInterpolated2 = endVInterpolated = iicon.getInterpolatedV(startV);
                startUInterpolated2 = startUInterpolated = iicon.getInterpolatedU(endU);
                endVInterpolated2 = startVInterpolated = iicon.getInterpolatedV(endV);
                break;
        }

        tessellator.setBrightness(
            block.getMixedBrightnessForBlock(
                renderer.blockAccess,
                MathHelper.floor_double(x),
                MathHelper.floor_double(y),
                MathHelper.floor_double(z)));
        tessellator.setColorOpaque_F(r, g, b);
        tessellator.addVertexWithUV(x + startX, y + startY, z + startZ, startUInterpolated, startVInterpolated);
        tessellator.addVertexWithUV(x + startX2, y + endY, z + startZ2, startUInterpolated2, startVInterpolated2);
        tessellator.addVertexWithUV(x + endX1, y + endY, z + endZ1, endUInterpolated, endVInterpolated);
        tessellator.addVertexWithUV(x + endX2, y + startY, z + endZ2, endUInterpolated2, endVInterpolated2);
    }

    public void renderRawDoubleSidedFace(RenderBlocks renderer, Block block, double x, double y, double z,
        double startX, double endX, double startY, double endY, double startZ, double endZ, double startU,
        double startV, double endU, double endV, IIcon iicon, int rotate, float r, float g, float b) {
        if (rotate == 1) {
            renderRawFace(
                renderer,
                block,
                x,
                y,
                z,
                startX,
                endX,
                endY,
                startY,
                startZ,
                endZ,
                startU,
                startV,
                endU,
                endV,
                iicon,
                1,
                r,
                g,
                b);
            renderRawFace(
                renderer,
                block,
                x,
                y,
                z,
                endX,
                startX,
                endY,
                startY,
                startZ,
                endZ,
                endU,
                endV,
                startU,
                startV,
                iicon,
                1);
        } else if (rotate == 2) {
            renderRawFace(
                renderer,
                block,
                x,
                y,
                z,
                startX,
                endX,
                endY,
                startY,
                startZ,
                endZ,
                startU,
                startV,
                endU,
                endV,
                iicon,
                2,
                r,
                g,
                b);
            renderRawFace(
                renderer,
                block,
                x,
                y,
                z,
                startX,
                endX,
                endY,
                startY,
                endZ,
                startZ,
                endU,
                endV,
                startU,
                startV,
                iicon,
                2,
                r,
                g,
                b);
        } else {
            renderRawFace(
                renderer,
                block,
                x,
                y,
                z,
                startX,
                endX,
                startY,
                endY,
                startZ,
                endZ,
                startU,
                startV,
                endU,
                endV,
                iicon,
                rotate,
                r,
                g,
                b);
            renderRawFace(
                renderer,
                block,
                x,
                y,
                z,
                endX,
                startX,
                startY,
                endY,
                endZ,
                startZ,
                startU,
                startV,
                endU,
                endV,
                iicon,
                rotate,
                r,
                g,
                b);
        }
    }

    public void renderRawDoubleSidedFace(RenderBlocks renderer, Block block, double x, double y, double z,
        double startX, double endX, double startY, double endY, double startZ, double endZ, double startU,
        double startV, double endU, double endV, IIcon iicon, int rotate) {
        renderRawDoubleSidedFace(
            renderer,
            block,
            x,
            y,
            z,
            startX,
            endX,
            startY,
            endY,
            startZ,
            endZ,
            startU,
            startV,
            endU,
            endV,
            iicon,
            rotate,
            1,
            1,
            1);
    }

    public void renderRawDoubleSidedFace(RenderBlocks renderer, Block block, double x, double y, double z,
        double startX, double endX, double startY, double endY, double startZ, double endZ, double startU,
        double startV, double endU, double endV, IIcon iicon, float r, float g, float b) {
        renderRawDoubleSidedFace(
            renderer,
            block,
            x,
            y,
            z,
            startX,
            endX,
            startY,
            endY,
            startZ,
            endZ,
            startU,
            startV,
            endU,
            endV,
            iicon,
            0,
            r,
            g,
            b);
    }

    public void renderRawDoubleSidedFace(RenderBlocks renderer, Block block, double x, double y, double z,
        double startX, double endX, double startY, double endY, double startZ, double endZ, double startU,
        double startV, double endU, double endV, IIcon iicon) {
        renderRawDoubleSidedFace(
            renderer,
            block,
            x,
            y,
            z,
            startX,
            endX,
            startY,
            endY,
            startZ,
            endZ,
            startU,
            startV,
            endU,
            endV,
            iicon,
            0);
    }

    public void renderFaceYNeg(RenderBlocks renderer, Block block, double dx, double dy, double dz) {
        renderFaceYNeg(renderer, block, dx, dy, dz, 0, 0, 0);
    }

    public void renderFaceYNeg(RenderBlocks renderer, Block block, double dx, double dy, double dz, double offx,
        double offy, double offz) {
        renderFace(renderer, block, 0, dx, dy, dz, offx, offy, offz, null);
    }

    public void renderFaceYPos(RenderBlocks renderer, Block block, double dx, double dy, double dz) {
        renderFaceYPos(renderer, block, dx, dy, dz, 0, 0, 0);
    }

    public void renderFaceYPos(RenderBlocks renderer, Block block, double dx, double dy, double dz, double offx,
        double offy, double offz) {
        renderFace(renderer, block, 1, dx, dy, dz, offx, offy, offz, null);
    }

    public void renderFaceZNeg(RenderBlocks renderer, Block block, double dx, double dy, double dz) {
        renderFaceZNeg(renderer, block, dx, dy, dz, 0, 0, 0);
    }

    public void renderFaceZNeg(RenderBlocks renderer, Block block, double dx, double dy, double dz, double offx,
        double offy, double offz) {
        renderFace(renderer, block, 2, dx, dy, dz, offx, offy, offz, null);
    }

    public void renderFaceZPos(RenderBlocks renderer, Block block, double dx, double dy, double dz) {
        renderFaceZPos(renderer, block, dx, dy, dz, 0, 0, 0);
    }

    public void renderFaceZPos(RenderBlocks renderer, Block block, double dx, double dy, double dz, double offx,
        double offy, double offz) {
        renderFace(renderer, block, 3, dx, dy, dz, offx, offy, offz, null);
    }

    public void renderFaceXNeg(RenderBlocks renderer, Block block, double dx, double dy, double dz) {
        renderFaceXNeg(renderer, block, dx, dy, dz, 0, 0, 0);
    }

    public void renderFaceXNeg(RenderBlocks renderer, Block block, double dx, double dy, double dz, double offx,
        double offy, double offz) {
        renderFace(renderer, block, 4, dx, dy, dz, offx, offy, offz, null);
    }

    public void renderFaceXPos(RenderBlocks renderer, Block block, double dx, double dy, double dz) {
        renderFaceXPos(renderer, block, dx, dy, dz, 0, 0, 0);
    }

    public void renderFaceXPos(RenderBlocks renderer, Block block, double dx, double dy, double dz, double offx,
        double offy, double offz) {
        renderFace(renderer, block, 5, dx, dy, dz, offx, offy, offz, null);
    }

    /**
     * Draws one side of a block, shaded and lit like a block without smooth lighting. Only the top is tinted.
     *
     * @param icon null for the block's own texture
     */
    public void renderFace(RenderBlocks renderer, Block block, int side, double dx, double dy, double dz, double offx,
        double offy, double offz, IIcon icon) {
        int x = MathHelper.floor_double(dx);
        int y = MathHelper.floor_double(dy);
        int z = MathHelper.floor_double(dz);
        if (icon == null) icon = renderer.getBlockIcon(block, renderer.blockAccess, x, y, z, side);
        int color = side == 1 ? block.colorMultiplier(renderer.blockAccess, x, y, z) : 0xFFFFFF;
        renderFace(renderer, block, side, dx, dy, dz, offx, offy, offz, icon, color, SIDE_SHADE[side], 0);
    }

    /**
     * @param minLight the side is at least as bright as in this light level
     */
    protected void renderFace(RenderBlocks renderer, Block block, int side, double dx, double dy, double dz,
        double offx, double offy, double offz, IIcon icon, int color, float shade, int minLight) {
        renderer.enableAO = false;

        ForgeDirection direction = ForgeDirection.getOrientation(side);
        int x = MathHelper.floor_double(dx);
        int y = MathHelper.floor_double(dy);
        int z = MathHelper.floor_double(dz);
        int nextX = x + direction.offsetX;
        int nextY = y + direction.offsetY;
        int nextZ = z + direction.offsetZ;
        if (!renderer.renderAllFaces && !block.shouldSideBeRendered(renderer.blockAccess, nextX, nextY, nextZ, side)) {
            return;
        }

        int light = isInsideBlock(renderer, side, offx, offy, offz)
            ? block.getMixedBrightnessForBlock(renderer.blockAccess, x, y, z)
            : block.getMixedBrightnessForBlock(renderer.blockAccess, nextX, nextY, nextZ);
        if (EntityRenderer.anaglyphEnable) color = TextureUtil.updateAnaglyph(new int[] { color })[0];

        final Tessellator tessellator = Tessellator.instance;
        tessellator.setBrightness(brightenTo(minLight, light));
        tessellator.setColorOpaque_F(
            shade * ((color >> 16 & 255) / 255.0F),
            shade * ((color >> 8 & 255) / 255.0F),
            shade * ((color & 255) / 255.0F));
        drawFace(renderer, block, side, dx + offx, dy + offy, dz + offz, icon);
    }

    /** Sides that don't touch the next block use the light of their own block. */
    private static boolean isInsideBlock(RenderBlocks renderer, int side, double offx, double offy, double offz) {
        switch (side) {
            case 0:
                return renderer.renderMinY + Math.abs(offy) > 0;
            case 1:
                return renderer.renderMaxY - Math.abs(offy) < 1;
            case 2:
                return renderer.renderMinZ + Math.abs(offz) > 0;
            case 3:
                return renderer.renderMaxZ - Math.abs(offz) < 1;
            case 4:
                return renderer.renderMinX + Math.abs(offx) > 0;
            default:
                return renderer.renderMaxX - Math.abs(offx) < 1;
        }
    }

    protected static int brightenTo(int minLight, int brightness) {
        // Max value is 240 because 15 (max light value) * 16 = 240
        int sky = MathHelper.clamp_int(((brightness >>> 16) & 0xFF), minLight * 16, 240);
        int block = MathHelper.clamp_int(brightness & 0xFF, minLight * 16, 240);
        return ((sky & 0xFF) << 16) | (block & 0xFF);
    }

    private static void drawFace(RenderBlocks renderer, Block block, int side, double x, double y, double z,
        IIcon icon) {
        switch (side) {
            case 0:
                renderer.renderFaceYNeg(block, x, y, z, icon);
                break;
            case 1:
                renderer.renderFaceYPos(block, x, y, z, icon);
                break;
            case 2:
                renderer.renderFaceZNeg(block, x, y, z, icon);
                break;
            case 3:
                renderer.renderFaceZPos(block, x, y, z, icon);
                break;
            case 4:
                renderer.renderFaceXNeg(block, x, y, z, icon);
                break;
            default:
                renderer.renderFaceXPos(block, x, y, z, icon);
        }
    }
}
