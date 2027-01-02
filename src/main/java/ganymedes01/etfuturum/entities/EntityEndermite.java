package ganymedes01.etfuturum.entities;

import net.minecraft.block.Block;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

public class EntityEndermite extends EntityMob {

    private static final int MAX_LIFETIME = 2400;
    private static final double ENDERMAN_RANGE = 64D;

    private int lifetime;

    public EntityEndermite(World world) {
        super(world);
        setSize(0.4F, 0.3F);
        experienceValue = 3;

        // Lower numbers are more urgent
        tasks.addTask(1, new EntityAISwimming(this));
        tasks.addTask(2, new EntityAIAttackOnCollide(this, 1D, false));
        tasks.addTask(3, new EntityAIWander(this, 1D));
        tasks.addTask(4, new EntityAIWatchClosest(this, EntityPlayer.class, 8F));
        tasks.addTask(4, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true));
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(8D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.25D);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2D);
    }

    @Override
    public float getEyeHeight() {
        return 0.13F;
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.ARTHROPOD;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();

        // The whole body turns with the head, or the head with the body while it walks
        if (getNavigator().noPath()) {
            rotationYaw = rotationYawHead;
        } else {
            rotationYawHead = rotationYaw;
        }
        renderYawOffset = rotationYaw;

        if (worldObj.isRemote) {
            spawnParticles();
            return;
        }
        if (!hasCustomNameTag() && !isNoDespawnRequired() && ++lifetime >= MAX_LIFETIME) {
            setDead();
        } else if (ticksExisted % 20 == 0) {
            attractEndermen();
        }
    }

    private void spawnParticles() {
        for (int i = 0; i < 2; i++) {
            worldObj.spawnParticle(
                "portal",
                posX + (rand.nextDouble() - 0.5D) * width,
                posY + rand.nextDouble() * height,
                posZ + (rand.nextDouble() - 0.5D) * width,
                (rand.nextDouble() - 0.5D) * 2D,
                -rand.nextDouble(),
                (rand.nextDouble() - 0.5D) * 2D);
        }
    }

    /** Done from here because endermen have no AI tasks. */
    private void attractEndermen() {
        for (EntityEnderman enderman : worldObj.getEntitiesWithinAABB(
            EntityEnderman.class,
            boundingBox.expand(ENDERMAN_RANGE, ENDERMAN_RANGE, ENDERMAN_RANGE))) {
            if (enderman.getEntityToAttack() == null && getDistanceToEntity(enderman) <= ENDERMAN_RANGE
                && enderman.canEntityBeSeen(this)) {
                enderman.setTarget(this);
                enderman.setScreaming(true);
            }
        }
    }

    @Override
    protected boolean isValidLightLevel() {
        return true;
    }

    /** Vanilla lets monsters prefer the dark, and not spawn in light. */
    @Override
    public float getBlockPathWeight(int x, int y, int z) {
        return 0F;
    }

    @Override
    public boolean getCanSpawnHere() {
        return super.getCanSpawnHere() && worldObj.getClosestPlayerToEntity(this, 5D) == null;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("Lifetime", lifetime);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        lifetime = tag.getInteger("Lifetime");
    }

    @Override
    protected String getLivingSound() {
        return "mob.silverfish.say";
    }

    @Override
    protected String getHurtSound() {
        return "mob.silverfish.hit";
    }

    @Override
    protected String getDeathSound() {
        return "mob.silverfish.kill";
    }

    /** Step sound */
    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {
        playSound("mob.silverfish.step", 0.15F, 1F);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return ModEntityList.getEggFromEntity(this);
    }
}
