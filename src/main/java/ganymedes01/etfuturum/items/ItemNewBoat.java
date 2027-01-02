package ganymedes01.etfuturum.items;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import ganymedes01.etfuturum.entities.EntityNewBoat;
import ganymedes01.etfuturum.entities.EntityNewBoatWithChest;

public class ItemNewBoat extends BaseItem {

    /** All boats by domain and wood, like "minecraft:oak", and "minecraft:oak_chest" for the one with a chest. */
    public static final Map<String, BoatInfo> BOAT_INFO = new LinkedHashMap<>();

    private final String domain;
    private final String wood;
    private final boolean isChest;

    public ItemNewBoat(String domain, String wood, Supplier<Item> plank, int plankMeta, boolean isChest,
        boolean isRaft) {
        this.domain = domain;
        this.wood = wood;
        this.isChest = isChest;
        setMaxStackSize(1);

        String prefix = "";
        if (domain.equals("witchery")) {
            prefix = "witchery_";
        } else if (domain.equals("biomesoplenty")) {
            prefix = "bop_";
        }
        String key = isChest ? wood + "_chest" : wood;
        String name = key + (isRaft ? "_raft" : "_boat");
        setUnlocalizedNameWithPrefix(prefix + name);
        setTextureName(domain + ":" + name);

        BOAT_INFO.put(domain + ":" + key, new BoatInfo(this, plank, plankMeta, isRaft));
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        MovingObjectPosition target = getMovingObjectPositionFromPlayer(world, player, true);
        if (world.isRemote || target == null
            || target.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK
            || isHeadInsideEntity(world, player)) {
            return stack;
        }

        EntityNewBoat boat = isChest ? new EntityNewBoatWithChest(world) : new EntityNewBoat(world);
        boolean isWater = world.getBlock(target.blockX, target.blockY, target.blockZ)
            .getMaterial() == Material.water;
        double y = target.hitVec.yCoord - (isWater ? 0.12D : 0D);
        boat.setLocationAndAngles(target.hitVec.xCoord, y, target.hitVec.zCoord, player.rotationYaw, 0F);
        boat.setBoatType(domain, wood);
        if (stack.hasDisplayName()) {
            boat.setBoatName(stack.getDisplayName());
        }

        if (world.getCollidingBoundingBoxes(boat, boat.boundingBox.contract(0.1D, 0.1D, 0.1D))
            .isEmpty() && world.spawnEntityInWorld(boat)
            && !player.capabilities.isCreativeMode) {
            stack.stackSize--;
        }
        return stack;
    }

    /** Then the player means that entity and not the block behind it. */
    private static boolean isHeadInsideEntity(World world, EntityPlayer player) {
        Vec3 eyes = Vec3.createVectorHelper(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        List<Entity> entities = world
            .getEntitiesWithinAABBExcludingEntity(player, player.boundingBox.expand(1D, 1D, 1D));
        for (Entity entity : entities) {
            if (entity.canBeCollidedWith() && entity.boundingBox.isVecInside(eyes)) {
                return true;
            }
        }
        return false;
    }

    public static class BoatInfo {

        private final Item boat;
        private final Supplier<Item> plank;
        private final int plankMeta;
        private final boolean isRaft;

        private BoatInfo(Item boat, Supplier<Item> plank, int plankMeta, boolean isRaft) {
            this.boat = boat;
            this.plank = plank;
            this.plankMeta = plankMeta;
            this.isRaft = isRaft;
        }

        public ItemStack getBoatItem() {
            return new ItemStack(boat);
        }

        public ItemStack getPlank() {
            return new ItemStack(plank.get(), 1, plankMeta);
        }

        public boolean isRaft() {
            return isRaft;
        }
    }
}
