package ganymedes01.etfuturum.items;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemSimpleFoiled;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.entities.EntityPlacedEndCrystal;

public class ItemEndCrystal extends ItemSimpleFoiled {

    public ItemEndCrystal() {
        setTextureName("end_crystal");
        setUnlocalizedName(Utils.getUnlocalisedName("end_crystal"));
        setCreativeTab(EtFuturum.creativeTabItems);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        Block block = world.getBlock(x, y, z);
        if (block != Blocks.obsidian && block != Blocks.bedrock) return false;
        if (!world.isAirBlock(x, y + 1, z) || !player.canPlayerEdit(x, y + 1, z, side, stack)) return false;
        AxisAlignedBB space = AxisAlignedBB.getBoundingBox(x, y + 1, z, x + 1, y + 3, z + 1);
        if (!world.getEntitiesWithinAABB(Entity.class, space)
            .isEmpty()) return false;

        if (!world.isRemote) {
            EntityPlacedEndCrystal endCrystal = new EntityPlacedEndCrystal(world);
            endCrystal.setPosition(x + 0.5, y + 1, z + 0.5);
            endCrystal.setBlockPos(x, y, z);

            world.spawnEntityInWorld(endCrystal);
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
        }
        return true;
    }
}
