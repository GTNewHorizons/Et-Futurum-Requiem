package ganymedes01.etfuturum.entities;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAITarget;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.EntityLookHelper;
import net.minecraft.entity.monster.EntityGolem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Facing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.oredict.OreDictionary;

import org.apache.commons.lang3.ArrayUtils;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.ModItems;
import ganymedes01.etfuturum.configuration.configs.ConfigTweaks;
import ganymedes01.etfuturum.lib.Reference;
import ganymedes01.etfuturum.recipes.ModRecipes;
import ganymedes01.etfuturum.spectator.SpectatorMode;

/**
 * Sits in one block space on a solid block. Its "face" is the side of that space it sits on, numbered like the sides of
 * a block: 0 down, 1 up, 2 north, 3 south, 4 west, 5 east. The lid opens to the opposite side, which is
 * {@code face ^ 1}.
 */
public class EntityShulker extends EntityGolem implements IMob {

    private static final int WATCHER_FACE = 12;
    private static final int WATCHER_PEEK = 13;
    private static final int WATCHER_COLOR = 17;

    private static final byte UNDYED = 16;
    private static final int PEEKING = 30;
    private static final int OPEN = 100;
    private static final float LID_SPEED = 0.05F;
    private static final double TARGET_RANGE = 20D;
    private static final int SLIDE_TICKS = 6;

    /** How far the lid is open now, 0 to 1. The synced value is how far it should be. */
    private float lid, prevLid;
    /** Client only: where it teleported from, seen from its new place, and the tick at which it stops sliding there. */
    private double slideX, slideY, slideZ;
    private int slideEnd;

    public EntityShulker(World world) {
        super(world);
        setSize(1F, 1F);
        isImmuneToFire = true;
        experienceValue = 5;
        persistenceRequired = true;
        renderYawOffset = prevRenderYawOffset = 180F;
        lookHelper = new LookHelper();

        // Peeking and looking go together, shooting ends both
        tasks.addTask(1, new Shoot());
        tasks.addTask(2, new Peek());
        tasks.addTask(3, new EntityAIWatchClosest(this, EntityPlayer.class, 8F));
        tasks.addTask(4, new EntityAILookIdle(this));

        targetTasks.addTask(1, new EntityAIHurtByTarget(this, true) {

            @Override
            public boolean shouldExecute() {
                return !(getAITarget() instanceof EntityShulker) && super.shouldExecute();
            }

            @Override
            protected double getTargetDistance() {
                return TARGET_RANGE;
            }
        });
        targetTasks.addTask(2, new FindTarget());
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30D);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(WATCHER_FACE, (byte) 0);
        dataWatcher.addObject(WATCHER_PEEK, (byte) 0);
        dataWatcher.addObject(WATCHER_COLOR, UNDYED);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setByte("AttachFace", (byte) getAttachmentFacing());
        tag.setByte("Peek", (byte) getPeek());
        tag.setInteger("APX", MathHelper.floor_double(posX));
        tag.setInteger("APY", MathHelper.floor_double(posY));
        tag.setInteger("APZ", MathHelper.floor_double(posZ));
        tag.setByte("Color", getColor());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setFace(MathHelper.clamp_int(tag.getByte("AttachFace"), 0, 5));
        dataWatcher.updateObject(WATCHER_PEEK, (byte) MathHelper.clamp_int(tag.getByte("Peek"), 0, OPEN));
        setColor(tag.hasKey("Color") ? tag.getByte("Color") : UNDYED);
        if (tag.hasKey("APX")) {
            setPosition(tag.getInteger("APX"), tag.getInteger("APY"), tag.getInteger("APZ"));
        }
        if (!tag.hasKey("PersistenceRequired")) { // for example from a command
            persistenceRequired = true;
        }
    }

    public int getAttachmentFacing() {
        return dataWatcher.getWatchableObjectByte(WATCHER_FACE);
    }

    private void setFace(int face) {
        dataWatcher.updateObject(WATCHER_FACE, (byte) face);
    }

    public byte getColor() {
        return dataWatcher.getWatchableObjectByte(WATCHER_COLOR);
    }

    public void setColor(byte color) {
        dataWatcher.updateObject(WATCHER_COLOR, color < 0 || color > UNDYED ? UNDYED : color);
    }

    private int getPeek() {
        return dataWatcher.getWatchableObjectByte(WATCHER_PEEK);
    }

    private void setPeek(int peek) {
        int old = getPeek();
        if (peek != old) {
            dataWatcher.updateObject(WATCHER_PEEK, (byte) peek);
            playShulkerSound(peek > old ? "open" : "close", 1F, 1F);
        }
    }

    private boolean isClosed() {
        return getPeek() == 0;
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    public void onUpdate() {
        if (worldObj.isRemote) {
            ignoreFrustumCheck = ticksExisted < slideEnd; // it is drawn outside of its hitbox while it slides
        } else if (isEntityAlive()) {
            checkPlace();
        }
        super.onUpdate();
        moveLid();
    }

    /** Finds it another place if it cannot stay where it is. */
    private void checkPlace() {
        if (ridingEntity != null) {
            setFace(0);
            return;
        }
        setPosition(posX, posY, posZ); // it may just have got off a vehicle

        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(posY);
        int z = MathHelper.floor_double(posZ);
        Block block = worldObj.getBlock(x, y, z);
        if (block == Blocks.piston_extension) return; // about to push it, see moveEntity
        if (block.getMaterial() == Material.water) {
            setColor(UNDYED);
        }

        boolean canStay = worldObj.isAirBlock(x, y, z) && isSolid(x, y, z, getAttachmentFacing())
            && (ticksExisted % 10 != 0 || hasRoom(x, y, z, getAttachmentFacing()));
        if (!canStay) {
            int face = findFace(x, y, z);
            if (face >= 0) {
                settle(x, y, z, face);
            } else {
                teleport();
            }
        }
    }

    /** The first face it can sit on in this space, or -1. */
    private int findFace(int x, int y, int z) {
        if (worldObj.isAirBlock(x, y, z)) {
            for (int face = 0; face < 6; face++) {
                if (isSolid(x, y, z, face) && hasRoom(x, y, z, face)) return face;
            }
        }
        return -1;
    }

    private boolean isSolid(int x, int y, int z, int face) {
        return worldObj.isSideSolid(
            x + Facing.offsetsXForSide[face],
            y + Facing.offsetsYForSide[face],
            z + Facing.offsetsZForSide[face],
            ForgeDirection.getOrientation(face ^ 1));
    }

    /** Whether nothing solid is in its space or in the one it opens into. */
    private boolean hasRoom(int x, int y, int z, int face) {
        AxisAlignedBB box = blockBox(x, y, z)
            .addCoord(-Facing.offsetsXForSide[face], -Facing.offsetsYForSide[face], -Facing.offsetsZForSide[face]);
        return worldObj.getCollidingBoundingBoxes(this, box)
            .isEmpty();
    }

    private static AxisAlignedBB blockBox(int x, int y, int z) {
        return AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1);
    }

    /** Takes a new place, where it starts closed. */
    private void settle(int x, int y, int z, int face) {
        setFace(face);
        dataWatcher.updateObject(WATCHER_PEEK, (byte) 0);
        lid = prevLid = 0F;
        setPosition(x, y, z);
    }

    private boolean teleport() {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(posY);
        int z = MathHelper.floor_double(posZ);
        for (int i = 0; i < 5; i++) {
            int newX = x + rand.nextInt(17) - 8;
            int newY = y + rand.nextInt(17) - 8;
            int newZ = z + rand.nextInt(17) - 8;
            int face = newY > 0 ? findFace(newX, newY, newZ) : -1;
            if (face >= 0) {
                mountEntity(null);
                settle(newX, newY, newZ, face);
                playShulkerSound("teleport", 1F, 1F);
                setAttackTarget(null);
                setRevengeTarget(null);
                return true;
            }
        }
        return false;
    }

    /** Teleports, and may leave a second shulker behind. The more there are already, the less likely. */
    private void multiply() {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(posY);
        int z = MathHelper.floor_double(posZ);
        int face = getAttachmentFacing();
        if (!teleport()) return;

        int shulkers = 0;
        List<EntityShulker> nearby = worldObj
            .getEntitiesWithinAABB(EntityShulker.class, blockBox(x, y, z).expand(8D, 8D, 8D));
        for (EntityShulker shulker : nearby) {
            if (shulker.isEntityAlive()) {
                shulkers++;
            }
        }
        if (rand.nextFloat() < 1F - (shulkers - 1) / 5F) {
            EntityShulker second = new EntityShulker(worldObj);
            second.setColor(getColor());
            second.settle(x, y, z, face);
            worldObj.spawnEntityInWorld(second);
        }
    }

    private void moveLid() {
        prevLid = lid;
        float goal = getPeek() / 100F;
        if (lid == goal) return;

        double before = getLidRise(1F);
        lid = lid < goal ? Math.min(lid + LID_SPEED, goal) : Math.max(lid - LID_SPEED, goal);
        double rise = getLidRise(1F) - before;
        setPosition(posX, posY, posZ); // for the new hitbox
        if (rise > 0D) {
            pushEntities(rise);
        }
    }

    private void pushEntities(double distance) {
        int face = getAttachmentFacing();
        List<Entity> entities = worldObj.getEntitiesWithinAABBExcludingEntity(this, boundingBox);
        for (Entity entity : entities) {
            if (!entity.noClip && !(entity instanceof EntityShulker) && entity != ridingEntity) {
                entity.moveEntity(
                    -Facing.offsetsXForSide[face] * distance,
                    -Facing.offsetsYForSide[face] * distance,
                    -Facing.offsetsZForSide[face] * distance);
            }
        }
    }

    /** How far the lid is open, 0 to 1. */
    public float getLid(float partialTicks) {
        return prevLid + (lid - prevLid) * partialTicks;
    }

    /** How far the lid has risen, in blocks. It starts and ends slowly. */
    public double getLidRise(float partialTicks) {
        return 0.5D - 0.5D * Math.cos(Math.PI * getLid(partialTicks));
    }

    /** The hitbox: its block space, and as much more as the lid has risen. */
    @Override
    public void setPosition(double x, double y, double z) {
        if (ridingEntity == null) { // it always sits in the middle of a block space
            x = MathHelper.floor_double(x) + 0.5D;
            y = MathHelper.floor_double(y);
            z = MathHelper.floor_double(z) + 0.5D;
            if (ticksExisted > 0 && worldObj.isRemote && getDistanceSq(x, y, z) > 0D) {
                startSlide(x, y, z);
            }
        }
        super.setPosition(x, y, z);
        if (lid > 0F) {
            int face = getAttachmentFacing();
            double rise = getLidRise(1F);
            boundingBox.setBB(
                boundingBox.addCoord(
                    -Facing.offsetsXForSide[face] * rise,
                    -Facing.offsetsYForSide[face] * rise,
                    -Facing.offsetsZForSide[face] * rise));
        }
    }

    private void startSlide(double newX, double newY, double newZ) {
        slideX = posX - newX;
        slideY = posY - newY;
        slideZ = posZ - newZ;
        slideEnd = ticksExisted + SLIDE_TICKS + 1; // the current tick is not drawn any more
        lid = prevLid = 0F;
        // Or vanilla would draw it halfway as well
        lastTickPosX = prevPosX = newX;
        lastTickPosY = prevPosY = newY;
        lastTickPosZ = prevPosZ = newZ;
    }

    /** Where to draw it, seen from its real position: {x, y, z}, or null if it is there already. */
    public double[] getSlide(float partialTicks) {
        float left = (slideEnd - ticksExisted - partialTicks) / SLIDE_TICKS;
        return left <= 0F ? null : new double[] { slideX * left * left, slideY * left * left, slideZ * left * left };
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int steps) {
        if (ridingEntity == null) {
            setPosition(x, y, z); // at once: vanilla would move it there in steps, but it slides by itself
        }
        setRotation(yaw, pitch);
    }

    /** Called on the client when a synced value has arrived. */
    @Override
    public void func_145781_i(int id) {
        if (id == WATCHER_FACE) {
            lid = prevLid = 0F;
            setPosition(posX, posY, posZ);
        }
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        motionX = motionY = motionZ = 0D;
    }

    /** Pistons call this. One that moves into its space takes it along by a whole block. */
    @Override
    public void moveEntity(double x, double y, double z) {
        int blockX = MathHelper.floor_double(posX);
        int blockY = MathHelper.floor_double(posY);
        int blockZ = MathHelper.floor_double(posZ);
        if (!worldObj.isRemote && ridingEntity == null
            && worldObj.getBlock(blockX, blockY, blockZ) == Blocks.piston_extension) {
            settle(
                blockX + (int) Math.signum(x),
                blockY + (int) Math.signum(y),
                blockZ + (int) Math.signum(z),
                getAttachmentFacing());
        }
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    /** Makes it solid for others. */
    @Override
    public AxisAlignedBB getBoundingBox() {
        return isEntityAlive() ? boundingBox : null;
    }

    /** Turns the body. It never does that by itself, only with its vehicle. */
    @Override
    protected float func_110146_f(float yaw, float distance) {
        renderYawOffset = ridingEntity == null ? 180F : ridingEntity.rotationYaw;
        return distance;
    }

    @Override
    public float getEyeHeight() {
        return 0.5F;
    }

    /** Only matters for one that spawned naturally, see ServerEventHandler. All others are persistent. */
    @Override
    protected boolean canDespawn() {
        return true;
    }

    @Override
    public int getTotalArmorValue() {
        return isClosed() ? 20 : super.getTotalArmorValue();
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean closed = isClosed();
        Entity projectile = source.getSourceOfDamage();
        if (closed && projectile instanceof EntityArrow || !super.attackEntityFrom(source, amount)) return false;

        if (isEntityAlive()) {
            if (getHealth() < getMaxHealth() / 2F && rand.nextInt(4) == 0) {
                teleport();
            } else if (!closed && projectile instanceof EntityShulkerBullet) {
                multiply();
            }
        }
        return true;
    }

    @Override
    public boolean canAttackClass(Class<? extends Entity> type) {
        return true; // vanilla mobs leave creepers and ghasts alone
    }

    @Override
    protected boolean interact(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (!ConfigTweaks.dyableShulkers || held == null) return false;

        boolean bucket = held.getItem() == Items.water_bucket;
        int color = bucket ? UNDYED : getDyeColor(held);
        if (color < 0 || color == getColor()) return false;

        if (!worldObj.isRemote) {
            setColor((byte) color);
            if (!bucket && !player.capabilities.isCreativeMode) {
                held.stackSize--;
            }
        }
        return true;
    }

    /** The colour of a dye, numbered like wool, or -1 if it is none. */
    private static int getDyeColor(ItemStack stack) {
        for (int id : OreDictionary.getOreIDs(stack)) {
            int index = ArrayUtils.indexOf(ModRecipes.ore_dyes, OreDictionary.getOreName(id));
            if (index >= 0) return 15 - index;
        }
        return -1;
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return ModEntityList.getEggFromEntity(this);
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {
        if (ModItems.SHULKER_SHELL.isEnabled() && rand.nextFloat() < 0.5F + looting * 0.0625F) {
            entityDropItem(ModItems.SHULKER_SHELL.newItemStack(), 0F);
        }
    }

    private static String getSound(String name) {
        return Reference.MCAssetVer + ":entity.shulker." + name;
    }

    private void playShulkerSound(String name, float volume, float pitch) {
        playSound(getSound(name), volume, pitch);
    }

    @Override
    protected String getLivingSound() {
        return isClosed() ? null : getSound("ambient");
    }

    @Override
    protected String getHurtSound() {
        return getSound(isClosed() ? "hurt_closed" : "hurt");
    }

    @Override
    protected String getDeathSound() {
        return getSound("death");
    }

    /** Whether a target is out of the game for good. */
    static boolean isGone(EntityLivingBase target, World world) {
        return !target.isEntityAlive() || target.worldObj != world
            || target instanceof EntityPlayer player && SpectatorMode.isSpectator(player);
    }

    /**
     * Vanilla turns the head round the vertical axis. Here it has to turn round the axis of the shulker, so this turns
     * the place to look at instead: as if the shulker sat on the floor, with its front to the north.
     */
    private class LookHelper extends EntityLookHelper {

        LookHelper() {
            super(EntityShulker.this);
        }

        @Override
        public void setLookPositionWithEntity(Entity target, float yawSpeed, float pitchSpeed) {
            setLookPosition(target.posX, target.posY + target.getEyeHeight(), target.posZ, yawSpeed, pitchSpeed);
        }

        @Override
        public void setLookPosition(double x, double y, double z, float yawSpeed, float pitchSpeed) {
            int face = getAttachmentFacing();
            double east = x - posX;
            double south = z - posZ;
            if (face == 1) {
                south = -south; // its front points south there
            } else if (face > 1) {
                east = south * Facing.offsetsXForSide[face] - east * Facing.offsetsZForSide[face];
                south = posY + getEyeHeight() - y; // its front points up there
            }
            super.setLookPosition(posX + east, y, posZ + south, yawSpeed, pitchSpeed);
        }
    }

    /** Opens the lid a bit now and then. */
    private class Peek extends EntityAIBase {

        private int end;

        Peek() {
            setMutexBits(4);
        }

        @Override
        public boolean shouldExecute() {
            return rand.nextInt(40) < 3; // vanilla asks only every third tick, so this is 1 in 40 per tick
        }

        @Override
        public boolean continueExecuting() {
            return ticksExisted < end;
        }

        @Override
        public void startExecuting() {
            end = ticksExisted + 20 * (1 + rand.nextInt(3));
            setPeek(PEEKING);
        }

        @Override
        public void resetTask() {
            if (getAttackTarget() == null) { // otherwise it goes on opening to shoot
                setPeek(0);
            }
        }
    }

    /** Opens the lid and shoots at the target, or forgets it when it is dead or too far away. */
    private class Shoot extends EntityAIBase {

        private int nextShot;

        Shoot() {
            setMutexBits(7);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase target = getAttackTarget();
            if (target == null) return false;
            if (worldObj.difficultySetting == EnumDifficulty.PEACEFUL || isGone(target, worldObj)
                || getDistanceSqToEntity(target) > TARGET_RANGE * TARGET_RANGE) {
                setAttackTarget(null);
                return false;
            }
            return true;
        }

        @Override
        public void startExecuting() {
            nextShot = ticksExisted + 20;
            setPeek(OPEN);
        }

        @Override
        public void resetTask() {
            setPeek(0);
        }

        @Override
        public void updateTask() {
            EntityLivingBase target = getAttackTarget();
            getLookHelper().setLookPositionWithEntity(target, 30F, 30F);
            if (ticksExisted >= nextShot) {
                nextShot = ticksExisted + 10 * (2 + rand.nextInt(10));
                worldObj.spawnEntityInWorld(new EntityShulkerBullet(worldObj, EntityShulker.this, target));
                playShulkerSound("shoot", 2F, 0.8F + rand.nextFloat() * 0.4F);
            }
        }
    }

    /** Looks for the nearest player. */
    private class FindTarget extends EntityAITarget {

        private EntityPlayer found;

        FindTarget() {
            super(EntityShulker.this, false);
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            // It is asked every third tick already, but a search is expensive
            if (rand.nextInt(3) != 0 || worldObj.difficultySetting == EnumDifficulty.PEACEFUL) return false;

            // 4 blocks along its own axis: 0 is y, 1 is z, 2 is x
            int axis = getAttachmentFacing() / 2;
            double range = getEntityAttribute(SharedMonsterAttributes.followRange).getAttributeValue();
            AxisAlignedBB area = boundingBox
                .expand(axis == 2 ? 4D : range, axis == 0 ? 4D : range, axis == 1 ? 4D : range);
            List<EntityPlayer> players = worldObj
                .selectEntitiesWithinAABB(EntityPlayer.class, area, player -> canTarget((EntityPlayer) player));
            if (players.isEmpty()) return false;
            found = Collections.min(players, Comparator.comparingDouble(EntityShulker.this::getDistanceSqToEntity));
            return true;
        }

        private boolean canTarget(EntityPlayer player) {
            return isSuitableTarget(player, false) && !isGone(player, worldObj) && getEntitySenses().canSee(player);
        }

        @Override
        public void startExecuting() {
            super.startExecuting();
            setAttackTarget(found);
        }

        /** How far away it keeps a target. */
        @Override
        protected double getTargetDistance() {
            return TARGET_RANGE;
        }
    }
}
