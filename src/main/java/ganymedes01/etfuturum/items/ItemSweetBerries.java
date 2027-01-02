package ganymedes01.etfuturum.items;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import ganymedes01.etfuturum.ModBlocks;

public class ItemSweetBerries extends BaseFood {

    /** Not registered, only used to plant the berries. */
    private final ItemBlock bush = new ItemBlock(ModBlocks.SWEET_BERRY_BUSH.get());

    public ItemSweetBerries() {
        super(2, 0.1f, false);
        setNames("sweet_berries");
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        return bush.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
    }
}
