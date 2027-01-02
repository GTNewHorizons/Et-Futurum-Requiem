package ganymedes01.etfuturum.client.renderer.block;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.world.IBlockAccess;

import com.gtnewhorizons.angelica.api.ThreadSafeISBRH;

@ThreadSafeISBRH(perThread = false)
public class BlockDoubleCubeRenderer extends BlockModelBase {

    private final float innerSizeMax;
    private final float innerSizeMin;
    private final boolean bottomTextureOutside;

    /** @param bottomTextureOutside whether all sides of the outer cube show the texture of the bottom */
    public BlockDoubleCubeRenderer(int secondSize, int modelID, boolean bottomTextureOutside) {
        super(modelID);
        this.bottomTextureOutside = bottomTextureOutside;
        innerSizeMax = secondSize * 0.0625F;
        innerSizeMin = (16 - secondSize) * 0.0625F;
    }

    @Override
    protected void renderStandardInventoryCube(Block block, int meta, int modelID, RenderBlocks renderer, double minX,
        double minY, double minZ, double maxX, double maxY, double maxZ) {
        super.renderStandardInventoryCube(
            block,
            meta,
            modelID,
            renderer,
            innerSizeMin,
            innerSizeMin,
            innerSizeMin,
            innerSizeMax,
            innerSizeMax,
            innerSizeMax);
        if (bottomTextureOutside) renderer.setOverrideBlockTexture(renderer.getBlockIconFromSide(block, 0));
        super.renderStandardInventoryCube(block, meta, modelID, renderer, minX, minY, minZ, maxX, maxY, maxZ);
        if (bottomTextureOutside) renderer.clearOverrideBlockTexture();
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        if (bottomTextureOutside) renderer.setOverrideBlockTexture(renderer.getBlockIconFromSide(block, 0));
        renderer.renderStandardBlock(block, x, y, z);
        if (bottomTextureOutside) renderer.clearOverrideBlockTexture();
        renderer.setRenderBounds(innerSizeMin, innerSizeMin, innerSizeMin, innerSizeMax, innerSizeMax, innerSizeMax);
        renderer.renderAllFaces = true;
        boolean flag = renderer.renderStandardBlock(block, x, y, z);
        renderer.renderAllFaces = false;
        return flag;
    }
}
