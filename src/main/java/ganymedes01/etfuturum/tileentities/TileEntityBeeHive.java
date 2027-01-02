package ganymedes01.etfuturum.tileentities;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.oredict.OreDictionary;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

import ganymedes01.etfuturum.api.mappings.RegistryMapping;
import ganymedes01.etfuturum.blocks.BlockBeeHive;
import ganymedes01.etfuturum.compat.ExternalContent;
import ganymedes01.etfuturum.entities.EntityBee;
import ganymedes01.etfuturum.lib.Reference;

public class TileEntityBeeHive extends TileEntity {

    public static final int MAX_HONEY = 5;
    private static final int MAX_BEES = 3;
    private static final int SMOKE_RANGE = 5;

    private static final Set<RegistryMapping<Block>> SMOKE_BLOCKS = new HashSet<>();

    static {
        addSmokeBlock(ExternalContent.Blocks.CFB_CAMPFIRE.get());
        addSmokeBlock(ExternalContent.Blocks.CFB_SOUL_CAMPFIRE.get());
        addSmokeBlock(ExternalContent.Blocks.CFB_FOXFIRE_CAMPFIRE.get());
        addSmokeBlock(ExternalContent.Blocks.CFB_SHADOW_CAMPFIRE.get());
        addSmokeBlock(ExternalContent.Blocks.BAMBOO_CAMPFIRE.get());
        addSmokeBlock(ExternalContent.Blocks.ECRU_LEAVES_FIRE.get());
        addSmokeBlock(ExternalContent.Blocks.THAUMCRAFT_AIRY.get(), 1); // nitor
    }

    /** A bee in the hive. */
    private static class Guest {

        /** What tells where a saved bee was and what happened to it there. It comes out as a new entity. */
        private static final String[] LEFT_OUTSIDE = { "UUIDMost", "UUIDLeast", "Pos", "Motion", "Rotation",
            "FallDistance", "Fire", "Riding", "Leashed", "Leash" };

        final NBTTagCompound data;
        final int stay;
        int ticks;

        Guest(NBTTagCompound data, int ticks, int stay) {
            this.data = (NBTTagCompound) data.copy();
            for (String name : LEFT_OUTSIDE) {
                this.data.removeTag(name);
            }
            this.ticks = ticks;
            this.stay = stay;
        }
    }

    private final List<Guest> bees = new ArrayList<>();
    private BlockPos flower;
    private int honey;

    public static void addSmokeBlock(Block block) {
        addSmokeBlock(block, OreDictionary.WILDCARD_VALUE);
    }

    public static void addSmokeBlock(Block block, int meta) {
        if (block != null) {
            SMOKE_BLOCKS.add(new RegistryMapping<>(block, meta));
        }
    }

    public int maxHiveSize() {
        return MAX_BEES;
    }

    public boolean hasNoBees() {
        return bees.isEmpty();
    }

    public boolean isFullOfBees() {
        return bees.size() >= MAX_BEES;
    }

    public int getBeeCount() {
        return bees.size();
    }

    public int getHoneyLevel() {
        return honey;
    }

    public void setHoneyLevel(int level) {
        honey = MathHelper.clamp_int(level, 0, MAX_HONEY);
        BlockBeeHive.showHoney(worldObj, xCoord, yCoord, zCoord, honey == MAX_HONEY);
        markDirty(); // tells comparators, too
    }

    // Going in and out

    @Override
    public void updateEntity() {
        if (bees.isEmpty()) {
            return;
        }
        if (worldObj.getTotalWorldTime() % 20 == 0 && isNearFire()) {
            letAllOut();
            return;
        }
        Guest leaving = null;
        for (Guest bee : bees) {
            if (++bee.ticks > bee.stay) {
                leaving = bee;
            }
        }
        if (leaving != null && !isNightOrRain(worldObj) && isFrontFree()) {
            bees.remove(leaving);
            boolean hasNectar = leaving.data.getBoolean("HasNectar");
            if (letOut(leaving, hasNectar) == null) {
                bees.add(leaving);
            } else if (hasNectar) {
                setHoneyLevel(honey + (worldObj.rand.nextInt(100) == 0 ? 2 : 1));
            }
            beesChanged();
        }
        if (worldObj.rand.nextFloat() < 0.005F) {
            playSound("work");
        }
    }

    /**
     * Takes a bee out of the world and into the hive, if there is room.
     *
     * @param ticks how long it has been inside already
     */
    public void tryEnterHive(EntityBee bee, boolean hasNectar, int ticks) {
        if (isFullOfBees() || !bee.isEntityAlive()) {
            return;
        }
        bee.mountEntity(null);
        if (bee.riddenByEntity != null) {
            bee.riddenByEntity.mountEntity(null);
        }
        boolean freeLead = bee.getLeashedToEntity() instanceof EntityPlayer player
            && player.capabilities.isCreativeMode;
        bee.clearLeashed(true, !freeLead);
        NBTTagCompound data = new NBTTagCompound();
        if (!bee.writeToNBTOptional(data)) {
            return;
        }
        if (bee.getFlower() != null && (flower == null || worldObj.rand.nextBoolean())) {
            flower = bee.getFlower();
        }
        bees.add(new Guest(data, ticks, hasNectar ? 2400 : 600));
        beesChanged();
        if (bee.addedToChunk) { // not for the first bees of a new nest
            playSound("enter");
        }
        bee.setDead();
    }

    /** Lets all bees out at once, even at night or with something in front of the hive. */
    public List<EntityBee> letAllOut() {
        List<Guest> leaving = new ArrayList<>(bees);
        bees.clear();
        beesChanged();
        List<EntityBee> out = new ArrayList<>();
        for (Guest guest : leaving) {
            EntityBee bee = letOut(guest, false);
            if (bee != null) {
                out.add(bee);
            } else {
                bees.add(guest);
            }
        }
        return out;
    }

    /** Lets all bees out because of a player. Without smoke below the hive they attack. */
    public void letAllOut(EntityPlayer player) {
        boolean smoked = isSmoked();
        if (!smoked && !bees.isEmpty()) {
            angerBeesAround(worldObj, xCoord, yCoord, zCoord);
        }
        for (EntityBee bee : letAllOut()) {
            if (smoked) {
                bee.setCannotEnterHiveTicks(400);
            } else if (bee.getDistanceToEntity(player) <= 4) {
                bee.attack(player);
            }
        }
    }

    /** Null if something kept the bee from getting into the world. */
    private EntityBee letOut(Guest guest, boolean leavesNectar) {
        NBTTagCompound data = (NBTTagCompound) guest.data.copy();
        data.setInteger("InLove", Math.max(0, data.getInteger("InLove") - guest.ticks));
        EntityBee bee = new EntityBee(worldObj);
        bee.readFromNBT(data);
        bee.dimension = worldObj.provider.dimensionId;
        int age = bee.getGrowingAge();
        bee.setGrowingAge(age < 0 ? Math.min(0, age + guest.ticks) : Math.max(0, age - guest.ticks));
        boolean brings = worldObj.rand.nextInt(10) != 0;
        bee.leaveHive(new BlockPos(xCoord, yCoord, zCoord), brings ? flower : null, leavesNectar);

        ForgeDirection front = BlockBeeHive.getFront(getBlockMetadata());
        double distance = isFrontFree() ? 0.55D + bee.width / 2 : 0;
        float yaw = (float) Math.toDegrees(Math.atan2(-front.offsetX, front.offsetZ));
        bee.setLocationAndAngles(
            xCoord + 0.5D + front.offsetX * distance,
            yCoord + 0.5D - bee.height / 2,
            zCoord + 0.5D + front.offsetZ * distance,
            yaw,
            0);
        if (!worldObj.spawnEntityInWorld(bee)) {
            return null;
        }
        playSound("exit");
        return bee;
    }

    private boolean isFrontFree() {
        ForgeDirection front = BlockBeeHive.getFront(getBlockMetadata());
        int x = xCoord + front.offsetX;
        int z = zCoord + front.offsetZ;
        if (!worldObj.blockExists(x, yCoord, z)) {
            return false;
        }
        Block block = worldObj.getBlock(x, yCoord, z);
        return !block.getMaterial()
            .isLiquid() && block.getCollisionBoundingBoxFromPool(worldObj, x, yCoord, z) == null;
    }

    /** Unlike markDirty this doesn't look at the blocks around, which may not be there yet in a new chunk. */
    private void beesChanged() {
        worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
    }

    private void playSound(String name) {
        worldObj.playSoundEffect(
            xCoord + 0.5D,
            yCoord + 0.5D,
            zCoord + 0.5D,
            Reference.MCAssetVer + ":block.beehive." + name,
            1,
            1);
    }

    /** Makes all bees around a hive attack a random player there. */
    public static void angerBeesAround(World world, int x, int y, int z) {
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1)
            .expand(8, 6, 8);
        List<EntityPlayer> players = world.getEntitiesWithinAABB(EntityPlayer.class, area);
        if (players.isEmpty()) {
            return;
        }
        for (EntityBee bee : world.getEntitiesWithinAABB(EntityBee.class, area)) {
            if (bee.getAttackTarget() == null) {
                bee.attack(players.get(world.rand.nextInt(players.size())));
            }
        }
    }

    // What is around the hive

    public static boolean isNightOrRain(World world) {
        return !world.provider.hasNoSky && (!world.isDaytime() || world.isRaining());
    }

    public boolean isNearFire() {
        if (!worldObj.checkChunksExist(xCoord - 1, yCoord, zCoord - 1, xCoord + 1, yCoord, zCoord + 1)) {
            return false;
        }
        for (int x = xCoord - 1; x <= xCoord + 1; x++) {
            for (int y = yCoord - 1; y <= yCoord + 1; y++) {
                for (int z = zCoord - 1; z <= zCoord + 1; z++) {
                    if (worldObj.getBlock(x, y, z)
                        .getMaterial() == Material.fire) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public boolean isSmoked() {
        return isLitCampfireBelow(worldObj, xCoord, yCoord, zCoord, SMOKE_RANGE);
    }

    /**
     * Whether smoke gets up to here.
     *
     * @param spacing how many blocks below the fire can be, one more if something lies right on top of it
     */
    public static boolean isLitCampfireBelow(World world, int x, int y, int z, int spacing) {
        for (int below = y - 1; below >= y - spacing; below--) {
            if (isSmokeBlock(world, x, below, z)) {
                return true;
            }
            if (blocksSmoke(world, x, below, z)) {
                return isSmokeBlock(world, x, below - 1, z);
            }
        }
        return false;
    }

    private static boolean isSmokeBlock(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        if (SMOKE_BLOCKS.isEmpty()) {
            return block.getMaterial() == Material.fire;
        }
        return SMOKE_BLOCKS.contains(new RegistryMapping<>(block, world.getBlockMetadata(x, y, z)));
    }

    /** Smoke rises in the middle of a block. The box starts a bit lower, because a carpet has no height. */
    private static boolean blocksSmoke(World world, int x, int y, int z) {
        AxisAlignedBB smoke = AxisAlignedBB
            .getBoundingBox(x + 0.375D, y - 0.1D, z + 0.375D, x + 0.625D, y + 1, z + 0.625D);
        List<AxisAlignedBB> boxes = new ArrayList<>();
        world.getBlock(x, y, z)
            .addCollisionBoxesToList(world, x, y, z, smoke, boxes, null);
        return !boxes.isEmpty();
    }

    // Saving

    /** Puts everything that is in the hive into an item. */
    public ItemStack takeAsItem() {
        ItemStack stack = new ItemStack(getBlockType());
        NBTTagCompound tag = new NBTTagCompound();
        if (!bees.isEmpty()) {
            tag.setTag("Bees", saveBees());
        }
        if (honey > 0) {
            tag.setInteger("honeyLevel", honey);
        }
        if (!tag.hasNoTags()) {
            stack.setTagInfo("BlockEntityTag", tag);
        }
        bees.clear();
        honey = 0;
        return stack;
    }

    private NBTTagList saveBees() {
        NBTTagList list = new NBTTagList();
        for (Guest bee : bees) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setTag("EntityData", bee.data.copy());
            tag.setInteger("TicksInHive", bee.ticks);
            tag.setInteger("MinOccupationTicks", bee.stay);
            list.appendTag(tag);
        }
        return list;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("Bees", saveBees());
        tag.setInteger("honeyLevel", honey);
        EntityBee.writePos(tag, "FlowerPos", flower);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        readContents(tag);
    }

    /** Fills the hive from its own saved data or from an item. */
    public void readContents(NBTTagCompound tag) {
        bees.clear();
        NBTTagList list = tag.getTagList("Bees", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound bee = list.getCompoundTagAt(i);
            bees.add(
                new Guest(
                    bee.getCompoundTag("EntityData"),
                    bee.getInteger("TicksInHive"),
                    bee.getInteger("MinOccupationTicks")));
        }
        honey = MathHelper.clamp_int(tag.getInteger("honeyLevel"), 0, MAX_HONEY);
        flower = EntityBee.readPos(tag, "FlowerPos");
    }
}
