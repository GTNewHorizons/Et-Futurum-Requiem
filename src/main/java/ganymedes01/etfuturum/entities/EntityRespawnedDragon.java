package ganymedes01.etfuturum.entities;

import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.world.World;

public class EntityRespawnedDragon extends EntityDragon {

    private static final int LAST_DEATH_TICK = 200;

    public EntityRespawnedDragon(World world) {
        super(world);
    }

    @Override
    protected void onDeathUpdate() {
        if (worldObj.isRemote || deathTicks + 1 < LAST_DEATH_TICK) {
            super.onDeathUpdate();
            return;
        }

        // Vanilla also builds an exit portal on the last tick. The End already has one, so finish without it.
        deathTicks++;
        dropExperience(1000);
        dropExperience(2000);
        setDead();
    }

    private void dropExperience(int amount) {
        while (amount > 0) {
            int value = EntityXPOrb.getXPSplit(amount);
            amount -= value;
            worldObj.spawnEntityInWorld(new EntityXPOrb(worldObj, posX, posY, posZ, value));
        }
    }
}
