package ganymedes01.etfuturum.client.gui.inventory;

import net.minecraft.client.gui.inventory.GuiBrewingStand;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;

import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.inventory.ContainerNewBrewingStand;
import ganymedes01.etfuturum.lib.Reference;
import ganymedes01.etfuturum.tileentities.TileEntityNewBrewingStand;

public class GuiNewBrewingStand extends GuiBrewingStand {

    private static final ResourceLocation TEXTURE = Utils
        .getResource(Reference.MOD_ID + ":textures/gui/container/brewing_stand.png");
    /** Where vanilla's texture keeps the bubbles */
    private static final int BUBBLES_U = 185;

    private final TileEntityNewBrewingStand tile;
    private boolean drawingVanilla;

    public GuiNewBrewingStand(InventoryPlayer playerInvt, TileEntityNewBrewingStand tile) {
        super(playerInvt, tile);
        this.inventorySlots = new ContainerNewBrewingStand(playerInvt, tile);
        this.tile = tile;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        drawingVanilla = true;
        super.drawGuiContainerBackgroundLayer(partialTicks, mouseX, mouseY);
        drawingVanilla = false;

        int fuel = tile.getFuel();
        if (fuel > 0) {
            int size = (int) (18F * (fuel / (float) tile.getCurrentFuel()));
            drawTexturedModalRect((width - xSize) / 2 + 60, (height - ySize) / 2 + 44, 176, 29, size, 4);
        }
    }

    @Override
    public void drawTexturedModalRect(int x, int y, int u, int v, int width, int height) {
        if (drawingVanilla) {
            // Vanilla has just bound its own texture, where the bubbles are 2 pixels further right
            mc.getTextureManager()
                .bindTexture(TEXTURE);
            if (u == BUBBLES_U) x -= 2;
        }
        super.drawTexturedModalRect(x, y, u, v, width, height);
    }
}
