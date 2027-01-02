package ganymedes01.etfuturum.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Stands on the ground at 0, 0, 0. As usual in models, up and the front are negative. */
@SideOnly(Side.CLIENT)
public class ModelBanner extends ModelBase {

    /** Banners are drawn at two thirds of their size. Scaling the matrix instead would also make them brighter. */
    public static final float PIXEL = 2 / 3F / 16;

    private final ModelRenderer pole;
    private final ModelRenderer bar;
    private final ModelRenderer flag;

    public ModelBanner() {
        textureWidth = 64;
        textureHeight = 64;
        pole = new ModelRenderer(this, 44, 0);
        pole.addBox(-1, -42, -1, 2, 42, 2);
        bar = new ModelRenderer(this, 0, 42);
        bar.addBox(-10, -44, -1, 20, 2, 2);
        flag = new ModelRenderer(this, 0, 0);
        flag.addBox(-10, 0, -1, 20, 40, 1);
        flag.setRotationPoint(0, -44, -1);
    }

    /** Tilts the flag around its top edge, negative angles away from the pole. */
    public void render(boolean withPole, float tilt) {
        if (withPole) pole.render(PIXEL);
        bar.render(PIXEL);
        flag.rotateAngleX = tilt;
        flag.render(PIXEL);
    }
}
