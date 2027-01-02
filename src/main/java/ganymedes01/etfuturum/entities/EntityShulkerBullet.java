package ganymedes01.etfuturum.entities;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.Facing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.client.particle.CustomParticles;
import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.lib.Reference;
import ganymedes01.etfuturum.potion.ModPotions;

/**
 * Flies to its target along one axis at a time, and straight at it when it is close. All of this happens on the server,
 * the client only moves it on between updates. What counts as its place is always its position, so its lowest point.
 */
public class EntityShulkerBullet extends Entity {

    private static final double START_SPEED = 0.15D;
    private static final int STRAIGHT = 6;

    private EntityLivingBase owner;
    private EntityLivingBase target;
    /** What a loaded bullet knows about its owner and target until it has found them. */
    private NBTTagCompound savedOwner, savedTarget;

    /** The side it flies to, numbered like the faces of the shulker, so way / 2 is the axis. Or STRAIGHT. */
    private int way;
    private int ticksToTurn;
    /** The speed it is heading for. */
    private double wantedX, wantedY, wantedZ;

    public EntityShulkerBullet(World world) {
        super(world);
        setSize(0.3125F, 0.3125F);
        noClip = true;
        isImmuneToFire = true;
    }

    public EntityShulkerBullet(World world, EntityShulker owner, EntityLivingBase target) {
        this(world);
        this.owner = owner;
        this.target = target;
        way = owner.getAttachmentFacing(); // so the first way it takes is along another axis
        setPosition(owner.posX, owner.posY + 0.5D - height / 2D, owner.posZ);
        turn();
    }

    @Override
    protected void entityInit() {}

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        NBTTagCompound ownerTag = owner == null ? savedOwner : describe(owner);
        if (ownerTag != null) {
            tag.setTag("Owner", ownerTag);
        }
        NBTTagCompound targetTag = target == null ? savedTarget : describe(target);
        if (targetTag != null) {
            tag.setTag("Target", targetTag);
        }
        if (way != STRAIGHT) {
            tag.setInteger("Dir", way);
        }
        tag.setInteger("Steps", ticksToTurn);
        tag.setDouble("TXD", wantedX);
        tag.setDouble("TYD", wantedY);
        tag.setDouble("TZD", wantedZ);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        savedOwner = tag.hasKey("Owner") ? tag.getCompoundTag("Owner") : null;
        savedTarget = tag.hasKey("Target") ? tag.getCompoundTag("Target") : null;
        way = tag.hasKey("Dir") ? MathHelper.clamp_int(tag.getInteger("Dir"), 0, 5) : STRAIGHT;
        ticksToTurn = tag.getInteger("Steps");
        wantedX = tag.getDouble("TXD");
        wantedY = tag.getDouble("TYD");
        wantedZ = tag.getDouble("TZD");
    }

    private static NBTTagCompound describe(EntityLivingBase entity) {
        NBTTagCompound tag = Utils.createUUIDTag(entity.getUniqueID());
        tag.setInteger("X", MathHelper.floor_double(entity.posX));
        tag.setInteger("Y", MathHelper.floor_double(entity.posY));
        tag.setInteger("Z", MathHelper.floor_double(entity.posZ));
        return tag;
    }

    /** Looks for a saved owner or target around the block it was in. */
    private EntityLivingBase find(NBTTagCompound tag) {
        UUID id = Utils.getUUIDFromTag(tag);
        int x = tag.getInteger("X");
        int y = tag.getInteger("Y");
        int z = tag.getInteger("Z");
        List<EntityLivingBase> entities = worldObj.getEntitiesWithinAABB(
            EntityLivingBase.class,
            AxisAlignedBB.getBoundingBox(x - 2, y - 2, z - 2, x + 3, y + 3, z + 3));
        for (EntityLivingBase entity : entities) {
            if (id.equals(entity.getUniqueID())) return entity;
        }
        return null;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote) {
            setPosition(posX + motionX, posY + motionY, posZ + motionZ);
            spawnTrail();
            return;
        }
        if (worldObj.difficultySetting == EnumDifficulty.PEACEFUL) {
            setDead();
            return;
        }
        if (savedOwner != null) {
            owner = find(savedOwner);
            savedOwner = null;
        }
        if (savedTarget != null) {
            target = find(savedTarget);
            savedTarget = null;
        }

        if (target == null || EntityShulker.isGone(target, worldObj)) {
            motionY -= 0.04D;
        } else {
            steer();
        }
        move();
    }

    @SideOnly(Side.CLIENT)
    private void spawnTrail() {
        CustomParticles.spawnEndRodParticle(worldObj, posX, posY + 0.15D, posZ);
    }

    private Vec3 getPlace() {
        return Vec3.createVectorHelper(posX, posY, posZ);
    }

    private Vec3 getTargetCenter() {
        return Vec3
            .createVectorHelper(target.posX, (target.boundingBox.minY + target.boundingBox.maxY) / 2D, target.posZ);
    }

    private void steer() {
        ticksToTurn--;
        boolean canGoOn = way == STRAIGHT || isFree(way) && blocksToTarget(way) != 0;
        if (ticksToTurn <= 0 || !canGoOn) {
            turn();
        } else {
            double speed = Math.sqrt(wantedX * wantedX + wantedY * wantedY + wantedZ * wantedZ);
            double growth = Math.min(1.025D, 1D / speed); // at most 1 block per tick
            wantedX *= growth;
            wantedY *= growth;
            wantedZ *= growth;
        }
        motionX += (wantedX - motionX) * 0.2D;
        motionY += (wantedY - motionY) * 0.2D;
        motionZ += (wantedZ - motionZ) * 0.2D;
    }

    /** Starts straight at the target when that is close, else along another axis than before. */
    private void turn() {
        ticksToTurn = 10 * (1 + rand.nextInt(5));
        Vec3 path = getPlace().subtract(getTargetCenter()); // despite its name, from the first to the second
        if (path.lengthVector() < 2D) {
            way = STRAIGHT;
            path = path.normalize();
            setWanted(path.xCoord, path.yCoord, path.zCoord);
        } else {
            way = chooseWay();
            setWanted(Facing.offsetsXForSide[way], Facing.offsetsYForSide[way], Facing.offsetsZForSide[way]);
        }
    }

    private void setWanted(double directionX, double directionY, double directionZ) {
        wantedX = directionX * START_SPEED;
        wantedY = directionY * START_SPEED;
        wantedZ = directionZ * START_SPEED;
    }

    /** A free way that brings it closer, else a free one, else any. */
    private int chooseWay() {
        List<Integer> closerWays = new ArrayList<>();
        List<Integer> freeWays = new ArrayList<>();
        List<Integer> allWays = new ArrayList<>();
        for (int side = 0; side < 6; side++) {
            if (side / 2 == way / 2) continue;
            allWays.add(side);
            if (isFree(side)) {
                freeWays.add(side);
                if (blocksToTarget(side) > 0) {
                    closerWays.add(side);
                }
            }
        }
        return Utils.getRandom(!closerWays.isEmpty() ? closerWays : !freeWays.isEmpty() ? freeWays : allWays, rand);
    }

    /** Whether the next block that way is not solid. */
    private boolean isFree(int side) {
        int x = MathHelper.floor_double(posX) + Facing.offsetsXForSide[side];
        int y = MathHelper.floor_double(posY) + Facing.offsetsYForSide[side];
        int z = MathHelper.floor_double(posZ) + Facing.offsetsZForSide[side];
        return worldObj.getBlock(x, y, z)
            .getCollisionBoundingBoxFromPool(worldObj, x, y, z) == null;
    }

    /** How many blocks it has to go that way to be level with the target. Less than 0 if that is behind it. */
    private int blocksToTarget(int side) {
        Vec3 to = getTargetCenter();
        return Facing.offsetsXForSide[side] * (MathHelper.floor_double(to.xCoord) - MathHelper.floor_double(posX))
            + Facing.offsetsYForSide[side] * (MathHelper.floor_double(to.yCoord) - MathHelper.floor_double(posY))
            + Facing.offsetsZForSide[side] * (MathHelper.floor_double(to.zCoord) - MathHelper.floor_double(posZ));
    }

    /** Moves on by one tick, unless something is in the way. */
    private void move() {
        Vec3 from = getPlace();
        MovingObjectPosition block = worldObj
            .func_147447_a(getPlace(), from.addVector(motionX, motionY, motionZ), false, true, false);
        Vec3 path = block == null ? Vec3.createVectorHelper(motionX, motionY, motionZ) : from.subtract(block.hitVec);

        Entity hit = null;
        List<Entity> entities = worldObj
            .getEntitiesWithinAABBExcludingEntity(this, boundingBox.addCoord(path.xCoord, path.yCoord, path.zCoord));
        for (Entity entity : entities) {
            if (canHit(entity) && (hit == null || getDistanceSqToEntity(entity) < getDistanceSqToEntity(hit))) {
                hit = entity;
            }
        }

        if (hit != null) {
            hitEntity(hit);
        } else if (block != null) {
            spawnParticles("largeexplode", 2);
            playSound(Reference.MCAssetVer + ":entity.shulker_bullet.hit", 1F, 1F);
            setDead();
        } else {
            setPosition(posX + motionX, posY + motionY, posZ + motionZ);
        }
    }

    private boolean canHit(Entity entity) {
        if (!entity.canBeCollidedWith()) return false;
        // At first it is still inside of its shooter, which may sit in a boat or minecart
        return ticksExisted > 30 || entity != owner && entity instanceof EntityLivingBase;
    }

    private void hitEntity(Entity entity) {
        DamageSource source = new EntityDamageSourceIndirect("mob", this, owner).setProjectile();
        if (entity.attackEntityFrom(source, 4F) && entity instanceof EntityLivingBase living) {
            living.addPotionEffect(new PotionEffect(ModPotions.levitation.id, 200));
        }
        setDead();
    }

    private void spawnParticles(String name, int count) {
        ((WorldServer) worldObj).func_147487_a(name, posX, posY + height / 2D, posZ, count, 0.2D, 0.2D, 0.2D, 0D);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!worldObj.isRemote && !isDead) {
            spawnParticles("crit", 15);
            playSound(Reference.MCAssetVer + ":entity.shulker_bullet.hurt", 1F, 1F);
            setDead();
        }
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean isBurning() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int steps) {
        setPosition(x, y, z); // vanilla would lift it out of the shulker
    }

    @Override
    public float getBrightness(float partialTicks) {
        return 1F;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getBrightnessForRender(float partialTicks) {
        return 0xF000F0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean isInRangeToRenderDist(double distance) {
        return distance < 128D * 128D;
    }
}
