package ganymedes01.etfuturum.client.renderer.block;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import ganymedes01.etfuturum.blocks.BlockGlowLichen;

public class BlockGlowLichenRenderer extends BlockModelBase {

    private static final double SURFACE_OFFSET = 0.00625D;

    public BlockGlowLichenRenderer(int renderId) {
        super(renderId);
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.setBrightness(block.getMixedBrightnessForBlock(world, x, y, z));
        tessellator.setColorOpaque_I(block.colorMultiplier(world, x, y, z));

        IIcon icon = block.getIcon(0, 0);
        int sides = world.getBlockMetadata(x, y, z);
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            if (!BlockGlowLichen.hasSide(sides, side)) continue;
            renderer.setRenderBounds(
                getMin(side.offsetX),
                getMin(side.offsetY),
                getMin(side.offsetZ),
                getMax(side.offsetX),
                getMax(side.offsetY),
                getMax(side.offsetZ));
            if (side.offsetY != 0) {
                renderer.renderFaceYPos(block, x, y, z, icon);
                renderer.renderFaceYNeg(block, x, y, z, icon);
            } else if (side.offsetZ != 0) {
                renderer.renderFaceZPos(block, x, y, z, icon);
                renderer.renderFaceZNeg(block, x, y, z, icon);
            } else {
                renderer.renderFaceXPos(block, x, y, z, icon);
                renderer.renderFaceXNeg(block, x, y, z, icon);
            }
        }
        return true;
    }

    private static double getMin(int offset) {
        return offset == 0 ? 0 : getSurface(offset);
    }

    private static double getMax(int offset) {
        return offset == 0 ? 1 : getSurface(offset);
    }

    private static double getSurface(int offset) {
        return offset < 0 ? SURFACE_OFFSET : 1 - SURFACE_OFFSET;
    }
}
