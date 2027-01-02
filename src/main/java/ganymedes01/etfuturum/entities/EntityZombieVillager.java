package ganymedes01.etfuturum.entities;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import ganymedes01.etfuturum.lib.Reference;

public class EntityZombieVillager extends EntityZombie {

    private static final String SOUND = Reference.MCAssetVer + ":entity.zombie_villager.";
    private static final int WATCHER_TYPE = 15;
    /** Vanilla's five professions, and 5 for none. Mods add higher ones. */
    private static final int TYPES = 6;

    public EntityZombieVillager(World world) {
        super(world);
    }

    /** One that rises when a zombie kills this villager. Vanilla does the rest, see MixinEntityZombie. */
    public EntityZombieVillager(EntityVillager villager) {
        this(villager.worldObj);
        setType(villager.getProfession());
        copyNameAndPersistence(villager, this);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(WATCHER_TYPE, rand.nextInt(TYPES));
    }

    /** The number of its profession. */
    public int getType() {
        return dataWatcher.getWatchableObjectInt(WATCHER_TYPE);
    }

    public void setType(int type) {
        dataWatcher.updateObject(WATCHER_TYPE, type);
    }

    @Override
    public boolean isVillager() {
        return true;
    }

    /** Called just before the cured villager joins the world. */
    public void onCured(EntityVillager villager) {
        villager.setProfession(getType());
        copyNameAndPersistence(this, villager);
        // Without a killer this only drops what it had picked up
        dropEquipment(false, 0);
    }

    private static void copyNameAndPersistence(EntityLiving from, EntityLiving to) {
        to.setCustomNameTag(from.getCustomNameTag());
        to.setAlwaysRenderNameTag(from.getAlwaysRenderNameTag());
        to.persistenceRequired = from.persistenceRequired;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("VillagerType", getType());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        // Vanilla's zombie villagers have none, they keep the random one
        if (tag.hasKey("VillagerType", 99)) setType(tag.getInteger("VillagerType"));
    }

    @Override
    protected String getLivingSound() {
        return SOUND + "ambient";
    }

    @Override
    protected String getHurtSound() {
        return SOUND + "hurt";
    }

    @Override
    protected String getDeathSound() {
        return SOUND + "death";
    }

    /** Step sound */
    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {
        playSound(SOUND + "step", 0.15F, 1F);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return ModEntityList.getEggFromEntity(this);
    }
}
