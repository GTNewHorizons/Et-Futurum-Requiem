package ganymedes01.etfuturum.client.gui.inventory;

import net.minecraft.client.gui.inventory.GuiFurnace;
import net.minecraft.entity.player.InventoryPlayer;

import ganymedes01.etfuturum.inventory.ContainerFastFurnace;
import ganymedes01.etfuturum.tileentities.TileEntitySmoker;

public class GuiSmoker extends GuiFurnace {

    public GuiSmoker(InventoryPlayer inventory, TileEntitySmoker furnace) {
        super(inventory, furnace);
        inventorySlots = new ContainerFastFurnace(inventory, furnace);
    }
}
