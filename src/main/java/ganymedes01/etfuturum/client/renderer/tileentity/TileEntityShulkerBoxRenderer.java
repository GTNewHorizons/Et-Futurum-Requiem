package ganymedes01.etfuturum.client.renderer.tileentity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

import org.lwjgl.opengl.GL11;

import ganymedes01.etfuturum.client.model.ModelShulker;
import ganymedes01.etfuturum.client.renderer.entity.ShulkerRenderer;
import ganymedes01.etfuturum.tileentities.TileEntityShulkerBox;

public class TileEntityShulkerBoxRenderer extends TileEntitySpecialRenderer {

    /** For each side: the turn round the y axis that brings a lid from the south there. */
    private static final float[] TURN = { 0F, 0F, 180F, 0F, -90F, 90F };
    private static final long DISPLAY_TURN_MILLIS = 16000L;

    private final ModelShulker model;
    private final RenderItem itemRenderer = new RenderItem() {

        @Override
        public boolean shouldBob() {
            return false;
        }

        @Override
        public boolean shouldSpreadItems() {
            return false;
        }

        @Override
        public byte getMiniBlockCount(ItemStack stack, byte original) {
            return (byte) (1 + stack.stackSize / 32);
        }

        @Override
        public byte getMiniItemCount(ItemStack stack, byte original) {
            return getMiniBlockCount(stack, original);
        }
    };
    private EntityItem shownItem;

    public TileEntityShulkerBoxRenderer(ModelShulker model) {
        this.model = model;
    }

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks) {
        TileEntityShulkerBox box = (TileEntityShulkerBox) tile;
        if (box.hasWorldObj() && x * x + y * y + z * z < 128D) {
            renderDisplay(box, x, y, z);
        }

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y + 0.5D, z + 0.5D);
        GL11.glRotatef(TURN[box.facing], 0F, 1F, 0F);
        GL11.glRotatef(box.facing == 0 ? 180F : box.facing == 1 ? 0F : 90F, 1F, 0F, 0F);
        GL11.glScalef(-0.9995F, -0.9995F, 0.9995F); // models are upside down; smaller, or it flickers against blocks
        GL11.glTranslatef(0F, -1F, 0F);

        float lid = box.getLid(partialTicks);
        model.lid.rotationPointY = 24F - 8F * lid;
        model.lid.rotateAngleY = (float) Math.toRadians(270F * lid);

        bindTexture(ShulkerRenderer.SHULKER_ENDERGOLEM_TEXTURES[box.color + 17 * box.type.ordinal()]);
        GL11.glColor4f(1F, 1F, 1F, 1F);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT);
        GL11.glEnable(GL11.GL_ALPHA_TEST); // windows have it off after an ordinary item
        GL11.glDisable(GL11.GL_CULL_FACE); // the inside is visible
        model.base.render(0.0625F);
        model.lid.render(0.0625F);
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    /** What floats in a crystal box: one kind in the middle, more in two layers of four. */
    private void renderDisplay(TileEntityShulkerBox box, double x, double y, double z) {
        if (box.display[0] == null) return;

        if (shownItem == null || shownItem.worldObj != box.getWorldObj()) {
            shownItem = new EntityItem(box.getWorldObj());
        }
        shownItem.hoverStart = (float) (Minecraft.getSystemTime() % DISPLAY_TURN_MILLIS
            * 2D
            * Math.PI
            / DISPLAY_TURN_MILLIS);
        itemRenderer.setRenderManager(RenderManager.instance);

        if (box.display[1] == null) {
            renderShownItem(box.display[0], x + 0.5D, y + 0.4D, z + 0.5D, 0.85F);
            return;
        }
        for (int i = 0; i < box.display.length && box.display[i] != null; i++) {
            renderShownItem(
                box.display[i],
                x + (i % 2 == 0 ? 0.3D : 0.7D),
                y + (i < 4 ? 0.45D : 0.1D),
                z + (i % 4 < 2 ? 0.3D : 0.7D),
                0.7F);
        }
    }

    private void renderShownItem(ItemStack stack, double x, double y, double z, float scale) {
        shownItem.setEntityItemStack(stack);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glScalef(scale, scale, scale);
        itemRenderer.doRender(shownItem, 0D, 0D, 0D, 0F, 0F);
        GL11.glPopMatrix();
    }
}
