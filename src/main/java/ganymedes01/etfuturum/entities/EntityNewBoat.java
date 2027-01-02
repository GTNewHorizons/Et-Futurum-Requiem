package ganymedes01.etfuturum.entities;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLilyPad;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.compat.ExternalContent;
import ganymedes01.etfuturum.configuration.configs.ConfigBlocksItems;
import ganymedes01.etfuturum.configuration.configs.ConfigTweaks;
import ganymedes01.etfuturum.items.ItemNewBoat;
import ganymedes01.etfuturum.lib.Reference;
import ganymedes01.etfuturum.network.BoatMoveMessage;

/**
 * A boat or raft. The first rider sits on the boat itself and drives, the second one on its {@link EntityNewBoatSeat}.
 * A player at the oars moves the boat on their own client, which tells the server. The server moves all other boats.
 */
public class EntityNewBoat extends Entity {

    private static final int WATCHER_DAMAGE = 17;
    private static final int WATCHER_HIT_TICKS = 18;
    private static final int WATCHER_ROCK_DIRECTION = 19;
    private static final int WATCHER_TYPE = 20;
    private static final int WATCHER_PADDLES = 21;

    private static final String OAK = "minecraft:oak";
    private static final String CLASS_PREFIX = "classpath:";

    private static final double GRAVITY = 0.04D;
    /** The share of its height that is under water when the boat floats. */
    private static final double FLOATING_SHARE = 0.65D;
    /** How deep the boat lands in water after a fall. */
    private static final double LANDING_DEPTH = 0.46D;
    private static final int MAX_UNDER_WATER_TICKS = 60;
    private static final float MAX_DAMAGE = 40F;
    private static final int HIT_TICKS = 10;
    /** An empty boat that lies still only ticks this often. */
    private static final int REST_TICKS = 5;
    private static final float MAX_VIEW_ANGLE = 105F;
    /** Ticks for one stroke of a paddle, and the one with the sound. */
    private static final int STROKE_TICKS = 16;
    private static final int SOUND_TICK = 2;

    private enum Place {
        UNDER_STILL_WATER,
        UNDER_FLOWING_WATER,
        WATER,
        LAND,
        AIR
    }

    private Place place;
    private double waterSurface;
    /** The average of the blocks the boat stands on, 0 if there are none. */
    private float slipperiness;
    private float turnSpeed;
    private int underWaterTicks;
    /** The highest point since the boat last stood or floated, only known on the server. */
    private double fallStart;
    /** For the left and the right paddle, how many ticks it has been moving. */
    private final int[] strokeTicks = new int[2];
    private EntityNewBoatSeat seat;
    private String boatName;

    /** Where the server says the boat is, and in how many ticks this client gets it there. */
    private double serverX, serverY, serverZ;
    private float serverYaw;
    private int followTicks;

    public EntityNewBoat(World world) {
        super(world);
        preventEntitySpawning = true;
        setSize(1.375F, 0.5625F);
    }

    public EntityNewBoat(World world, double x, double y, double z) {
        this(world);
        setPosition(x, y, z);
        prevPosX = x;
        prevPosY = y;
        prevPosZ = z;
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(WATCHER_DAMAGE, 0F);
        dataWatcher.addObject(WATCHER_HIT_TICKS, 0);
        dataWatcher.addObject(WATCHER_ROCK_DIRECTION, 1);
        dataWatcher.addObject(WATCHER_TYPE, OAK);
        dataWatcher.addObject(WATCHER_PADDLES, (byte) 0);
    }

    // Kind and name

    public void setBoatType(String domain, String type) {
        String key = domain + ":" + type;
        dataWatcher.updateObject(WATCHER_TYPE, ItemNewBoat.BOAT_INFO.containsKey(key) ? key : OAK);
    }

    /** Domain and wood, the key of this boat in {@link ItemNewBoat#BOAT_INFO}. */
    public String getBoatType() {
        return dataWatcher.getWatchableObjectString(WATCHER_TYPE);
    }

    public boolean isRaft() {
        ItemNewBoat.BoatInfo info = ItemNewBoat.BOAT_INFO.get(getBoatType());
        return info != null && info.isRaft();
    }

    public ResourceLocation getResourceLocation() {
        String[] type = getBoatType().split(":");
        return new ResourceLocation(type[0], "textures/entity/boat/" + type[1] + ".png");
    }

    public void setBoatName(String name) {
        boatName = name;
    }

    public String getBoatName() {
        return boatName;
    }

    // Tick

    @Override
    public void onUpdate() {
        if (isResting() && ticksExisted % REST_TICKS != 0) {
            return;
        }
        super.onUpdate();
        if (!worldObj.isRemote) {
            dataWatcher.updateObject(WATCHER_HIT_TICKS, Math.max(0, getHitTicks() - 1));
            dataWatcher.updateObject(WATCHER_DAMAGE, Math.max(0F, getDamage() - 1F));
        }
        if (isDead || isChunkMissing()) {
            stop();
            return;
        }

        boolean wasFalling = place == Place.AIR;
        findPlace();
        if (!worldObj.isRemote && breaksFromFall(wasFalling)) {
            breakBoat();
            return;
        }
        if (isMovedHere()) {
            slowDownAndFall();
            steer();
            clearSnowAndLilyPads();
            moveEntity(motionX, motionY, motionZ);
            if (motionX * motionX + motionY * motionY + motionZ * motionZ < 1E-8D && Math.abs(turnSpeed) < 0.01F) {
                stop();
            }
            if (worldObj.isRemote) {
                EtFuturum.networkWrapper.sendToServer(new BoatMoveMessage(this));
            }
        } else {
            stop();
            if (worldObj.isRemote) {
                followServer();
            } else {
                clearSnowAndLilyPads();
            }
        }
        if (isDead) {
            return;
        }

        updatePaddles();
        if (!worldObj.isRemote) {
            updateRiders();
        }
        turnRiders();
        if (!worldObj.isRemote || isMovedHere()) {
            touchNearbyEntities();
        }
    }

    /** An empty boat that lies still. Whatever touches it pushes it, which wakes it up. */
    private boolean isResting() {
        return !worldObj.isRemote && place != null
            && riddenByEntity == null
            && (getSeat() != null || !hasSecondSeat())
            && motionX == 0D
            && motionY == 0D
            && motionZ == 0D
            && turnSpeed == 0F
            && getDamage() == 0F
            && !isBurning();
    }

    /** The driver's client gets an empty chunk until the real one arrives, the boat would fall through it. */
    private boolean isChunkMissing() {
        int x = MathHelper.floor_double(posX);
        int z = MathHelper.floor_double(posZ);
        return !worldObj.checkChunksExist(x - 1, 0, z - 1, x + 1, 0, z + 1) || worldObj.getChunkFromBlockCoords(x, z)
            .isEmpty();
    }

    private boolean isMovedHere() {
        if (worldObj.isRemote) {
            // Only true for this client's own player
            return riddenByEntity instanceof EntityPlayer && ((EntityPlayer) riddenByEntity).isClientWorld();
        }
        return !isRealPlayer(riddenByEntity);
    }

    private static boolean isRealPlayer(Entity entity) {
        return entity instanceof EntityPlayerMP && !(entity instanceof FakePlayer);
    }

    private void stop() {
        motionX = motionY = motionZ = 0D;
        turnSpeed = 0F;
    }

    private void followServer() {
        if (followTicks > 0) {
            setPosition(
                posX + (serverX - posX) / followTicks,
                posY + (serverY - posY) / followTicks,
                posZ + (serverZ - posZ) / followTicks);
            rotationYaw += MathHelper.wrapAngleTo180_float(serverYaw - rotationYaw) / followTicks;
            followTicks--;
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int ticks) {
        serverX = x;
        serverY = y;
        serverZ = z;
        if (yaw != rotationYaw || followTicks == 0) { // our own yaw means that the server only sent a position
            serverYaw = yaw;
        }
        followTicks = 3; // while driving this waits until the driver gets off
    }

    /** Clients go by the position alone. The server's speed would only disturb the driver's. */
    @Override
    @SideOnly(Side.CLIENT)
    public void setVelocity(double x, double y, double z) {}

    // Place

    private void findPlace() {
        double fall = place == Place.AIR ? -motionY : 0D;
        boolean flowing = findWaterSurface(fall);
        boolean fellIn = waterSurface > boundingBox.minY && waterSurface <= boundingBox.minY + fall;
        if (fellIn && landOnWater()) {
            place = Place.WATER;
        } else if (waterSurface > boundingBox.maxY) {
            place = flowing ? Place.UNDER_FLOWING_WATER : Place.UNDER_STILL_WATER;
        } else if (waterSurface > boundingBox.minY) {
            place = Place.WATER;
        } else {
            slipperiness = getSlipperiness();
            place = slipperiness > 0F ? Place.LAND : Place.AIR;
        }
    }

    /** Looks for water around the boat and where it just fell through. Returns if the water at the boat's top flows. */
    private boolean findWaterSurface(double fall) {
        int top = MathHelper.floor_double(boundingBox.maxY);
        boolean flowing = false;
        waterSurface = Double.NEGATIVE_INFINITY;
        for (int y = MathHelper.floor_double(boundingBox.minY); y <= boundingBox.maxY + fall; y++) {
            for (int x = MathHelper.floor_double(boundingBox.minX); x < boundingBox.maxX; x++) {
                for (int z = MathHelper.floor_double(boundingBox.minZ); z < boundingBox.maxZ; z++) {
                    if (isWater(x, y, z)) {
                        int meta = worldObj.getBlockMetadata(x, y, z);
                        double air = isWater(x, y + 1, z) ? 0D : BlockLiquid.getLiquidHeightPercent(meta);
                        waterSurface = Math.max(waterSurface, y + 1 - air);
                        flowing |= y == top && meta != 0;
                    }
                }
            }
        }
        return flowing;
    }

    private boolean isWater(int x, int y, int z) {
        return worldObj.getBlock(x, y, z)
            .getMaterial() == Material.water;
    }

    /** After a fall the boat floats at once, however deep it got in that tick. */
    private boolean landOnWater() {
        double up = waterSurface - LANDING_DEPTH - boundingBox.minY;
        if (!worldObj.getCollidingBoundingBoxes(this, boundingBox.getOffsetBoundingBox(0D, up, 0D))
            .isEmpty()) {
            return false;
        }
        setPosition(posX, posY + up, posZ);
        motionY = 0D;
        return true;
    }

    private float getSlipperiness() {
        AxisAlignedBB below = boundingBox.getOffsetBoundingBox(0D, -0.001D, 0D);
        int bottom = MathHelper.floor_double(below.minY);
        List<AxisAlignedBB> boxes = new ArrayList<>();
        float sum = 0F;
        int blocks = 0;
        for (int x = MathHelper.floor_double(below.minX); x < below.maxX; x++) {
            for (int z = MathHelper.floor_double(below.minZ); z < below.maxZ; z++) {
                for (int y = bottom - 1; y <= bottom; y++) { // fences reach into the block above them
                    Block block = worldObj.getBlock(x, y, z);
                    if (!isLilyPad(block)) {
                        boxes.clear();
                        block.addCollisionBoxesToList(worldObj, x, y, z, below, boxes, this);
                        if (!boxes.isEmpty()) {
                            sum += block.slipperiness;
                            blocks++;
                        }
                    }
                }
            }
        }
        return blocks == 0 ? 0F : sum / blocks;
    }

    private static boolean isLilyPad(Block block) {
        return block instanceof BlockLilyPad
            || block.getMaterial() == Material.plants && block == ExternalContent.Blocks.BOP_LILYPAD.get();
    }

    public boolean isUnderWater() {
        return place == Place.UNDER_STILL_WATER || place == Place.UNDER_FLOWING_WATER;
    }

    // Movement

    private void slowDownAndFall() {
        double kept = 0.9D;
        switch (place) {
            case WATER:
                fallInWater((waterSurface - boundingBox.minY) / height);
                break;
            case UNDER_STILL_WATER:
                fallInWater(0.01D); // hardly any lift, it sinks
                kept = 0.45D;
                break;
            case UNDER_FLOWING_WATER:
                motionY -= 0.0007D;
                break;
            case LAND:
                kept = Math.min(slipperiness, ConfigBlocksItems.newBoatMaxLandSpeed);
                motionY -= GRAVITY;
                break;
            case AIR:
                motionY -= GRAVITY;
                break;
        }
        motionX *= kept;
        motionZ *= kept;
        turnSpeed *= kept;
    }

    private void fallInWater(double shareUnderWater) {
        motionY = (motionY - GRAVITY + GRAVITY * shareUnderWater / FLOATING_SHARE) * 0.75D;
    }

    private void steer() {
        double push = 0D;
        if (riddenByEntity instanceof EntityPlayer) {
            float ahead = ((EntityPlayer) riddenByEntity).moveForward;
            float left = ((EntityPlayer) riddenByEntity).moveStrafing;
            turnSpeed -= Math.signum(left);
            if (ahead != 0F) {
                push = ahead > 0F ? 0.04D : -0.005D;
            } else if (left != 0F) {
                push = 0.005D;
            }
        }
        rotationYaw += turnSpeed;
        double yaw = Math.toRadians(rotationYaw);
        motionX -= Math.sin(yaw) * push * ConfigBlocksItems.newBoatSpeed;
        motionZ += Math.cos(yaw) * push * ConfigBlocksItems.newBoatSpeed;
    }

    private void clearSnowAndLilyPads() {
        AxisAlignedBB area = boundingBox.addCoord(motionX, motionY, motionZ)
            .expand(0.2D, 0.2D, 0.2D);
        for (int x = MathHelper.floor_double(area.minX); x < area.maxX; x++) {
            for (int y = MathHelper.floor_double(area.minY); y < area.maxY; y++) {
                for (int z = MathHelper.floor_double(area.minZ); z < area.maxZ; z++) {
                    Block block = worldObj.getBlock(x, y, z);
                    if (block == Blocks.snow_layer) {
                        worldObj.setBlockToAir(x, y, z);
                    } else if (isLilyPad(block)) {
                        worldObj.func_147480_a(x, y, z, true); // breaks it
                    }
                }
            }
        }
    }

    private boolean breaksFromFall(boolean wasFalling) {
        float limit = ConfigTweaks.newBoatsFallBreakDistance;
        if (limit > 0F && wasFalling && place == Place.LAND && fallStart - posY > limit) {
            return true;
        }
        fallStart = place == Place.AIR && wasFalling ? Math.max(fallStart, posY) : posY;
        return false;
    }

    /** No fall hurts the riders, and the boat only in {@link #breaksFromFall}. */
    @Override
    protected void fall(float distance) {}

    // Paddles

    private void updatePaddles() {
        if (!worldObj.isRemote || isMovedHere()) {
            int moving = 0;
            if (riddenByEntity instanceof EntityPlayer) {
                float ahead = ((EntityPlayer) riddenByEntity).moveForward;
                float left = ((EntityPlayer) riddenByEntity).moveStrafing;
                moving = (ahead > 0F || left < 0F ? 1 : 0) | (ahead > 0F || left > 0F ? 2 : 0);
            }
            dataWatcher.updateObject(WATCHER_PADDLES, (byte) moving);
        }

        int moving = dataWatcher.getWatchableObjectByte(WATCHER_PADDLES);
        for (int side = 0; side < 2; side++) {
            strokeTicks[side] = (moving >> side & 1) == 1 ? strokeTicks[side] + 1 : 0;
            if (!worldObj.isRemote && strokeTicks[side] % STROKE_TICKS == SOUND_TICK && place != Place.AIR) {
                double yaw = Math.toRadians(rotationYaw);
                int right = side * 2 - 1;
                worldObj.playSoundEffect(
                    posX - Math.cos(yaw) * right,
                    posY,
                    posZ - Math.sin(yaw) * right,
                    Reference.MCAssetVer + ":entity.boat.paddle_" + (place == Place.LAND ? "land" : "water"),
                    1F,
                    0.8F + rand.nextFloat() * 0.4F);
            }
        }
    }

    /**
     * How far the paddle is in its stroke, as an angle, 0 when it is still.
     *
     * @param side 0 for the left paddle, 1 for the right one
     */
    public float getRowingTime(int side, float partialTicks) {
        return strokeTicks[side] == 0 ? 0F
            : (strokeTicks[side] - 1 + partialTicks) * 2F * (float) Math.PI / STROKE_TICKS;
    }

    // Riders

    protected boolean hasSecondSeat() {
        return ConfigBlocksItems.newBoatPassengerSeat;
    }

    public EntityNewBoatSeat getSeat() {
        return seat != null && !seat.isDead ? seat : null;
    }

    public void setSeat(EntityNewBoatSeat newSeat) {
        seat = newSeat;
    }

    /** Who sits in the boat, the driver first. */
    public List<EntityLivingBase> getPassengers() {
        List<EntityLivingBase> riders = new ArrayList<>(2);
        if (riddenByEntity instanceof EntityLivingBase) {
            riders.add((EntityLivingBase) riddenByEntity);
        }
        if (getSeat() != null && seat.riddenByEntity instanceof EntityLivingBase) {
            riders.add((EntityLivingBase) seat.riddenByEntity);
        }
        return riders;
    }

    public Entity getControllingPassenger() {
        return riddenByEntity;
    }

    private boolean isAboard(Entity entity) {
        return entity.ridingEntity != null && (entity.ridingEntity == this || entity.ridingEntity == seat);
    }

    /** Puts someone at the oars. */
    public void sitEntity(Entity entity) {
        entity.mountEntity(this);
    }

    /** Lets someone in if there is room. A player takes the oars from a mob. */
    public boolean addToBoat(Entity entity) {
        boolean secondFree = getSeat() != null && seat.riddenByEntity == null;
        if (underWaterTicks >= MAX_UNDER_WATER_TICKS || isAboard(entity) || riddenByEntity != null && !secondFree) {
            return false;
        }
        entity.rotationYaw = rotationYaw; // players are sent this when they mount
        if (riddenByEntity == null) {
            sitEntity(entity);
        } else if (entity instanceof EntityPlayer && !(riddenByEntity instanceof EntityPlayer)) {
            seat.sitEntity(riddenByEntity);
            sitEntity(entity);
        } else {
            seat.sitEntity(entity);
        }
        return true;
    }

    @Override
    public boolean interactFirst(EntityPlayer player) {
        if (player.isSneaking()) {
            return false;
        }
        if (!worldObj.isRemote) {
            addToBoat(player);
        }
        return true;
    }

    private void updateRiders() {
        // A rider in the next chunk can be unloaded without the boat
        if (riddenByEntity != null && worldObj.getEntityByID(riddenByEntity.getEntityId()) != riddenByEntity) {
            riddenByEntity = null;
        }
        // The seat of a boat that was just loaded finds it in the first tick
        if (getSeat() == null && hasSecondSeat() && ticksExisted > 1) {
            seat = new EntityNewBoatSeat(worldObj, this);
            seat.copyLocationAndAnglesFrom(this);
            worldObj.spawnEntityInWorld(seat);
        }
        if (riddenByEntity == null && getSeat() != null && seat.riddenByEntity != null) {
            sitEntity(seat.riddenByEntity);
        }

        underWaterTicks = isUnderWater() ? underWaterTicks + 1 : 0;
        if (underWaterTicks >= MAX_UNDER_WATER_TICKS) {
            throwRidersOut();
        }
    }

    private void throwRidersOut() {
        for (EntityLivingBase rider : getPassengers()) {
            rider.mountEntity(null);
        }
    }

    /** Players look where they want, so they get the boat's turn on top. Mobs simply look where it goes. */
    private void turnRiders() {
        if (!ConfigTweaks.stopBoatRotationLock) {
            for (EntityLivingBase rider : getPassengers()) {
                if (looksAroundHere(rider)) {
                    rider.rotationYaw += rotationYaw - prevRotationYaw;
                }
            }
        }
        if (getSeat() != null) {
            seat.updateRiderPosition();
        }
    }

    /** False for mobs, and on a client for all players but its own. */
    private static boolean looksAroundHere(Entity rider) {
        return rider instanceof EntityPlayer && ((EntityPlayer) rider).isClientWorld();
    }

    /** From the bottom of the boat to where riders sit, players then add -0.5 on their own. */
    @Override
    public double getMountedYOffset() {
        return isRaft() ? 0.4D : 0.09D;
    }

    /** How far in front of the middle someone sits who is alone in the boat. */
    protected float getSingleSeatOffset() {
        return 0F;
    }

    @Override
    public void updateRiderPosition() {
        if (riddenByEntity != null) {
            updatePassenger(riddenByEntity);
        }
    }

    /** Puts a rider in their place and turns them with the boat. */
    public void updatePassenger(Entity rider) {
        boolean isAlone = getPassengers().size() < 2;
        boolean sitsSideways = !isAlone && rider instanceof EntityAnimal;
        float forward = isAlone ? getSingleSeatOffset() : rider == riddenByEntity ? 0.2F : -0.6F;
        if (sitsSideways) {
            forward += 0.2F;
        }

        double yaw = Math.toRadians(rotationYaw);
        double up = getMountedYOffset() + rider.getYOffset();
        rider.setPosition(posX - Math.sin(yaw) * forward, posY + up, posZ + Math.cos(yaw) * forward);
        // The seat can tick before or after the boat, so say where the rider was before this tick
        yaw = Math.toRadians(prevRotationYaw);
        rider.lastTickPosX = rider.prevPosX = prevPosX - Math.sin(yaw) * forward;
        rider.lastTickPosY = rider.prevPosY = prevPosY + up;
        rider.lastTickPosZ = rider.prevPosZ = prevPosZ + Math.cos(yaw) * forward;

        if (ConfigTweaks.stopBoatRotationLock) {
            return;
        }
        if (rider instanceof EntityPlayer) {
            if (looksAroundHere(rider)) {
                rider.prevRotationYaw = rider.rotationYaw - (rotationYaw - prevRotationYaw);
            }
            limitPassengerYaw(rider);
        } else {
            float side = !sitsSideways ? 0F : rider.getEntityId() % 2 == 0 ? 90F : -90F;
            rider.prevRotationYaw = prevRotationYaw + side;
            rider.rotationYaw = rotationYaw + side;
            turnHeadAndBody(rider, side);
        }
    }

    /** Keeps the view of a player within reach of the boat's front. Also called after each mouse movement. */
    public void limitPassengerYaw(Entity rider) {
        if (!ConfigTweaks.stopBoatRotationLock) {
            rider.prevRotationYaw = limitYaw(rider.prevRotationYaw, prevRotationYaw);
            rider.rotationYaw = limitYaw(rider.rotationYaw, rotationYaw);
            turnHeadAndBody(rider, 0F);
        }
    }

    private static float limitYaw(float yaw, float front) {
        float side = MathHelper.wrapAngleTo180_float(yaw - front);
        return yaw - side + MathHelper.clamp_float(side, -MAX_VIEW_ANGLE, MAX_VIEW_ANGLE);
    }

    /** The head follows the view, the body the boat. */
    private void turnHeadAndBody(Entity rider, float side) {
        if (rider instanceof EntityLivingBase) {
            EntityLivingBase living = (EntityLivingBase) rider;
            living.prevRotationYawHead = living.prevRotationYaw;
            living.rotationYawHead = living.rotationYaw;
            living.prevRenderYawOffset = prevRotationYaw + side;
            living.renderYawOffset = rotationYaw + side;
        }
    }

    // Touching other entities

    @Override
    public boolean canBeCollidedWith() {
        return !isDead;
    }

    @Override
    public boolean canBePushed() {
        return !isDead;
    }

    @Override
    protected boolean canTriggerWalking() {
        return false;
    }

    /** Others are stopped by the boat. */
    @Override
    public AxisAlignedBB getBoundingBox() {
        return boundingBox;
    }

    /** The boat is stopped by others. */
    @Override
    public AxisAlignedBB getCollisionBox(Entity other) {
        return other.canBePushed() && !isAboard(other) ? other.boundingBox : null;
    }

    /** Mobs call this too when they touch the boat. They get in if they can, all others push it. */
    @Override
    public void applyEntityCollision(Entity other) {
        double highest = other instanceof EntityNewBoat ? boundingBox.maxY : boundingBox.minY;
        if (!takeIn(other) && !isAboard(other) && other.boundingBox.minY <= highest) {
            super.applyEntityCollision(other);
        }
    }

    private void touchNearbyEntities() {
        for (Entity other : worldObj.getEntitiesWithinAABBExcludingEntity(this, boundingBox.expand(0.2D, 0D, 0.2D))) {
            if (other.canBePushed()) {
                applyEntityCollision(other);
            } else {
                takeIn(other); // bats
            }
        }
    }

    private boolean takeIn(Entity mob) {
        return !worldObj.isRemote && !(riddenByEntity instanceof EntityPlayer) && canGetIn(mob) && addToBoat(mob);
    }

    private boolean canGetIn(Entity mob) {
        return mob instanceof EntityLivingBase && !(mob instanceof EntityPlayer)
            && !(mob instanceof EntityWaterMob)
            && mob.isEntityAlive()
            && mob.ridingEntity == null
            && mob.width < width
            && isInList(mob) == ConfigBlocksItems.newBoatEntityBlacklistAsWhitelist;
    }

    private static boolean isInList(Entity mob) {
        String name = EntityList.getEntityString(mob);
        String className = mob.getClass()
            .getName();
        for (String entry : ConfigBlocksItems.newBoatEntityBlacklist) {
            if (entry.startsWith(CLASS_PREFIX) ? className.contains(entry.substring(CLASS_PREFIX.length()))
                : entry.equals(name)) {
                return true;
            }
        }
        return false;
    }

    // Damage

    /** The damage of the last hits, it goes down by 1 per tick. */
    public float getDamage() {
        return dataWatcher.getWatchableObjectFloat(WATCHER_DAMAGE);
    }

    /** Counts down while the boat rocks after a hit. */
    public int getHitTicks() {
        return dataWatcher.getWatchableObjectInt(WATCHER_HIT_TICKS);
    }

    /** 1 or -1, changes with every hit. */
    public int getRockDirection() {
        return dataWatcher.getWatchableObjectInt(WATCHER_ROCK_DIRECTION);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean isRidersShot = source instanceof EntityDamageSourceIndirect && source.getEntity() != null
            && isAboard(source.getEntity());
        if (isDead || isEntityInvulnerable() || isRidersShot) {
            return false;
        }
        if (worldObj.isRemote) {
            return true;
        }

        float damage = getDamage() + amount * 10F;
        dataWatcher.updateObject(WATCHER_DAMAGE, damage);
        dataWatcher.updateObject(WATCHER_HIT_TICKS, HIT_TICKS);
        dataWatcher.updateObject(WATCHER_ROCK_DIRECTION, -getRockDirection());

        boolean isCreative = source.getEntity() instanceof EntityPlayer
            && ((EntityPlayer) source.getEntity()).capabilities.isCreativeMode;
        if (isCreative || damage > MAX_DAMAGE) {
            if (isCreative) {
                setDead();
            } else {
                breakBoat();
            }
        }
        return true;
    }

    private void breakBoat() {
        if (worldObj.getGameRules()
            .getGameRuleBooleanValue("doMobLoot")) {
            dropBoat();
        }
        setDead();
    }

    protected void dropBoat() {
        entityDropItem(getBoatStack(false), 0F);
    }

    protected ItemStack getBoatStack(boolean withChest) {
        String type = getBoatType();
        ItemStack stack = !withChest && ConfigBlocksItems.replaceOldBoats && type.equals(OAK)
            ? new ItemStack(Items.boat)
            : ItemNewBoat.BOAT_INFO.get(withChest ? type + "_chest" : type)
                .getBoatItem();
        if (boatName != null) {
            stack.setStackDisplayName(boatName);
        }
        return stack;
    }

    /** Riders sit lower than the boat's bottom, so lift them out first or they end up in the ground. */
    @Override
    public void setDead() {
        if (!worldObj.isRemote && !isDead) {
            throwRidersOut();
        }
        super.setDead();
    }

    // Saving

    /**
     * Vanilla saves a ridden entity as part of its rider. That only works if both are saved together: a mob in the next
     * chunk can be saved or unloaded without the boat, which would then be lost or doubled.
     */
    private boolean isSavedWithRider() {
        Entity rider = riddenByEntity;
        return isRealPlayer(rider) || rider != null && !rider.isDead
            && !(rider instanceof EntityPlayer)
            && rider.chunkCoordX == chunkCoordX
            && rider.chunkCoordZ == chunkCoordZ;
    }

    /** Called for the rider. */
    @Override
    public boolean writeMountToNBT(NBTTagCompound nbt) {
        return isSavedWithRider() && super.writeMountToNBT(nbt);
    }

    /** Called for the chunk. */
    @Override
    public boolean writeToNBTOptional(NBTTagCompound nbt) {
        if (!isSavedWithRider()) {
            return super.writeMountToNBT(nbt);
        }
        // Otherwise a chunk with nothing but this boat is not saved again once the player has left it
        worldObj.getChunkFromChunkCoords(chunkCoordX, chunkCoordZ).hasEntities = true;
        return false;
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound nbt) {
        String[] type = getBoatType().split(":");
        nbt.setString("Domain", type[0]);
        nbt.setString("Type", type[1]);
        if (boatName != null) {
            nbt.setString("CustomName", boatName);
        }
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound nbt) {
        // EFR up to 2.5.1 saved no domain
        String domain = nbt.hasKey("Domain") ? nbt.getString("Domain") : "minecraft";
        setBoatType(domain, nbt.getString("Type"));
        if (nbt.hasKey("CustomName")) {
            boatName = nbt.getString("CustomName");
        }
    }

    // For other mods

    /** @deprecated boats go by domain and wood now, see {@link #setBoatType(String, String)} */
    @Deprecated
    public enum Type {

        OAK,
        SPRUCE,
        BIRCH,
        JUNGLE,
        ACACIA,
        DARK_OAK;

        public String getName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    @Deprecated
    public void setBoatType(Type type) {
        setBoatType("minecraft", type.getName());
    }

    @Deprecated
    public Item getItemBoat() {
        return getBoatStack(false).getItem();
    }
}
