package ganymedes01.etfuturum.items;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.blocks.BlockWoodSign;
import ganymedes01.etfuturum.blocks.itemblocks.ItemBlockSign;
import ganymedes01.etfuturum.core.utils.Utils;

// Unfortunately we can't just use ItemBlockSign too for legacy signs
// because that would break registration and compat with other mods
public class ItemWoodSign extends Item {

    private final BlockWoodSign sign;
    /** Not registered, only used to place the sign */
    private final ItemBlockSign placer;

    public ItemWoodSign(BlockWoodSign sign) {
        this.sign = sign;
        this.placer = new ItemBlockSign(sign);
        setUnlocalizedName(Utils.getUnlocalisedName(sign.type + "_sign"));
        setTextureName(sign.type + "_sign");
        setCreativeTab(EtFuturum.creativeTabBlocks);
        this.maxStackSize = Items.sign.getItemStackLimit(new ItemStack(Items.sign));
    }

    @Override
    public boolean onItemUse(ItemStack itemStack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {

        return placer.onItemUse(itemStack, player, world, x, y, z, side, hitX, hitY, hitZ);
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return getUnlocalizedName();
    }

    @Override
    public String getUnlocalizedName() {
        return super.getUnlocalizedName().replaceFirst("item", "tile");
    }

    /**
     * Used by these legacy sign items to indicate to the creative tab what sign block they represent.
     * This is so they can be sorted by block ID instead of item ID (not always on the bottom)
     *
     * @return
     */
    public BlockWoodSign getSignBlock() {
        return sign;
    }
}
