package ganymedes01.etfuturum.entities.ai.bee;

import net.minecraft.entity.ai.EntityAITempt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import ganymedes01.etfuturum.entities.EntityBee;

/** Follows the nearest player who holds a flower. Vanilla's task only knows a single item. */
public class BeeFollowFlower extends EntityAITempt {

    private static final double RANGE = 10;

    private final EntityBee bee;

    public BeeFollowFlower(EntityBee bee) {
        super(bee, 1.25D, null, false);
        this.bee = bee;
    }

    @Override
    public boolean shouldExecute() {
        temptingPlayer = null;
        double nearest = RANGE;
        for (EntityPlayer player : bee.worldObj.playerEntities) {
            ItemStack held = player.getCurrentEquippedItem();
            double distance = bee.getDistanceToEntity(player);
            if (distance <= nearest && held != null && bee.isBreedingItem(held)) {
                nearest = distance;
                temptingPlayer = player;
            }
        }
        return temptingPlayer != null;
    }
}
