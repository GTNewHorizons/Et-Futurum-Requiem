package ganymedes01.etfuturum.client.renderer.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.world.IBlockAccess;

import com.gtnewhorizons.angelica.api.ThreadSafeISBRH;

@ThreadSafeISBRH(perThread = false)
public class BlockBarrelRenderer extends BlockModelBase {

    /**
     * How the sides are turned for each way the lid can face, so that the planks always run towards it.
     * The values are those of the uvRotate fields: 1 and 2 are a quarter turn, 3 is half a turn.
     */
    private static final int[][] TURNS = {
        // east, west, south, north, top, bottom
        { 3, 3, 3, 3, 0, 0 }, // down
        { 0, 0, 0, 0, 0, 0 }, // up
        { 3, 0, 1, 2, 0, 0 }, // north
        { 0, 3, 2, 1, 3, 3 }, // south
        { 1, 2, 0, 3, 2, 1 }, // west
        { 2, 1, 3, 0, 1, 2 }, // east
    };

    public BlockBarrelRenderer(int modelID) {
        super(modelID);
    }

    @Override
    protected void renderStandardInventoryCube(Block block, int meta, int modelID, RenderBlocks renderer, double minX,
        double minY, double minZ, double maxX, double maxY, double maxZ) {
        super.renderStandardInventoryCube(block, 1, modelID, renderer, minX, minY, minZ, maxX, maxY, maxZ);
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        int facing = BlockPistonBase.getPistonOrientation(world.getBlockMetadata(x, y, z));
        turnSides(renderer, TURNS[facing % TURNS.length]);
        boolean drawn = renderer.renderStandardBlock(block, x, y, z);
        turnSides(renderer, TURNS[1]);
        return drawn;
    }

    private static void turnSides(RenderBlocks renderer, int[] turns) {
        renderer.uvRotateEast = turns[0];
        renderer.uvRotateWest = turns[1];
        renderer.uvRotateSouth = turns[2];
        renderer.uvRotateNorth = turns[3];
        renderer.uvRotateTop = turns[4];
        renderer.uvRotateBottom = turns[5];
    }
}
