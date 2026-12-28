package ganymedes01.etfuturum.entities;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAITempt;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.ModItems;
import ganymedes01.etfuturum.entities.ai.EntityAIRabbitEatCrops;
import ganymedes01.etfuturum.entities.ai.EntityAIRabbitFlee;
import ganymedes01.etfuturum.lib.Reference;

public class EntityRabbit extends EntityAnimal {

    // These numbers are saved
    private static final int BROWN = 0;
    private static final int WHITE = 1;
    private static final int BLACK = 2;
    private static final int WHITE_SPLOTCHED = 3;
    private static final int GOLD = 4;
    private static final int SALT = 5;

    private static final int WATCHER_TYPE = 18;
    private static final byte STATUS_HOP = 1;
    private static final int HOP_ANIMATION_TICKS = 15;

    private static final double WANDER_SPEED = 0.6D;
    private static final double SWIM_SPEED = 1.5D;
    private static final double FLEE_SPEED = 2.2D;

    /** Counts down after a meal, it is hungry at 0. */
    private int moreCarrotTicks;
    private int ticksOnGround;
    /** Whether it bumped into something since the last hop. */
    private boolean blocked;
    /** In ticksExisted, only known to the client. */
    private int lastHop = -HOP_ANIMATION_TICKS;

    public EntityRabbit(World world) {
        super(world);
        setSize(0.4F, 0.5F);
        getNavigator().setAvoidsWater(true);

        // Lower numbers are more urgent
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new EntityAIPanic(this, FLEE_SPEED));
        tasks.addTask(2, new EntityAIMate(this, 0.8D));
        tasks.addTask(3, new EntityAITempt(this, 1D, Items.carrot, false));
        tasks.addTask(3, new EntityAITempt(this, 1D, Items.golden_carrot, false));
        tasks.addTask(3, new EntityAITempt(this, 1D, Item.getItemFromBlock(Blocks.yellow_flower), false));
        tasks.addTask(4, new EntityAIRabbitFlee(this, FLEE_SPEED));
        tasks.addTask(5, new EntityAIRabbitEatCrops(this, 0.7D));
        tasks.addTask(6, new EntityAIWander(this, WANDER_SPEED));
        tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 10F));
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(3D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.3D);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(WATCHER_TYPE, BROWN);
    }

    public int getRabbitType() {
        return dataWatcher.getWatchableObjectInt(WATCHER_TYPE);
    }

    private void setRabbitType(int type) {
        dataWatcher.updateObject(WATCHER_TYPE, type);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("RabbitType", getRabbitType());
        tag.setInteger("MoreCarrotTicks", moreCarrotTicks);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setRabbitType(tag.getInteger("RabbitType"));
        moreCarrotTicks = tag.getInteger("MoreCarrotTicks");
    }

    // Spawning and breeding

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(boundingBox.minY);
        int z = MathHelper.floor_double(posZ);
        Block ground = worldObj.getBlock(x, y - 1, z);
        return (ground == Blocks.grass || ground == Blocks.sand || ground == Blocks.snow || ground == Blocks.snow_layer)
            && worldObj.getFullBlockLightValue(x, y, z) > 8
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    /** The first of a group picks the colour, the others are its young. */
    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        data = super.onSpawnWithEgg(data);
        if (data instanceof SpawnGroup) {
            setGrowingAge(-24000);
        } else {
            data = new SpawnGroup(pickTypeForBiome());
        }
        setRabbitType(((SpawnGroup) data).type);
        return data;
    }

    private static class SpawnGroup implements IEntityLivingData {

        private final int type;

        private SpawnGroup(int type) {
            this.type = type;
        }
    }

    private int pickTypeForBiome() {
        BiomeGenBase biome = worldObj
            .getBiomeGenForCoords(MathHelper.floor_double(posX), MathHelper.floor_double(posZ));
        int roll = rand.nextInt(100);
        if (BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.SNOWY)) {
            return roll < 80 ? WHITE : WHITE_SPLOTCHED;
        }
        if (BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.SANDY)) return GOLD;
        return roll < 50 ? BROWN : roll < 90 ? SALT : BLACK;
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityRabbit child = new EntityRabbit(worldObj);
        if (rand.nextInt(20) == 0) {
            child.setRabbitType(pickTypeForBiome());
        } else {
            child.setRabbitType((rand.nextBoolean() ? this : (EntityRabbit) mate).getRabbitType());
        }
        return child;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        Item item = stack.getItem();
        return item == Items.carrot || item == Items.golden_carrot
            || item == Item.getItemFromBlock(Blocks.yellow_flower);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return ModEntityList.getEggFromEntity(this);
    }

    /**
     * Makes room before it grows up. Vanilla only does that afterwards, which left one in the corner of a pen partly
     * inside the fence, and then it could walk out.
     */
    @Override
    public void setScaleForAge(boolean child) {
        if (!child && width < 0.4F && !worldObj.isRemote) {
            moveEntity(-0.2D, 0D, -0.2D);
        }
        super.setScaleForAge(child);
    }

    // Eating

    public boolean isHungry() {
        return moreCarrotTicks <= 0;
    }

    public void onCarrotEaten() {
        moreCarrotTicks = 40;
    }

    // Moving

    @Override
    protected void updateAITasks() {
        float lastYaw = rotationYaw;
        super.updateAITasks();
        if (moreCarrotTicks > 0) {
            moreCarrotTicks = Math.max(0, moreCarrotTicks - rand.nextInt(3));
        }
        blocked |= isCollidedHorizontally;

        if (isInWater() || handleLavaMovement()) {
            jumpMovementFactor = 0.02F; // to get onto the bank
            if (moveForward > 0F) {
                setAIMoveSpeed(
                    (float) (SWIM_SPEED
                        * getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue()));
            }
        } else if (onGround) {
            // Vanilla would walk now, and jump if the next waypoint is higher
            boolean high = isJumping || blocked;
            setMoveForward(0F);
            setJumping(false);

            boolean fleeing = getMoveHelper().getSpeed() == FLEE_SPEED;
            boolean rested = ++ticksOnGround > (fleeing ? 3 : 10);
            boolean turned = Math.abs(rotationYaw - lastYaw) < 5F;
            if (rested && turned && !getNavigator().noPath()) {
                hop(high);
            }
        } else {
            rotationYaw = lastYaw;
            ticksOnGround = 0;
        }
    }

    private void hop(boolean high) {
        jump();
        if (!high) {
            boolean wandering = getMoveHelper().getSpeed() == WANDER_SPEED;
            motionY -= (wandering ? 0.135D : 0.038D) + (isChild() ? 0.04D : 0D);
        }
        // A block it hops onto stops it at first, so only then it also moves forward in the air
        jumpMovementFactor = high ? 0.02F : 0F;

        double speed = getAIMoveSpeed();
        double push = speed * (0.5D + 0.7D * speed) + (isChild() ? 0.03D : 0D);
        // It gets about 5 times as far as this push. Not past the waypoint, or it would circle around it.
        Vec3 waypoint = getNavigator().getPath()
            .getPosition(this);
        push = Math.min(push, getDistance(waypoint.xCoord, posY, waypoint.zCoord) / 5D);
        double yaw = Math.toRadians(rotationYaw);
        motionX -= Math.sin(yaw) * push;
        motionZ += Math.cos(yaw) * push;

        blocked = false;
        worldObj.setEntityState(this, STATUS_HOP);
        playSound(rabbitSound("jump"), 1F, 0.64F + rand.nextFloat() * 0.32F);
    }

    /** Vanilla only turns the body of a mob while it moves, but this one turns before it hops. */
    @Override
    protected float func_110146_f(float bodyYaw, float distance) {
        distance = super.func_110146_f(bodyYaw, distance);
        if (rotationYaw != prevRotationYaw) {
            renderYawOffset = rotationYaw;
        }
        return distance;
    }

    /**
     * Vanilla only looks for water from 0.4 above the feet to 0.4 below the top. That is nothing in one this small, so
     * it would not swim up from deep water.
     */
    @Override
    public boolean handleWaterMovement() {
        inWater = super.handleWaterMovement() || worldObj
            .getBlock(
                MathHelper.floor_double(posX),
                MathHelper.floor_double(boundingBox.minY + height / 2F),
                MathHelper.floor_double(posZ))
            .getMaterial() == Material.water;
        return inWater;
    }

    /** Its own hops do not count as falls, or they would trample the farmland the carrots are on. */
    @Override
    protected void updateFallState(double fallen, boolean landed) {
        if (landed && fallDistance < 1.5F) {
            fallDistance = 0F;
        }
        super.updateFallState(fallen, landed);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte state) {
        if (state != STATUS_HOP) {
            super.handleHealthUpdate(state);
            return;
        }
        lastHop = ticksExisted;
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(boundingBox.minY - 0.2D);
        int z = MathHelper.floor_double(posZ);
        Block ground = worldObj.getBlock(x, y, z);
        if (ground.getMaterial() != Material.air) {
            double yaw = Math.toRadians(rotationYaw);
            worldObj.spawnParticle(
                "blockcrack_" + Block.getIdFromBlock(ground) + "_" + worldObj.getBlockMetadata(x, y, z),
                posX + (rand.nextFloat() - 0.5D) * width,
                boundingBox.minY + 0.1D,
                posZ + (rand.nextFloat() - 0.5D) * width,
                Math.sin(yaw),
                1.5D,
                -Math.cos(yaw));
        }
    }

    /** How much of the animation of the last hop is over, from 0 to 1. */
    public float getHopProgress(float partialTicks) {
        return Math.min((ticksExisted - lastHop + partialTicks) / HOP_ANIMATION_TICKS, 1F);
    }

    // Drops and sounds

    @Override
    protected void dropFewItems(boolean killedByPlayer, int looting) {
        dropItem(ModItems.RABBIT_HIDE.get(), rand.nextInt(2) + rand.nextInt(looting + 1));
        Item meat = (isBurning() ? ModItems.RABBIT_COOKED : ModItems.RABBIT_RAW).get();
        dropItem(meat, 1 + rand.nextInt(looting + 1));
        if (killedByPlayer && rand.nextFloat() < 0.1F + 0.03F * looting) {
            dropItem(ModItems.RABBIT_FOOT.get(), 1);
        }
    }

    @Override
    protected String getLivingSound() {
        return rabbitSound("ambient");
    }

    @Override
    protected String getHurtSound() {
        return rabbitSound("hurt");
    }

    @Override
    protected String getDeathSound() {
        return rabbitSound("death");
    }

    private static String rabbitSound(String name) {
        return Reference.MCAssetVer + ":entity.rabbit." + name;
    }
}
