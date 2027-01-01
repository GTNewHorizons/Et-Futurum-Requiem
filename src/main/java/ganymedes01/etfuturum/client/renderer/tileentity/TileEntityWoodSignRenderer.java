package ganymedes01.etfuturum.client.renderer.tileentity;

import net.minecraft.client.renderer.tileentity.TileEntitySignRenderer;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.blocks.BlockWoodSign;

@SideOnly(Side.CLIENT)
public class TileEntityWoodSignRenderer extends TileEntitySignRenderer {

    private ResourceLocation texture;

    @Override
    public void renderTileEntityAt(TileEntity sign, double x, double y, double z, float partialTicks) {
        if (!(sign.getBlockType() instanceof BlockWoodSign block)) return;
        texture = new ResourceLocation(block.signTexture + ".png");
        // Vanilla only recognises its own standing sign
        sign.blockType = block.standing ? Blocks.standing_sign : Blocks.wall_sign;
        try {
            super.renderTileEntityAt(sign, x, y, z, partialTicks);
        } finally {
            sign.blockType = block;
        }
    }

    @Override
    protected void bindTexture(ResourceLocation vanillaTexture) {
        super.bindTexture(texture);
    }
}
