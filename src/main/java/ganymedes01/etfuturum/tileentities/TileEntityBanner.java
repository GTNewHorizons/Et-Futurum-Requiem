package ganymedes01.etfuturum.tileentities;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.blocks.itemblocks.ItemBlockBanner;

public class TileEntityBanner extends TileEntity {

    /** More can only come from commands or other mods. */
    public static final int MAX_PATTERNS = 6;

    /** Tells apart metadata 2 to 5, which standing banners use too. */
    public boolean isStanding;
    private int baseColor;
    /** Compounds of "Pattern" (id, also unknown ones) and "Color", bottom layer first. Never changed in place. */
    private NBTTagList patterns = new NBTTagList();
    private String customName;

    public int getBaseColor() {
        return baseColor;
    }

    public NBTTagList getPatternList() {
        return patterns;
    }

    /** The item's damage, unless it has a "Base", like the banners of Village Names. */
    public static int getBaseColor(ItemStack stack) {
        NBTTagCompound tag = ItemBlockBanner.getSubTag(stack, "BlockEntityTag", false);
        return (tag != null && tag.hasKey("Base") ? tag.getInteger("Base") : stack.getItemDamage()) & 15;
    }

    public static NBTTagList getPatternList(ItemStack stack) {
        NBTTagCompound tag = ItemBlockBanner.getSubTag(stack, "BlockEntityTag", false);
        return tag == null ? new NBTTagList() : tag.getTagList("Patterns", 10);
    }

    public static int getPatterns(ItemStack stack) {
        return getPatternList(stack).tagCount();
    }

    /** Runs every frame for items, so it shares the stack's pattern list. Pass a copy if both live on. */
    public void setItemValues(ItemStack stack) {
        baseColor = getBaseColor(stack);
        patterns = getPatternList(stack);
        customName = stack.hasDisplayName() ? stack.getDisplayName() : null;
    }

    public ItemStack createStack() {
        ItemStack stack = ItemBlockBanner
            .withPatterns(ModBlocks.BANNER.newItemStack(1, baseColor), (NBTTagList) patterns.copy());
        if (customName != null) stack.setStackDisplayName(customName);
        return stack;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        baseColor = compound.getInteger("Base");
        isStanding = compound.getBoolean("IsStanding");
        patterns = compound.getTagList("Patterns", 10);
        customName = compound.hasKey("CustomName") ? compound.getString("CustomName") : null;
        // Village Names changes placed banners this way
        if (worldObj != null && !worldObj.isRemote) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setInteger("Base", baseColor);
        compound.setBoolean("IsStanding", isStanding);
        compound.setTag("Patterns", patterns.copy());
        if (customName != null) compound.setString("CustomName", customName);
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound compound = new NBTTagCompound();
        writeToNBT(compound);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, compound);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity packet) {
        readFromNBT(packet.func_148857_g());
    }

    @Override
    public boolean canUpdate() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        int bottom = isStanding ? yCoord : yCoord - 1;
        return AxisAlignedBB.getBoundingBox(xCoord, bottom, zCoord, xCoord + 1, bottom + 2, zCoord + 1);
    }

    /**
     * Botania and others add patterns while the game starts, by this class name and these constructors. So always ask
     * {@link #values()} and never keep the result.
     */
    public enum EnumBannerPattern {

        BASE("base", "b", null),
        SQUARE_BOTTOM_LEFT("square_bottom_left", "bl", "   ", "   ", "#  "),
        SQUARE_BOTTOM_RIGHT("square_bottom_right", "br", "   ", "   ", "  #"),
        SQUARE_TOP_LEFT("square_top_left", "tl", "#  ", "   ", "   "),
        SQUARE_TOP_RIGHT("square_top_right", "tr", "  #", "   ", "   "),
        STRIPE_BOTTOM("stripe_bottom", "bs", "   ", "   ", "###"),
        STRIPE_TOP("stripe_top", "ts", "###", "   ", "   "),
        STRIPE_LEFT("stripe_left", "ls", "#  ", "#  ", "#  "),
        STRIPE_RIGHT("stripe_right", "rs", "  #", "  #", "  #"),
        STRIPE_CENTER("stripe_center", "cs", " # ", " # ", " # "),
        STRIPE_MIDDLE("stripe_middle", "ms", "   ", "###", "   "),
        STRIPE_DOWNRIGHT("stripe_downright", "drs", "#  ", " # ", "  #"),
        STRIPE_DOWNLEFT("stripe_downleft", "dls", "  #", " # ", "#  "),
        STRIPE_SMALL("small_stripes", "ss", "# #", "# #", "   "),
        CROSS("cross", "cr", "# #", " # ", "# #"),
        STRAIGHT_CROSS("straight_cross", "sc", " # ", "###", " # "),
        TRIANGLE_BOTTOM("triangle_bottom", "bt", "   ", " # ", "# #"),
        TRIANGLE_TOP("triangle_top", "tt", "# #", " # ", "   "),
        TRIANGLES_BOTTOM("triangles_bottom", "bts", "   ", "# #", " # "),
        TRIANGLES_TOP("triangles_top", "tts", " # ", "# #", "   "),
        DIAGONAL_LEFT("diagonal_left", "ld", "## ", "#  ", "   "),
        DIAGONAL_RIGHT("diagonal_up_right", "rd", "   ", "  #", " ##"),
        DIAGONAL_LEFT_MIRROR("diagonal_up_left", "lud", "   ", "#  ", "## "),
        DIAGONAL_RIGHT_MIRROR("diagonal_right", "rud", " ##", "  #", "   "),
        CIRCLE_MIDDLE("circle", "mc", "   ", " # ", "   "),
        RHOMBUS_MIDDLE("rhombus", "mr", " # ", "# #", " # "),
        HALF_VERTICAL("half_vertical", "vh", "## ", "## ", "## "),
        HALF_HORIZONTAL("half_horizontal", "hh", "###", "###", "   "),
        HALF_VERTICAL_MIRROR("half_vertical_right", "vhr", " ##", " ##", " ##"),
        HALF_HORIZONTAL_MIRROR("half_horizontal_bottom", "hhb", "   ", "###", "###"),
        BORDER("border", "bo", "###", "# #", "###"),
        CURLY_BORDER("curly_border", "cbo", new ItemStack(Blocks.vine)),
        CREEPER("creeper", "cre", new ItemStack(Items.skull, 1, 4)),
        GRADIENT("gradient", "gra", "# #", " # ", " # "),
        GRADIENT_UP("gradient_up", "gru", " # ", " # ", "# #"),
        BRICKS("bricks", "bri", new ItemStack(Blocks.brick_block)),
        SKULL("skull", "sku", new ItemStack(Items.skull, 1, 1)),
        FLOWER("flower", "flo", new ItemStack(Blocks.red_flower, 1, 8)),
        MOJANG("mojang", "moj", new ItemStack(Items.golden_apple, 1, 1));

        private final String name;
        private final String id;
        private final ItemStack craftingStack;
        private final String[] craftingLayers;

        EnumBannerPattern(String name, String id, ItemStack craftingStack) {
            this.name = name;
            this.id = id;
            this.craftingStack = craftingStack;
            this.craftingLayers = null;
        }

        EnumBannerPattern(String name, String id, String top, String middle, String bottom) {
            this.name = name;
            this.id = id;
            this.craftingStack = null;
            this.craftingLayers = new String[] { top, middle, bottom };
        }

        /** The name of the texture and in the lang files. */
        public String getPatternName() {
            return name;
        }

        /** The id in saved data. */
        public String getPatternID() {
            return id;
        }

        public boolean hasValidCrafting() {
            return craftingStack != null || craftingLayers != null;
        }

        public boolean hasCraftingStack() {
            return craftingStack != null;
        }

        public ItemStack getCraftingStack() {
            return craftingStack;
        }

        /** The rows of the recipe from top to bottom: # for dye, a space for nothing. */
        public String[] getCraftingLayers() {
            return craftingLayers;
        }

        /** Null if there is no such pattern (any more). */
        public static EnumBannerPattern getPatternByID(String id) {
            for (EnumBannerPattern pattern : values()) if (pattern.id.equals(id)) return pattern;
            return null;
        }
    }
}
