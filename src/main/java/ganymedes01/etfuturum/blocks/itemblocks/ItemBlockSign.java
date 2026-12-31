package ganymedes01.etfuturum.blocks.itemblocks;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

import ganymedes01.etfuturum.blocks.BlockWoodSign;
import ganymedes01.etfuturum.configuration.configs.ConfigSounds;
import ganymedes01.etfuturum.network.WoodSignOpenMessage;
import ganymedes01.etfuturum.tileentities.TileEntityWoodSign;

public class ItemBlockSign extends ItemBlock {

    public ItemBlockSign(Block sign) {
        super(sign);
        this.maxStackSize = Items.sign.getItemStackLimit(new ItemStack(Items.sign));
        if (!(sign instanceof BlockWoodSign)) {
            throw new IllegalArgumentException("ItemBlockSign block must be instance of BlockWoodSign!");
        }
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (side == 0) {
            return false;
        }
        Block support = world.getBlock(x, y, z);
        if (support.isReplaceable(world, x, y, z)) {
            side = 1; // Force standing sign when overwriting replaceable
            support = world.getBlock(x, y - 1, z);
        }
        return support.getMaterial()
            .isSolid() && super.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ, int metadata) {
        if (world.isRemote) {
            return false; // The server places it and opens the editor
        }
        BlockWoodSign sign = (BlockWoodSign) field_150939_a;
        if (side == 1) {
            int rotation = MathHelper.floor_double((player.rotationYaw + 180.0F) * 16.0F / 360.0F + 0.5D) & 15;
            world.setBlock(x, y, z, sign, rotation, 3);
        } else {
            world.setBlock(x, y, z, sign.getWallSign(), side, 3);
        }
        if (player instanceof EntityPlayerMP playerMP && !(player instanceof FakePlayer)
            && world.getTileEntity(x, y, z) instanceof TileEntityWoodSign tile) {
            WoodSignOpenMessage.openEditor(playerMP, tile, true);
        }
        if (!ConfigSounds.fixSilentPlacing) {
            --stack.stackSize;
            return false; // Skips the place sound, to match vanilla signs
        }
        return true;
    }
}
