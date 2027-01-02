package ganymedes01.etfuturum.client.renderer.entity;

import net.minecraft.client.model.ModelEnderCrystal;
import net.minecraft.client.renderer.tileentity.RenderEnderCrystal;

public class PlacedEndCrystalRenderer extends RenderEnderCrystal {

    public PlacedEndCrystalRenderer() {
        // Without the base plate
        field_76995_b = new ModelEnderCrystal(0F, false);
    }
}
