package ganymedes01.etfuturum.items;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import ganymedes01.etfuturum.ModBlocks;

public class ItemBamboo extends BaseItem {

    /** Not registered, only used to plant the bamboo. */
    private final ItemBlock shoot = new ItemBlock(ModBlocks.BAMBOO_SAPLING.get());
    private final ItemBlock stalk = new ItemBlock(ModBlocks.BAMBOO.get()) {

        @Override
        public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
            float hitX, float hitY, float hitZ, int metadata) {
            boolean onShoot = world.getBlock(x, y - 1, z) == ModBlocks.BAMBOO_SAPLING.get();
            if (!super.placeBlockAt(stack, player, world, x, y, z, side, hitX, hitY, hitZ, metadata)) return false;

            if (onShoot) {
                super.placeBlockAt(stack, player, world, x, y - 1, z, side, hitX, hitY, hitZ, metadata);
            }
            return true;
        }
    };

    public ItemBamboo() {
        setNames("bamboo");
        setFull3D();
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        ForgeDirection offset = world.getBlock(x, y, z)
            .isReplaceable(world, x, y, z) ? ForgeDirection.UNKNOWN : ForgeDirection.getOrientation(side);
        Block below = world.getBlock(x + offset.offsetX, y + offset.offsetY - 1, z + offset.offsetZ);
        boolean onBamboo = below == ModBlocks.BAMBOO.get() || below == ModBlocks.BAMBOO_SAPLING.get();
        return (onBamboo ? stalk : shoot).onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
    }
}
