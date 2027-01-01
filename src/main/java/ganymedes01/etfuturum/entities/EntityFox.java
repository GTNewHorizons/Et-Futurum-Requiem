package ganymedes01.etfuturum.entities;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIFollowParent;
import net.minecraft.entity.ai.EntityAILeapAtTarget;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.potion.PotionEffect;
import net.minecraft.stats.AchievementList;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.WeightedRandom;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.util.Constants;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.ModItems;
import ganymedes01.etfuturum.blocks.BlockBerryBush;
import ganymedes01.etfuturum.core.handlers.ServerEventHandler;
import ganymedes01.etfuturum.entities.ai.EntityAIFoxDefend;
import ganymedes01.etfuturum.entities.ai.EntityAIFoxFetchItem;
import ganymedes01.etfuturum.entities.ai.EntityAIFoxFlee;
import ganymedes01.etfuturum.entities.ai.EntityAIFoxHunt;
import ganymedes01.etfuturum.entities.ai.EntityAIFoxPickBerries;
import ganymedes01.etfuturum.entities.ai.EntityAIFoxShelter;
import ganymedes01.etfuturum.entities.ai.EntityAIFoxSit;
import ganymedes01.etfuturum.entities.ai.EntityAIFoxSleep;
import ganymedes01.etfuturum.lib.Reference;
import ganymedes01.etfuturum.spectator.SpectatorMode;

public class EntityFox extends EntityAnimal {

    public enum Type {
        RED,
        SNOW
    }

    /** Set and cleared by the AI task that needs it, so a fox is never in two poses at once. */
    public enum Pose {
        STANDING,
        SITTING,
        SLEEPING,
        CROUCHING,
        POUNCING,
        STUCK
    }

    private static final int WATCHER_TYPE = 20;
    private static final int WATCHER_POSE = 21;

    private static final float CROUCH_DEPTH = 3F;
    private static final int CHEWING_START = 560;
    private static final int CHEWING_END = 600;

    private final EntityAIFoxSleep sleepTask = new EntityAIFoxSleep(this);
    private final List<UUID> trustedPlayers = new ArrayList<>();
    /** Has no effect, only kept because it is saved. */
    private boolean followOwner;
    /** Only set while a player uses an item on this fox. A spawn egg does not tell createChild who that is. */
    private EntityPlayer eggUser;
    private int foodTicks;
    private boolean safe;
    private int nextSafetyCheck;
    private float crouch, prevCrouch, headRoll, prevHeadRoll;

    public EntityFox(World world) {
        super(world);
        setSize(0.6F, 0.7F);
        getNavigator().setAvoidsWater(true);

        // Lower numbers are more urgent: such a task ends the ones it shares a mutex bit with, and so their pose
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new EntityAIPanic(this, 2.2D) {

            private int end;

            @Override
            public boolean shouldExecute() {
                return !isAngry() && super.shouldExecute();
            }

            @Override
            public void startExecuting() {
                super.startExecuting();
                end = ticksExisted + 40;
            }

            @Override
            public boolean continueExecuting() {
                // It is so fast that it can miss its goal and circle around it. It remembers being hurt for 100 ticks,
                // so with these 40 a panic lasts 7 seconds at most
                return ticksExisted < end && super.continueExecuting();
            }
        });
        tasks.addTask(2, new EntityAIMate(this, 1D) {

            @Override
            public void startExecuting() {
                setAttackTarget(null);
            }
        });
        tasks.addTask(3, new EntityAIFoxFlee(this));
        tasks.addTask(4, new EntityAIFoxHunt(this));
        tasks.addTask(5, new EntityAILeapAtTarget(this, 0.4F));
        tasks.addTask(6, new EntityAIAttackOnCollide(this, 1.2D, true));
        tasks.addTask(7, new EntityAIFoxShelter(this));
        EntityAIBase followParent = new EntityAIFollowParent(this, 1.25D);
        followParent.setMutexBits(1); // vanilla has none, which would let a sleeping cub walk
        tasks.addTask(8, followParent);
        tasks.addTask(9, sleepTask);
        tasks.addTask(10, new EntityAIFoxPickBerries(this));
        tasks.addTask(11, new EntityAIWander(this, 1D));
        tasks.addTask(12, new EntityAIWatchClosest(this, EntityPlayer.class, 24F));
        tasks.addTask(13, new EntityAIFoxFetchItem(this));
        tasks.addTask(14, new EntityAIFoxSit(this));

        targetTasks.addTask(1, new EntityAIFoxDefend(this));
        // Must see its prey to pick it, but not to keep after it. The chance is 10% per tick, as it is asked every
        // third one
        targetTasks.addTask(
            2,
            new EntityAINearestAttackableTarget(
                this,
                EntityAnimal.class,
                3,
                false,
                false,
                animal -> isPrey(animal) && getEntitySenses().canSee(animal)));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.3D);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32D);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(WATCHER_TYPE, (byte) 0);
        dataWatcher.addObject(WATCHER_POSE, (byte) 0);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        NBTTagList trusted = new NBTTagList();
        for (UUID id : trustedPlayers) {
            trusted.appendTag(new NBTTagString(id.toString()));
        }
        tag.setTag("Trusted", trusted);
        tag.setString("Type", getFoxType() == Type.SNOW ? "snow" : "red");
        tag.setBoolean("Sleeping", isPlayerSleeping());
        tag.setBoolean("Sitting", isSitting());
        tag.setBoolean("Crouching", isInSneakingPose());
        if (followOwner) {
            tag.setBoolean("FollowOwner", true);
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        trustedPlayers.clear();
        NBTTagList trusted = tag.getTagList("Trusted", Constants.NBT.TAG_STRING);
        for (int i = 0; i < trusted.tagCount(); i++) {
            String id = trusted.getStringTagAt(i);
            if (!id.isEmpty()) {
                trustedPlayers.add(UUID.fromString(id));
            }
        }
        setFoxType("snow".equals(tag.getString("Type")) ? Type.SNOW : Type.RED);
        if (tag.getBoolean("Sleeping")) {
            setPose(Pose.SLEEPING);
            sleepTask.skipDelay();
        } else {
            setPose(tag.getBoolean("Crouching") ? Pose.CROUCHING : Pose.STANDING);
        }
        followOwner = tag.getBoolean("FollowOwner");
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        data = super.onSpawnWithEgg(data);
        BiomeGenBase biome = worldObj
            .getBiomeGenForCoords(MathHelper.floor_double(posX), MathHelper.floor_double(posZ));
        if (BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.SNOWY)) {
            setFoxType(Type.SNOW);
        }
        if (rand.nextFloat() < 0.2F) {
            setCurrentItemOrArmor(0, pickSpawnItem());
        }

        SpawnGroup group = data instanceof SpawnGroup ? (SpawnGroup) data : new SpawnGroup();
        if (++group.size > 2) {
            setGrowingAge(-24000);
        }
        return group;
    }

    private static class SpawnGroup implements IEntityLivingData {

        private int size;
    }

    private ItemStack pickSpawnItem() {
        boolean rabbits = ModItems.RABBIT_FOOT.isEnabled();
        int extra = rabbits ? 0 : 5;
        List<WeightedRandomChestContent> items = new ArrayList<>();
        items.add(new WeightedRandomChestContent(Items.emerald, 0, 1, 1, 5));
        items.add(new WeightedRandomChestContent(Items.egg, 0, 1, 1, 15 + extra));
        items.add(new WeightedRandomChestContent(Items.wheat, 0, 1, 1, 20 + extra));
        items.add(new WeightedRandomChestContent(Items.leather, 0, 1, 1, 20 + extra));
        items.add(new WeightedRandomChestContent(Items.feather, 0, 1, 1, 20 + extra));
        if (rabbits) {
            items.add(new WeightedRandomChestContent(ModItems.RABBIT_FOOT.get(), 0, 1, 1, 10));
            items.add(new WeightedRandomChestContent(ModItems.RABBIT_HIDE.get(), 0, 1, 1, 10));
        }
        return WeightedRandom.getRandomItem(rand, items).theItemId;
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityFox other = (EntityFox) mate;
        EntityFox cub = new EntityFox(worldObj);
        cub.setFoxType((rand.nextBoolean() ? this : other).getFoxType());
        if (other != this) {
            cub.addBreeder(func_146083_cb());
            cub.addBreeder(other.func_146083_cb());
        } else if (eggUser != null) { // a spawn egg passes the fox itself
            cub.trustedPlayers.add(eggUser.getUniqueID());
        }
        return cub;
    }

    @Override
    public boolean interact(EntityPlayer player) {
        eggUser = player;
        boolean used = super.interact(player);
        eggUser = null;
        return used;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        Item item = stack.getItem();
        if (item == Items.wheat) return !ModItems.SWEET_BERRIES.isEnabled() && !ModItems.GLOW_BERRIES_ITEM.isEnabled();
        return item == ModItems.SWEET_BERRIES.get() || item == ModItems.GLOW_BERRIES_ITEM.get();
    }

    /** Called when a player has fed it. */
    @Override
    public void func_146082_f(EntityPlayer player) {
        super.func_146082_f(player);
        playFoxSound("eat");
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void updateAITasks() {
        if (ticksExisted == 1) { // a pose read from NBT has no running task that would end it
            setPose(Pose.STANDING);
        }
        super.updateAITasks();

        // The look helper has just set the pitch, but in these poses it is the tilt of the whole body
        if (isPouncing()) {
            double speed = MathHelper.sqrt_double(motionX * motionX + motionZ * motionZ);
            rotationPitch = (float) -Math.toDegrees(Math.atan2(motionY, speed));
        } else if (isStuckInSnow()) {
            rotationPitch = 60F;
        }
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();

        if (!worldObj.isRemote && isEntityAlive()) {
            pickUpItem();
            eatHeldFood();
            if (isAngry() && rand.nextInt(20) == 0) {
                playFoxSound("aggro");
            }
            if (followOwner) {
                EntityPlayer owner = getTrustedPlayer();
                followOwner = owner == null || getDistanceSqToEntity(owner) <= 64D * 64D;
            }
        }

        boolean crouching = isInSneakingPose();
        prevCrouch = crouch;
        crouch = crouching ? Math.min(crouch + 0.2F, CROUCH_DEPTH) : 0F;
        prevHeadRoll = headRoll;
        headRoll += ((crouching ? 0.35F : 0F) - headRoll) * 0.4F;
    }

    private void pickUpItem() {
        ItemStack held = getHeldItem();
        if (isFood(held) || !canGrief()) return;

        for (EntityItem item : worldObj.getEntitiesWithinAABB(EntityItem.class, boundingBox.expand(1D, 1D, 1D))) {
            ItemStack stack = item.getEntityItem();
            if (item.isDead || item.delayBeforeCanPickup > 0 || held != null && !isFood(stack)) continue;

            EntityPlayer thrower = ServerEventHandler.INSTANCE.droppedEntityItems.getIfPresent(item);
            if (thrower != null && thrower == getTrustedPlayer() && isBreedingItem(stack)) {
                followOwner = true;
            }
            if (held != null) {
                entityDropItem(held, 0F).delayBeforeCanPickup = 40;
                playFoxSound("spit");
            }
            holdItem(stack.splitStack(1));
            onItemPickup(item, 1);
            item.setDead();
            entityDropItem(stack, 0F); // does nothing if it was the last one
            return;
        }
    }

    private void eatHeldFood() {
        ItemStack held = getHeldItem();
        if (!isFood(held) || !onGround || getAttackTarget() != null || isPlayerSleeping()) return;

        if (++foodTicks >= CHEWING_END) {
            ItemFood food = (ItemFood) held.getItem();
            if (food.potionId > 0 && rand.nextFloat() < food.potionEffectProbability) {
                addPotionEffect(new PotionEffect(food.potionId, food.potionDuration * 20, food.potionAmplifier));
            }
            holdItem(null);
        } else if (foodTicks > CHEWING_START && rand.nextInt(10) == 0) {
            playFoxSound("eat");
            worldObj.setEntityState(this, (byte) 45);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte state) {
        ItemStack held = getHeldItem();
        if (state != 45) {
            super.handleHealthUpdate(state);
        } else if (held != null) {
            String particle = "iconcrack_" + Item.getIdFromItem(held.getItem()) + "_" + held.getItemDamage();
            double yaw = Math.toRadians(renderYawOffset);
            for (int i = 0; i < 8; i++) {
                worldObj.spawnParticle(
                    particle,
                    posX - Math.sin(yaw) * width,
                    posY + height * 0.4D,
                    posZ + Math.cos(yaw) * width,
                    (rand.nextDouble() - 0.5D) * 0.1D,
                    rand.nextDouble() * 0.1D + 0.1D,
                    (rand.nextDouble() - 0.5D) * 0.1D);
            }
        }
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (attackTime > 0 || !(target instanceof EntityLivingBase prey)) return false;

        float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue()
            + EnchantmentHelper.getEnchantmentModifierLiving(this, prey);
        int fireAspect = EnchantmentHelper.getFireAspectModifier(this);
        // Before the bite, so that what it kills drops cooked meat
        if (fireAspect > 0) prey.setFire(4 * fireAspect);
        if (!prey.attackEntityFrom(DamageSource.causeMobDamage(this), damage)) return false;

        attackTime = 20;
        playFoxSound("bite");
        double push = 0.5D * EnchantmentHelper.getKnockbackModifier(this, prey);
        if (push > 0D) {
            double yaw = Math.toRadians(rotationYaw);
            prey.addVelocity(-Math.sin(yaw) * push, 0.1D, Math.cos(yaw) * push);
        }
        EnchantmentHelper.func_151384_a(prey, this); // what the prey wears, like Thorns
        EnchantmentHelper.func_151385_b(this, prey); // what the fox holds, like Bane of Arthropods
        return true;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return source != BlockBerryBush.SWEET_BERRY_BUSH && super.attackEntityFrom(source, amount);
    }

    @Override
    public void onDeath(DamageSource source) {
        // Not in dropEquipment, which is skipped for cubs and without mob loot
        if (!worldObj.isRemote && getHeldItem() != null) {
            entityDropItem(getHeldItem(), 0F);
            holdItem(null);
        }
        super.onDeath(source);
    }

    /** Can take falls two blocks higher than other animals, as its own pounce is that high. */
    public float computeFallDistance(float distance) {
        return distance - 2F;
    }

    public int getLootingLevel() {
        return EnchantmentHelper.getLootingModifier(this);
    }

    @Override
    public float getEyeHeight() {
        return isChild() ? height * 0.85F : 0.4F;
    }

    /** Vanilla's own pick-up also takes armour and swaps swords. */
    @Override
    public boolean canPickUpLoot() {
        return false;
    }

    @Override
    public void playLivingSound() {
        if (!worldObj.isDaytime() && rand.nextInt(10) == 0 && worldObj.getClosestPlayerToEntity(this, 16D) == null) {
            playSound(foxSound("screech"), 2F, getSoundPitch());
        } else {
            super.playLivingSound();
        }
    }

    @Override
    protected String getLivingSound() {
        return foxSound(isPlayerSleeping() ? "sleep" : "ambient");
    }

    @Override
    protected String getHurtSound() {
        return foxSound("hurt");
    }

    @Override
    protected String getDeathSound() {
        return foxSound("death");
    }

    private static String foxSound(String name) {
        return Reference.MCAssetVer + ":entity.fox." + name;
    }

    public void playFoxSound(String name) {
        playSound(foxSound(name), getSoundVolume(), getSoundPitch());
    }

    // What the AI tasks ask

    public static boolean isPrey(Entity entity) {
        return entity instanceof EntityChicken || entity instanceof EntityRabbit;
    }

    private static boolean isFood(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemFood;
    }

    /** It only attacks something that is not prey to defend a player. */
    public boolean isAngry() {
        return getAttackTarget() != null && !isPrey(getAttackTarget());
    }

    public boolean canGrief() {
        return worldObj.getGameRules()
            .getGameRuleBooleanValue("mobGriefing");
    }

    public boolean isUnderSky() {
        return worldObj.canBlockSeeTheSky(
            MathHelper.floor_double(posX),
            MathHelper.floor_double(boundingBox.minY + 0.5D),
            MathHelper.floor_double(posZ));
    }

    /** Not on grass and light below 12. */
    public boolean isDark(double x, double y, double z) {
        return getBlockPathWeight(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z))
            < 0F;
    }

    /** For AI tasks, which are only asked to start every third tick. */
    public boolean rollPerTick(float chancePerTick) {
        return rand.nextFloat() < chancePerTick * 3F;
    }

    /** Whether nothing worrying is within 12 blocks. Looks around twice a second at most. */
    public boolean isSafe() {
        if (ticksExisted >= nextSafetyCheck) {
            nextSafetyCheck = ticksExisted + 10;
            safe = worldObj
                .selectEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(12D, 6D, 12D), this::isWorrying)
                .isEmpty();
        }
        return safe;
    }

    private boolean isWorrying(Entity entity) {
        if (entity instanceof EntityPlayer player) return !player.isPlayerSleeping() && !ignoresPlayer(player);
        if (entity instanceof EntityTameable animal) return !animal.isTamed();
        return !(entity instanceof EntityFox);
    }

    public boolean ignoresPlayer(EntityPlayer player) {
        return player.isSneaking() || player.capabilities.isCreativeMode
            || trusts(player)
            || SpectatorMode.isSpectator(player);
    }

    public boolean trusts(Entity entity) {
        return trustedPlayers.contains(entity.getUniqueID());
    }

    private void addBreeder(EntityPlayer player) {
        if (player != null && !trusts(player)) {
            trustedPlayers.add(player.getUniqueID());
            player.triggerAchievement(AchievementList.field_150962_H); // breedCow
        }
    }

    /** The first trusted player who is in this world. */
    public EntityPlayer getTrustedPlayer() {
        for (UUID id : trustedPlayers) {
            EntityPlayer player = worldObj.func_152378_a(id);
            if (player != null) return player;
        }
        return null;
    }

    public void holdItem(ItemStack stack) {
        setCurrentItemOrArmor(0, stack);
        foodTicks = 0;
    }

    // Synced state

    public Type getFoxType() {
        return dataWatcher.getWatchableObjectByte(WATCHER_TYPE) == Type.SNOW.ordinal() ? Type.SNOW : Type.RED;
    }

    private void setFoxType(Type type) {
        dataWatcher.updateObject(WATCHER_TYPE, (byte) type.ordinal());
    }

    private boolean isPose(Pose pose) {
        return dataWatcher.getWatchableObjectByte(WATCHER_POSE) == pose.ordinal();
    }

    public void setPose(Pose pose) {
        dataWatcher.updateObject(WATCHER_POSE, (byte) pose.ordinal());
    }

    public boolean isSitting() {
        return isPose(Pose.SITTING);
    }

    @Override
    public boolean isPlayerSleeping() {
        return isPose(Pose.SLEEPING);
    }

    public boolean isInSneakingPose() {
        return isPose(Pose.CROUCHING);
    }

    public boolean isPouncing() {
        return isPose(Pose.POUNCING);
    }

    /** Nose down, after a pounce that missed. */
    public boolean isStuckInSnow() {
        return isPose(Pose.STUCK);
    }

    public boolean isFullyCrouched() {
        return crouch >= CROUCH_DEPTH;
    }

    /** How far the body has sunk while crouching, in pixels. */
    public float getBodyRotationHeightOffset(float partialTicks) {
        return prevCrouch + (crouch - prevCrouch) * partialTicks;
    }

    /** How far the head is tilted while crouching, in radians. */
    public float getHeadRoll(float partialTicks) {
        return prevHeadRoll + (headRoll - prevHeadRoll) * partialTicks;
    }
}
