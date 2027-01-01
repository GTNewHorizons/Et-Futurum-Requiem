package ganymedes01.etfuturum.client.renderer.item;

import net.minecraft.block.BlockBed;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IconFlipped;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

/** Draws a bed item as the whole bed, two blocks long with the head to the north. */
public class Item3DBedRenderer implements IItemRenderer {

    private static final int HEAD_META = 10;
    private static final int FOOT_META = 2;

    private final BlockBed bed;
    private final RenderBlocks renderer = new RenderBlocks();

    public Item3DBedRenderer(BlockBed bed) {
        this.bed = bed;
        renderer.uvRotateTop = 1;
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return type != ItemRenderType.FIRST_PERSON_MAP;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return helper != ItemRendererHelper.BLOCK_3D || type == ItemRenderType.EQUIPPED;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        GL11.glPushMatrix();
        switch (type) {
            case INVENTORY:
                GL11.glRotatef(20, 0, 1, 0);
                GL11.glEnable(GL11.GL_ALPHA_TEST);
                drawBed(0.8F, -0.02F, 0.24F, 0.05F);
                GL11.glDisable(GL11.GL_ALPHA_TEST);
                break;
            case ENTITY:
                GL11.glScalef(0.5F, 0.5F, 0.5F);
                drawBed(0.7F, -0.35F, 0, -0.7F);
                break;
            case EQUIPPED:
                drawBed(0.7F, 0, 0, -0.5F);
                break;
            default:
                drawBed(0.7F, 0, 0.5F, 0);
                break;
        }
        GL11.glPopMatrix();
    }

    private void drawBed(float blockSize, float x, float y, float z) {
        GL11.glTranslatef(x, y, z);
        GL11.glScalef(blockSize, blockSize, blockSize);
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);

        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setColorOpaque_F(1, 1, 1);
        drawHalf(tessellator, HEAD_META, 0);
        tessellator.setNormal(0, 0, -1);
        renderer.renderFaceZNeg(bed, 0, 0, 0, bed.getIcon(2, HEAD_META));
        drawHalf(tessellator, FOOT_META, 1);
        tessellator.setNormal(0, 0, 1);
        renderer.renderFaceZPos(bed, 0, 0, 1, bed.getIcon(3, FOOT_META));
        tessellator.draw();
    }

    /** Everything but the short end. */
    private void drawHalf(Tessellator tessellator, int meta, int z) {
        renderer.setRenderBounds(0, 3 / 16D, 0, 1, 9 / 16D, 1);
        tessellator.setNormal(0, -1, 0);
        renderer.renderFaceYNeg(bed, 0, 0, z, bed.getIcon(0, meta));
        tessellator.setNormal(0, 1, 0);
        renderer.renderFaceYPos(bed, 0, 0, z, mirror(bed.getIcon(1, meta)));

        renderer.setRenderBounds(0, 0, 0, 1, 1, 1);
        tessellator.setNormal(-1, 0, 0);
        renderer.renderFaceXNeg(bed, 0, 0, z, mirror(bed.getIcon(4, meta)));
        tessellator.setNormal(1, 0, 0);
        renderer.renderFaceXPos(bed, 0, 0, z, bed.getIcon(5, meta));
    }

    private static IIcon mirror(IIcon icon) {
        return new IconFlipped(icon, true, false);
    }
}
