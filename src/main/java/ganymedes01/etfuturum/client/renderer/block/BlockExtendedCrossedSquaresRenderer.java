package ganymedes01.etfuturum.client.renderer.block;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.world.IBlockAccess;

import com.gtnewhorizons.angelica.api.ThreadSafeISBRH;

import ganymedes01.etfuturum.lib.RenderIDs;

/**
 * Vanilla crossed squares (render type 1), but with an icon that can depend on the neighboring blocks.
 */
@ThreadSafeISBRH(perThread = false)
public class BlockExtendedCrossedSquaresRenderer extends BlockModelBase {

    public BlockExtendedCrossedSquaresRenderer() {
        super(RenderIDs.EXTENDED_CROSSED_SQUARES);
        set2DInventory();
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        // Already set when drawing the breaking animation
        if (renderer.hasOverrideBlockTexture()) {
            return renderer.renderCrossedSquares(block, x, y, z);
        }
        renderer.setOverrideBlockTexture(block.getIcon(world, x, y, z, 2));
        boolean rendered = renderer.renderCrossedSquares(block, x, y, z);
        renderer.clearOverrideBlockTexture();
        return rendered;
    }

}
