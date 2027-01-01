package ganymedes01.etfuturum.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;

public class ModelElytraWings extends ModelBase {

    // Each wing hangs from its shoulder and reaches across the back to the other one
    private final ModelRenderer left = new ModelRenderer(this, 22, 0);
    private final ModelRenderer right = new ModelRenderer(this, 22, 0);

    public ModelElytraWings() {
        left.addBox(-10, 0, 0, 10, 20, 2, 1);
        left.rotationPointX = 5;
        right.mirror = true;
        right.addBox(0, 0, 0, 10, 20, 2, 1);
        right.rotationPointX = -5;
    }

    /**
     * @param angles in degrees: tips away from the back, spread to the side, twist
     */
    public void setAngles(float[] angles, boolean sneaking) {
        left.rotateAngleX = right.rotateAngleX = (float) Math.toRadians(angles[0]);
        right.rotateAngleZ = (float) Math.toRadians(angles[1]);
        right.rotateAngleY = (float) Math.toRadians(-angles[2]);
        left.rotateAngleZ = -right.rotateAngleZ;
        left.rotateAngleY = -right.rotateAngleY;
        left.rotationPointY = right.rotationPointY = sneaking ? 3 : 0;
    }

    public void render(float scale) {
        left.render(scale);
        right.render(scale);
    }
}
