package ganymedes01.etfuturum.client.renderer.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCauldron;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.init.Blocks;
import net.minecraft.world.IBlockAccess;

import com.gtnewhorizons.angelica.api.ThreadSafeISBRH;

@ThreadSafeISBRH(perThread = false)
public class BlockCauldronBaseRenderer extends BlockModelBase {

    public BlockCauldronBaseRenderer(int modelID) {
        super(modelID);
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        // Vanilla also draws its own water from metadata 1 on, but always below the liquid EFR draws after this
        renderer.renderBlockCauldron(block instanceof BlockCauldron own ? own : Blocks.cauldron, x, y, z);
        return true;
    }

}
