package ganymedes01.etfuturum.items;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import ganymedes01.etfuturum.entities.EntityArmourStand;
import ganymedes01.etfuturum.entities.EntityArmourStand.Part;
import ganymedes01.etfuturum.lib.Reference;

public class ItemArmorStand extends BaseItem {

    /** What a new stand never takes from the item's EntityTag. */
    private static final List<String> OWN_TAGS = Arrays
        .asList("Pos", "Dimension", "UUIDMost", "UUIDLeast", "PersistentIDMSB", "PersistentIDLSB");

    public ItemArmorStand() {
        super("armor_stand");
        setMaxStackSize(16);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (side == 0) {
            return false;
        }
        Block block = world.getBlock(x, y, z);
        boolean deepSnow = block == Blocks.snow_layer && (world.getBlockMetadata(x, y, z) & 7) > 0;
        if (deepSnow || !block.isReplaceable(world, x, y, z)) {
            ForgeDirection direction = ForgeDirection.getOrientation(side);
            x += direction.offsetX;
            y += direction.offsetY;
            z += direction.offsetZ;
        }
        if (!player.canPlayerEdit(x, y, z, side, stack)) {
            return false;
        }

        EntityArmourStand stand = new EntityArmourStand(world);
        float yaw = Math.round(MathHelper.wrapAngleTo180_float(player.rotationYaw + 180F) / 45F) * 45F;
        stand.setLocationAndAngles(x + 0.5D, y, z + 0.5D, yaw, 0F);
        if (!world.getCollidingBoundingBoxes(stand, stand.boundingBox)
            .isEmpty()
            || !world.getEntitiesWithinAABBExcludingEntity(stand, stand.boundingBox)
                .isEmpty()) {
            return false;
        }

        if (!world.isRemote) {
            Random rand = world.rand;
            stand.setAngles(Part.HEAD, rand.nextFloat() * 5F, rand.nextFloat() * 20F - 10F, 0F);
            stand.setAngles(Part.BODY, 0F, rand.nextFloat() * 10F - 5F, 0F);
            if (stack.hasDisplayName()) {
                stand.setCustomNameTag(stack.getDisplayName());
            }
            if (stack.hasTagCompound()) {
                applyTag(
                    stand,
                    stack.getTagCompound()
                        .getCompoundTag("EntityTag"));
            }
            if (!world.spawnEntityInWorld(stand)) {
                return false;
            }
            stand.playSound(Reference.MCAssetVer + ":entity.armor_stand.place", 0.75F, 0.8F);
        }
        stack.stackSize--;
        return true;
    }

    private static void applyTag(EntityArmourStand stand, NBTTagCompound tag) {
        NBTTagCompound merged = new NBTTagCompound();
        stand.writeToNBT(merged);
        for (String key : tag.func_150296_c()) {
            if (!OWN_TAGS.contains(key)) {
                merged.setTag(
                    key,
                    tag.getTag(key)
                        .copy());
            }
        }
        stand.readFromNBT(merged);
    }
}
