package ganymedes01.etfuturum.entities;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.IGrowable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIFollowParent;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.api.BeePlantRegistry;
import ganymedes01.etfuturum.blocks.BaseCaveVines;
import ganymedes01.etfuturum.client.particle.CustomParticles;
import ganymedes01.etfuturum.entities.ai.bee.BeeAttack;
import ganymedes01.etfuturum.entities.ai.bee.BeeFollowFlower;
import ganymedes01.etfuturum.entities.ai.bee.BeeGoHome;
import ganymedes01.etfuturum.entities.ai.bee.BeeGoToFlower;
import ganymedes01.etfuturum.entities.ai.bee.BeePollinate;
import ganymedes01.etfuturum.entities.ai.bee.BeeWander;
import ganymedes01.etfuturum.entities.ai.path.AirTargets;
import ganymedes01.etfuturum.entities.ai.path.FlyingMob;
import ganymedes01.etfuturum.entities.ai.path.FlyingMoveHelper;
import ganymedes01.etfuturum.entities.ai.path.FlyingNavigator;
import ganymedes01.etfuturum.entities.ai.path.MobPath;
import ganymedes01.etfuturum.entities.ai.path.PlacePrices;
import ganymedes01.etfuturum.entities.attributes.EtFuturumEntityAttributes;
import ganymedes01.etfuturum.lib.Reference;
import ganymedes01.etfuturum.spectator.SpectatorMode;
import ganymedes01.etfuturum.tileentities.TileEntityBeeHive;

public class EntityBee extends EntityAnimal implements FlyingMob {

    /** Number of the synced byte that holds the states below. */
    private static final int STATES = 16;
    private static final int NECTAR = 1;
    private static final int STUNG = 2;
    private static final int FLYING = 4;
    private static final int ANGRY = 8;
    private static final int DRIPPING = 16;
    private static final int ABOUT_TO_STING = 32;

    /** Hives and flowers farther away than this are forgotten. */
    public static final int MAX_DISTANCE = 48;
    private static final int CROPS_PER_TRIP = 10;
    private static final double ANGER_RANGE = 16;

    private final FlyingNavigator flight;
    private final FlyingMoveHelper wings;
    private final AirTargets airTargets;
    private final BeePollinate pollinate;

    private BlockPos hive;
    private boolean hiveNearFire;
    private BlockPos flower;
    private int nextFlowerCheck;
    private int ticksWithoutNectar;
    private int cannotEnterHiveTicks;
    private int cropsGrown;
    private int anger;
    private UUID angryAt;
    private int ticksInWater;
    /** Counts down once it has stung. 1000 on average. */
    private int lifeAfterSting = (int) (1200 * (1 - Math.pow(rand.nextDouble(), 5)));
    /** Client only. How far it has turned over to sting, from 0 to 1. */
    private float roll;
    private float prevRoll;

    public EntityBee(World world) {
        super(world);
        setSize(0.55F, 0.5F);
        flight = new FlyingNavigator(this, world, MAX_DISTANCE);
        flight.prices.water = PlacePrices.BLOCKED;
        flight.prices.nearWater = 16;
        navigator = flight;
        wings = new FlyingMoveHelper(this, true);
        moveHelper = wings;
        airTargets = new AirTargets(this, flight.prices);
        pollinate = new BeePollinate(this);

        tasks.addTask(1, new BeeAttack(this));
        tasks.addTask(3, new EntityAIMate(this, 1));
        tasks.addTask(4, new BeeFollowFlower(this));
        tasks.addTask(5, pollinate);
        EntityAIFollowParent followParent = new EntityAIFollowParent(this, 1.25D);
        followParent.setMutexBits(3); // vanilla lets it run together with other tasks that move the mob
        tasks.addTask(6, followParent);
        tasks.addTask(6, new BeeGoHome(this));
        tasks.addTask(7, new BeeGoToFlower(this));
        tasks.addTask(9, new BeeWander(this, airTargets));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.3D);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(2);
        getAttributeMap().registerAttribute(EtFuturumEntityAttributes.flyingSpeed)
            .setBaseValue(0.6D);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(STATES, (byte) 0);
    }

    private boolean hasState(int state) {
        return (dataWatcher.getWatchableObjectByte(STATES) & state) != 0;
    }

    private void setState(int state, boolean on) {
        byte states = dataWatcher.getWatchableObjectByte(STATES);
        dataWatcher.updateObject(STATES, (byte) (on ? states | state : states & ~state));
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void updateAITick() {
        super.updateAITick();
        if (isInWater()) {
            motionY += 0.01D;
            if (++ticksInWater > 20) {
                attackEntityFrom(DamageSource.drown, 1);
            }
        } else {
            ticksInWater = 0;
        }
        if (hasStung() && --lifeAfterSting <= 0) {
            attackEntityFrom(DamageSource.generic, getHealth());
        }
        if (cannotEnterHiveTicks > 0) {
            cannotEnterHiveTicks--;
        }
        if (!hasNectar()) {
            ticksWithoutNectar++;
        }
        if (isAngry()) {
            updateAnger();
        } else {
            growCrops();
            enterHive();
        }
        if (ticksExisted % 20 == 0) {
            checkHive();
        }
        if (ticksExisted >= nextFlowerCheck) {
            nextFlowerCheck = ticksExisted + 20 + rand.nextInt(21);
            if (flower != null && worldObj.blockExists(flower.x, flower.y, flower.z)
                && !isFlower(worldObj, flower.x, flower.y, flower.z)) {
                flower = null;
            }
        }
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (worldObj.isRemote) {
            prevRoll = roll;
            roll = MathHelper.clamp_float(roll + (hasState(ABOUT_TO_STING) ? 0.2F : -0.25F), 0, 1);
            if (hasState(DRIPPING) && rand.nextFloat() < 0.05F) {
                CustomParticles.spawnBeeNectarParticle(
                    worldObj,
                    posX + (rand.nextFloat() - 0.5F) * width,
                    posY + height / 2,
                    posZ + (rand.nextFloat() - 0.5F) * width);
            }
        }
    }

    // Flying

    @Override
    public boolean isFlying() {
        return hasState(FLYING);
    }

    @Override
    public void setFlying(boolean flying) {
        setState(FLYING, flying);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        super.moveEntityWithHeading(strafe, forward);
        if (isFlying()) {
            wings.afterMove();
        }
    }

    /** No fall damage and no trampled crops. */
    @Override
    protected void updateFallState(double distance, boolean onGround) {}

    /** A path to a block or right next to it. */
    public MobPath findPathTo(BlockPos pos, float effort) {
        return flight.findPath(pos.x + 0.5D, pos.y, pos.z + 0.5D, 1, effort);
    }

    /** Sets off to a place roughly towards a block. */
    public void flyTowards(BlockPos pos) {
        double up = pos.y - posY;
        int shift = up > 2 ? 4 : up < -2 ? -4 : 0;
        int most = Math.max(1, (int) distanceTo(pos) / 2);
        Vec3 place = airTargets.towards(pos.x + 0.5D, pos.z + 0.5D, Math.min(6, most), Math.min(8, most), shift);
        if (place != null) {
            flight.setPath(flight.findPath(place.xCoord, place.yCoord, place.zCoord, 0, 0.5F), 1);
        }
    }

    /** From here to the middle of a block. */
    public double distanceTo(BlockPos pos) {
        return getDistance(pos.x + 0.5D, pos.y + 0.5D, pos.z + 0.5D);
    }

    // Hive

    public BlockPos getHive() {
        return hive;
    }

    public void setHive(BlockPos hive) {
        this.hive = hive;
        hiveNearFire = false;
    }

    public boolean wantsHome() {
        if (cannotEnterHiveTicks > 0 || hiveNearFire
            || isAngry()
            || hasStung()
            || getLeashed()
            || pollinate.isRunning()) {
            return false;
        }
        return hasNectar() || ticksWithoutNectar > 3600 || TileEntityBeeHive.isNightOrRain(worldObj);
    }

    /** Null if it has none or the hive's chunk is not loaded. */
    private TileEntityBeeHive getHiveTile() {
        return hive != null && worldObj.blockExists(hive.x, hive.y, hive.z)
            && worldObj.getTileEntity(hive.x, hive.y, hive.z) instanceof TileEntityBeeHive tile ? tile : null;
    }

    private void enterHive() {
        if (hive == null || distanceTo(hive) > 2 || !wantsHome()) {
            return;
        }
        TileEntityBeeHive tile = getHiveTile();
        if (tile == null) {
            return;
        }
        if (tile.isFullOfBees()) {
            setHive(null);
        } else {
            tile.tryEnterHive(this, hasNectar(), 0);
        }
    }

    private void checkHive() {
        TileEntityBeeHive tile = getHiveTile();
        if (tile != null) {
            hiveNearFire = tile.isNearFire();
        }
        if (hive != null
            && (distanceTo(hive) > MAX_DISTANCE || tile == null && worldObj.blockExists(hive.x, hive.y, hive.z))) {
            setHive(null);
        }
    }

    /**
     * Called when it comes out of a hive.
     *
     * @param knownFlower a flower the hive remembers, or null
     */
    public void leaveHive(BlockPos hive, BlockPos knownFlower, boolean leftNectar) {
        setHive(hive);
        if (flower == null) {
            flower = knownFlower;
        }
        ticksWithoutNectar = 0;
        if (leftNectar) {
            setNectar(false);
        }
    }

    public void setCannotEnterHiveTicks(int ticks) {
        cannotEnterHiveTicks = ticks;
    }

    // Flowers and crops

    /** The lower half of a tall flower doesn't count, so bees go to the upper one. */
    public static boolean isFlower(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        int meta = world.getBlockMetadata(x, y, z);
        if (block instanceof BlockDoublePlant) {
            return BlockDoublePlant.func_149887_c(meta) && world.getBlock(x, y - 1, z) == block
                && BeePlantRegistry.isFlower(block, world.getBlockMetadata(x, y - 1, z));
        }
        return BeePlantRegistry.isFlower(block, meta);
    }

    public BlockPos getFlower() {
        return flower;
    }

    public void setFlower(BlockPos flower) {
        this.flower = flower;
    }

    public boolean hasNectar() {
        return hasState(NECTAR);
    }

    public void setNectar(boolean nectar) {
        setState(NECTAR, nectar);
        ticksWithoutNectar = 0;
        setCropsGrown(0);
    }

    public int getTicksWithoutNectar() {
        return ticksWithoutNectar;
    }

    private void setCropsGrown(int crops) {
        cropsGrown = crops;
        setState(DRIPPING, hasNectar() && crops < CROPS_PER_TRIP);
    }

    private void growCrops() {
        if (hive == null || !hasNectar() || rand.nextInt(40) != 0) {
            return;
        }
        int x = MathHelper.floor_double(posX);
        int z = MathHelper.floor_double(posZ);
        for (int down = 1; down <= 2 && cropsGrown < CROPS_PER_TRIP; down++) {
            int y = MathHelper.floor_double(posY) - down;
            Block block = worldObj.getBlock(x, y, z);
            if (!BeePlantRegistry.isCrop(block) || !((IGrowable) block).func_149851_a(worldObj, x, y, z, false)) {
                continue;
            }
            if (block instanceof BaseCaveVines vines) {
                vines.func_149853_b(worldObj, rand, x, y, z); // gives them berries
            } else {
                worldObj.setBlockMetadataWithNotify(x, y, z, worldObj.getBlockMetadata(x, y, z) + 1, 2);
            }
            worldObj.playAuxSFX(2005, x, y, z, 0); // bone meal particles
            setCropsGrown(cropsGrown + 1);
        }
    }

    // Anger

    public boolean isAngry() {
        return hasState(ANGRY);
    }

    private void setAnger(int ticks) {
        anger = ticks;
        setState(ANGRY, ticks > 0);
    }

    private boolean canAttack(EntityLivingBase target) {
        if (hasStung() || worldObj.difficultySetting == EnumDifficulty.PEACEFUL) {
            return false;
        }
        return target.getHealth() > 0 && !(target instanceof EntityPlayer player
            && (player.capabilities.isCreativeMode || SpectatorMode.isSpectator(player)));
    }

    /** Gets angry at someone, if it can. */
    public void attack(EntityLivingBase target) {
        if (canAttack(target)) {
            setAnger(400 + rand.nextInt(381));
            angryAt = target.getUniqueID();
            setAttackTarget(target);
        }
    }

    private void calmDown() {
        setAnger(0);
        angryAt = null;
        setAttackTarget(null);
        setState(ABOUT_TO_STING, false);
    }

    private void updateAnger() {
        setAnger(anger - 1);
        EntityLivingBase target = getAttackTarget();
        // After loading it only knows who it was. Works for players, others are gone for good.
        EntityLivingBase enemy = target == null && angryAt != null ? worldObj.func_152378_a(angryAt) : target;
        if (!isAngry() || worldObj.difficultySetting == EnumDifficulty.PEACEFUL || enemy != null && !canAttack(enemy)) {
            calmDown();
            return;
        }
        if (target == null && enemy != null && getDistanceToEntity(enemy) <= ANGER_RANGE) {
            setAttackTarget(enemy);
        } else if (target != null && (target.isDead || target.worldObj != worldObj)) {
            setAttackTarget(null);
        }
        setState(ABOUT_TO_STING, getAttackTarget() != null && getDistanceToEntity(getAttackTarget()) < 2);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean hurt = super.attackEntityFrom(source, amount);
        if (!hurt || worldObj.isRemote) {
            return hurt;
        }
        pollinate.stop();
        if (isEntityAlive() && source.getEntity() instanceof EntityLivingBase attacker
            && getDistanceToEntity(attacker) <= ANGER_RANGE) {
            attack(attacker);
            if (canEntityBeSeen(attacker)) {
                for (EntityBee bee : worldObj
                    .getEntitiesWithinAABB(EntityBee.class, boundingBox.expand(ANGER_RANGE, 10, ANGER_RANGE))) {
                    if (bee.getAttackTarget() == null) {
                        bee.attack(attacker);
                    }
                }
            }
        }
        return true;
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        if (!target.attackEntityFrom(new EntityDamageSource("sting", this), damage)) {
            return false;
        }
        int poison = switch (worldObj.difficultySetting) {
            case NORMAL -> 10;
            case HARD -> 18;
            default -> 0;
        };
        if (poison > 0 && target instanceof EntityLivingBase living) {
            living.addPotionEffect(new PotionEffect(Potion.poison.id, poison * 20));
        }
        playSound(Reference.MCAssetVer + ":entity.bee.sting", 1, 1);
        setState(STUNG, true);
        calmDown();
        return true;
    }

    public boolean hasStung() {
        return hasState(STUNG);
    }

    // Breeding

    @Override
    public EntityBee createChild(EntityAgeable other) {
        return new EntityBee(worldObj);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return BeePlantRegistry.isFlower(
            Block.getBlockFromItem(stack.getItem()),
            stack.getItem()
                .getMetadata(stack.getItemDamage()));
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getCurrentEquippedItem();
        if (held == null || !ModBlocks.WITHER_ROSE.isEnabled() || held.getItem() != ModBlocks.WITHER_ROSE.getItem()) {
            return super.interact(player);
        }
        if (!worldObj.isRemote) {
            addPotionEffect(new PotionEffect(Potion.wither.id, 40));
            if (!player.capabilities.isCreativeMode && --held.stackSize <= 0) {
                player.setCurrentItemOrArmor(0, null);
            }
        }
        return true;
    }

    // Looks and sounds

    @Override
    public float getEyeHeight() {
        return height * 0.6F;
    }

    public float getRoll(float partialTicks) {
        return prevRoll + (roll - prevRoll) * partialTicks;
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.ARTHROPOD;
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {} // no step sounds

    @Override
    protected String getHurtSound() {
        return Reference.MCAssetVer + ":entity.bee.hurt";
    }

    @Override
    protected String getDeathSound() {
        return Reference.MCAssetVer + ":entity.bee.death";
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    // Saving

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        writePos(tag, "HivePos", hive);
        writePos(tag, "FlowerPos", flower);
        tag.setBoolean("HasNoGravity", isFlying());
        tag.setBoolean("HasNectar", hasNectar());
        tag.setBoolean("HasStung", hasStung());
        tag.setInteger("TicksSincePollination", ticksWithoutNectar);
        tag.setInteger("CannotEnterHiveTicks", cannotEnterHiveTicks);
        tag.setInteger("CropsGrownSincePollination", cropsGrown);
        tag.setInteger("Anger", anger);
        tag.setString("HurtBy", angryAt == null ? "" : angryAt.toString());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setHive(readPos(tag, "HivePos"));
        flower = readPos(tag, "FlowerPos");
        setFlying(tag.getBoolean("HasNoGravity"));
        setState(STUNG, tag.getBoolean("HasStung"));
        setNectar(tag.getBoolean("HasNectar"));
        setCropsGrown(tag.getInteger("CropsGrownSincePollination"));
        ticksWithoutNectar = tag.getInteger("TicksSincePollination");
        cannotEnterHiveTicks = tag.getInteger("CannotEnterHiveTicks");
        setAnger(tag.getInteger("Anger"));
        String uuid = tag.getString("HurtBy");
        angryAt = uuid.isEmpty() ? null : UUID.fromString(uuid);
    }

    public static void writePos(NBTTagCompound tag, String name, BlockPos pos) {
        if (pos != null) {
            NBTTagCompound posTag = new NBTTagCompound();
            posTag.setInteger("X", pos.x);
            posTag.setInteger("Y", pos.y);
            posTag.setInteger("Z", pos.z);
            tag.setTag(name, posTag);
        }
    }

    public static BlockPos readPos(NBTTagCompound tag, String name) {
        NBTTagCompound pos = tag.getCompoundTag(name);
        return pos.hasNoTags() ? null : new BlockPos(pos.getInteger("X"), pos.getInteger("Y"), pos.getInteger("Z"));
    }
}
