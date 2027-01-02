package ganymedes01.etfuturum.blocks.itemblocks;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.recipes.ModRecipes;
import ganymedes01.etfuturum.tileentities.TileEntityBanner;
import ganymedes01.etfuturum.tileentities.TileEntityBanner.EnumBannerPattern;

public class ItemBlockBanner extends ItemBlock {

    public ItemBlockBanner(Block block) {
        super(block);
        setMaxStackSize(16);
        setHasSubtypes(true);
    }

    /** Null if the stack has no such compound and should not get one. */
    public static NBTTagCompound getSubTag(ItemStack stack, String key, boolean create) {
        if (stack.hasTagCompound() && stack.getTagCompound()
            .hasKey(key, 10)) {
            return stack.getTagCompound()
                .getCompoundTag(key);
        }
        if (!create) return null;
        NBTTagCompound tag = new NBTTagCompound();
        stack.setTagInfo(key, tag);
        return tag;
    }

    /** One banner like the given one, but with these patterns, and without data it does not need. */
    public static ItemStack withPatterns(ItemStack banner, NBTTagList patterns) {
        ItemStack result = banner.copy();
        result.stackSize = 1;
        result.setItemDamage(TileEntityBanner.getBaseColor(banner));
        if (result.hasTagCompound()) {
            result.getTagCompound()
                .removeTag("BlockEntityTag");
            if (result.getTagCompound()
                .hasNoTags()) result.setTagCompound(null);
        }
        if (patterns.tagCount() > 0) getSubTag(result, "BlockEntityTag", true).setTag("Patterns", patterns);
        return result;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        int water = world.getBlockMetadata(x, y, z);
        if (world.getBlock(x, y, z) == Blocks.cauldron && water > 0
            && !player.isSneaking()
            && TileEntityBanner.getPatterns(stack) > 0) {
            if (!world.isRemote) {
                wash(stack, player);
                Blocks.cauldron.func_150024_a(world, x, y, z, water - 1);
            }
            return true;
        }
        side = getPlacingSide(world, x, y, z, side);
        return super.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
    }

    /** Takes the last pattern off one banner of the stack. */
    private static void wash(ItemStack stack, EntityPlayer player) {
        NBTTagList patterns = (NBTTagList) TileEntityBanner.getPatternList(stack)
            .copy();
        patterns.removeTag(patterns.tagCount() - 1);
        ItemStack washed = withPatterns(stack, patterns);

        if (!player.capabilities.isCreativeMode) stack.stackSize--;
        if (stack.stackSize == 0) {
            player.inventory.setInventorySlotContents(player.inventory.currentItem, washed);
        } else if (!player.inventory.addItemStackToInventory(washed)) {
            player.dropPlayerItemWithRandomChoice(washed, false);
        }
        // After a right click the server only updates the slot in hand by itself
        player.inventoryContainer.detectAndSendChanges();
    }

    /** A banner that takes the place of the clicked block, like grass, stands, no matter which side was clicked. */
    private static int getPlacingSide(World world, int x, int y, int z, int side) {
        return world.getBlock(x, y, z)
            .isReplaceable(world, x, y, z) ? 1 : side;
    }

    /** Asked by the client before it sends the click to the server. */
    @Override
    @SideOnly(Side.CLIENT)
    public boolean func_150936_a(World world, int x, int y, int z, int side, EntityPlayer player, ItemStack stack) {
        return super.func_150936_a(world, x, y, z, getPlacingSide(world, x, y, z, side), player, stack);
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ, int meta) {
        boolean standing = side == 1;
        // Like a sign, facing the player in 16 steps or away from the wall
        meta = standing ? MathHelper.floor_double((player.rotationYaw + 180) * 16 / 360 + 0.5) & 15 : side;
        if (!super.placeBlockAt(stack, player, world, x, y, z, side, hitX, hitY, hitZ, meta)) return false;

        if (world.getTileEntity(x, y, z) instanceof TileEntityBanner banner) {
            banner.isStanding = standing;
            banner.setItemValues(stack.copy());
        }
        return true;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return "item.banner." + ModRecipes.dye_names[TileEntityBanner.getBaseColor(stack)];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean advanced) {
        NBTTagList patterns = TileEntityBanner.getPatternList(stack);
        for (int i = 0; i < Math.min(patterns.tagCount(), TileEntityBanner.MAX_PATTERNS); i++) {
            NBTTagCompound layer = patterns.getCompoundTagAt(i);
            EnumBannerPattern pattern = EnumBannerPattern.getPatternByID(layer.getString("Pattern"));
            if (pattern == null) continue;
            String color = ModRecipes.dye_names[layer.getInteger("Color") & 15];
            tooltip.add(StatCollector.translateToLocal("item.banner." + pattern.getPatternName() + "." + color));
        }
    }
}
