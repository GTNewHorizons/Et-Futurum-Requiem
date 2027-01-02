package ganymedes01.etfuturum.client.renderer.entity;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

import ganymedes01.etfuturum.client.model.ModelBee;
import ganymedes01.etfuturum.entities.EntityBee;

public class BeeRenderer extends RenderLiving {

    /** The numbers are 1 for nectar, 2 for angry and 4 for babies, added up. */
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[8];

    static {
        for (int i = 0; i < 8; i++) {
            TEXTURES[i] = new ResourceLocation(
                "textures/entity/bee/bee" + ((i & 2) != 0 ? "_angry" : "")
                    + ((i & 1) != 0 ? "_nectar" : "")
                    + ((i & 4) != 0 ? "_baby" : "")
                    + ".png");
        }
    }

    private final ModelBase adult;
    private final ModelBase baby = new ModelBee(true);

    public BeeRenderer() {
        super(new ModelBee(false), 0.4F);
        adult = mainModel;
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        mainModel = entity.isChild() ? baby : adult;
        super.doRender(entity, x, y, z, yaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        EntityBee bee = (EntityBee) entity;
        return TEXTURES[(bee.hasNectar() ? 1 : 0) + (bee.isAngry() ? 2 : 0) + (bee.isChild() ? 4 : 0)];
    }
}
