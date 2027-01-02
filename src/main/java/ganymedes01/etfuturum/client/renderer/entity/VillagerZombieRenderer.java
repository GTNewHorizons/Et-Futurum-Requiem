package ganymedes01.etfuturum.client.renderer.entity;

import net.minecraft.client.renderer.entity.RenderZombie;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.util.ResourceLocation;

import ganymedes01.etfuturum.client.model.ModelVillagerZombie;
import ganymedes01.etfuturum.entities.EntityZombieVillager;

public class VillagerZombieRenderer extends RenderZombie {

    /** In the order of the saved type numbers. */
    private static final ResourceLocation[] TEXTURES = { texture("farmer"), texture("librarian"), texture("priest"),
        texture("smith"), texture("butcher") };
    private static final ResourceLocation NO_PROFESSION = texture("villager");

    public VillagerZombieRenderer() {
        zombieVillagerModel = new ModelVillagerZombie();
        // Otherwise vanilla thinks the model is outdated and replaces it with its own
        field_82431_q = zombieVillagerModel.func_82897_a();
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("textures/entity/zombie_villager/zombie_" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityZombie entity) {
        int type = ((EntityZombieVillager) entity).getType();
        return type >= 0 && type < TEXTURES.length ? TEXTURES[type] : NO_PROFESSION;
    }
}
