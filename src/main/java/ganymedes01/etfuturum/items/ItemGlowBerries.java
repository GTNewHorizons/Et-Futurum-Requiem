package ganymedes01.etfuturum.items;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import ganymedes01.etfuturum.blocks.BlockCaveVines;

public class ItemGlowBerries extends BaseFood {

    /** Not registered, only used to plant the berries. */
    private final ItemBlock vine;

    public ItemGlowBerries(Block placedBlock) {
        super(2, 0.1F, false);
        vine = new ItemBlock(placedBlock) {

            @Override
            public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
                int side, float hitX, float hitY, float hitZ, int metadata) {
                if (world.getBlock(x, y + 1, z) instanceof BlockCaveVines tip) {
                    tip.growVine(world, x, y + 1, z, true);
                    return true;
                }
                return super.placeBlockAt(stack, player, world, x, y, z, side, hitX, hitY, hitZ, metadata);
            }
        };
        setNames("glow_berries");
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        return vine.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
    }
}
