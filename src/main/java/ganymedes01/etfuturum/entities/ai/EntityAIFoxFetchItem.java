package ganymedes01.etfuturum.entities.ai;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.item.EntityItem;

import ganymedes01.etfuturum.entities.EntityFox;

/** Walks to an item on the ground. The fox picks up what it comes close to by itself. */
public class EntityAIFoxFetchItem extends EntityAIBase {

    private final EntityFox fox;
    private Entity item;

    public EntityAIFoxFetchItem(EntityFox fox) {
        this.fox = fox;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        if (fox.getHeldItem() != null || fox.getAttackTarget() != null || fox.getAITarget() != null) return false;
        if (fox.isSitting() || !fox.rollPerTick(0.1F) || !fox.canGrief()) return false;
        item = fox.worldObj.findNearestEntityWithinAABB(EntityItem.class, fox.boundingBox.expand(8D, 8D, 8D), fox);
        return item != null;
    }

    @Override
    public boolean continueExecuting() {
        return !item.isDead && fox.getHeldItem() == null
            && !fox.getNavigator()
                .noPath();
    }

    @Override
    public void startExecuting() {
        fox.getNavigator()
            .tryMoveToEntityLiving(item, 1.2D);
    }

    @Override
    public void resetTask() {
        item = null;
        fox.getNavigator()
            .clearPathEntity();
    }
}
