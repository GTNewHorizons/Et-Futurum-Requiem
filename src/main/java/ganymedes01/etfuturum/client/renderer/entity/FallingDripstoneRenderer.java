package ganymedes01.etfuturum.client.renderer.entity;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.blocks.BlockPointedDripstone.DripstoneState;
import ganymedes01.etfuturum.entities.EntityFallingDripstone;

public class FallingDripstoneRenderer extends Render {

    private final RenderBlocks renderBlocks = new RenderBlocks();

    public FallingDripstoneRenderer() {
        this.shadowSize = 0.5F;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTick) {
        Block block = ModBlocks.POINTED_DRIPSTONE.get();

        // The stalactite itself can still be there for a moment
        if (entity.worldObj.getBlock(
            MathHelper.floor_double(entity.posX),
            MathHelper.floor_double(entity.posY),
            MathHelper.floor_double(entity.posZ)) == block) return;

        int count = ((EntityFallingDripstone) entity).getCount();

        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glDisable(GL11.GL_LIGHTING);
        this.bindEntityTexture(entity);

        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        for (int piece = 0; piece < count; piece++) {
            int meta = getState(piece, count).ordinal();
            renderBlocks.drawCrossedSquares(block.getIcon(0, meta), -0.5D, -0.5D - piece, -0.5D, 1.0F);
        }
        tess.draw();

        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glPopMatrix();
    }

    /// @param piece counted from the top
    private static DripstoneState getState(int piece, int count) {
        if (piece == count - 1) return DripstoneState.Tip;
        if (piece == count - 2) return DripstoneState.Frustum;
        return piece == 0 ? DripstoneState.Base : DripstoneState.Middle;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TextureMap.locationBlocksTexture;
    }
}
