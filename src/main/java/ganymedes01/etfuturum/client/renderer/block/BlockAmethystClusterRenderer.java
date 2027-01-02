package ganymedes01.etfuturum.client.renderer.block;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizons.angelica.api.ThreadSafeISBRH;

@ThreadSafeISBRH(perThread = false)
public class BlockAmethystClusterRenderer extends BlockModelBase {

    /** Half the width of the cross, a bit less than the block so that it doesn't touch its neighbours. */
    private static final double REACH = 0.45D;

    public BlockAmethystClusterRenderer(int modelID) {
        super(modelID);
        set2DInventory();
    }

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {}

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        int meta = world.getBlockMetadata(x, y, z);
        IIcon icon = renderer.hasOverrideBlockTexture() ? renderer.overrideBlockTexture
            : renderer.getBlockIconFromSideAndMetadata(block, 0, meta);
        ForgeDirection tip = ForgeDirection.getOrientation(meta % 6);
        Tessellator tessellator = Tessellator.instance;
        tessellator.setBrightness(block.getMixedBrightnessForBlock(world, x, y, z));
        tessellator.setColorOpaque_I(0xFFFFFF);
        // two panes, each drawn from both sides
        addPane(tessellator, icon, x, y, z, tip, -REACH, -REACH);
        addPane(tessellator, icon, x, y, z, tip, REACH, REACH);
        addPane(tessellator, icon, x, y, z, tip, -REACH, REACH);
        addPane(tessellator, icon, x, y, z, tip, REACH, -REACH);
        return true;
    }

    /** Draws one side of a pane that goes from (a, b) through the middle to the opposite corner. */
    private static void addPane(Tessellator tessellator, IIcon icon, int x, int y, int z, ForgeDirection tip, double a,
        double b) {
        addCorner(tessellator, x, y, z, tip, 0.5D, a, b, icon.getMinU(), icon.getMinV());
        addCorner(tessellator, x, y, z, tip, -0.5D, a, b, icon.getMinU(), icon.getMaxV());
        addCorner(tessellator, x, y, z, tip, -0.5D, -a, -b, icon.getMaxU(), icon.getMaxV());
        addCorner(tessellator, x, y, z, tip, 0.5D, -a, -b, icon.getMaxU(), icon.getMinV());
    }

    /**
     * @param along how far the corner is from the middle of the block towards the tip
     * @param a     distance from the middle on the first of the two other axes
     * @param b     distance from the middle on the second one
     */
    private static void addCorner(Tessellator tessellator, int x, int y, int z, ForgeDirection tip, double along,
        double a, double b, double u, double v) {
        double dx = tip.offsetX * along;
        double dy = tip.offsetY * along;
        double dz = tip.offsetZ * along;
        if (tip.offsetY != 0) {
            dx = a;
            dz = b;
        } else if (tip.offsetX != 0) {
            dz = a;
            dy = b;
        } else {
            dy = a;
            dx = b;
        }
        tessellator.addVertexWithUV(x + 0.5D + dx, y + 0.5D + dy, z + 0.5D + dz, u, v);
    }
}
