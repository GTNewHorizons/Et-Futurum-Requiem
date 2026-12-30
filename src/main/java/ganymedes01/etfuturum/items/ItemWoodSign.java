package ganymedes01.etfuturum.items;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.blocks.BlockWoodSign;
import ganymedes01.etfuturum.configuration.configs.ConfigSounds;
import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.network.WoodSignOpenMessage;
import ganymedes01.etfuturum.tileentities.TileEntityWoodSign;

// Unfortunately we can't just use ItemBlockSign too for legacy signs
// because that would break registration and compat with other mods
public class ItemWoodSign extends Item {

    private final BlockWoodSign sign;

    public ItemWoodSign(BlockWoodSign sign) {
        this.sign = sign;
        setUnlocalizedName(Utils.getUnlocalisedName(sign.type + "_sign"));
        setTextureName(sign.type + "_sign");
        setCreativeTab(EtFuturum.creativeTabBlocks);
        this.maxStackSize = Items.sign.getItemStackLimit(new ItemStack(Items.sign));
    }

    @Override
    public boolean onItemUse(ItemStack itemStack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {

        if (side == 0) {
            return false;
        }

        Block clickedBlock = world.getBlock(x, y, z);

        if (!clickedBlock.isReplaceable(world, x, y, z)) {
            if (!clickedBlock.getMaterial()
                .isSolid()) {
                return false;
            }

            switch (side) {
                case 1:
                    ++y;
                    break;
                case 2:
                    --z;
                    break;
                case 3:
                    ++z;
                    break;
                case 4:
                    --x;
                    break;
                case 5:
                    ++x;
                    break;
            }
        } else {
            side = 1; // Force standing sign when overwriting replaceable
        }

        if (side == 1 && !world.getBlock(x, y - 1, z)
            .getMaterial()
            .isSolid()) {
            return false;
        }

        if (!player.canPlayerEdit(x, y, z, side, itemStack)) {
            return false;
        } else if (!Blocks.standing_sign.canPlaceBlockAt(world, x, y, z)) {
            return false;
        } else if (world.isRemote) {
            return true;
        } else {
            Block block;
            if (side == 1) {
                int i1 = MathHelper.floor_double((player.rotationYaw + 180.0F) * 16.0F / 360.0F + 0.5D) & 15;
                block = sign;
                world.setBlock(x, y, z, block, i1, 3);
            } else {
                block = sign.getWallSign();
                world.setBlock(x, y, z, block, side, 3);
            }

            // Disable the sound for continuity, so it doesn't play when the event-based player would not
            if (ConfigSounds.fixSilentPlacing) world.playSoundEffect(
                (float) x + 0.5F,
                (float) y + 0.5F,
                (float) z + 0.5F,
                block.stepSound.func_150496_b()/* getPlaceSound */,
                (block.stepSound.getVolume() + 1.0F) / 2.0F,
                block.stepSound.getPitch() * 0.8F);

            --itemStack.stackSize;
            TileEntityWoodSign tileentitysign = (TileEntityWoodSign) world.getTileEntity(x, y, z);

            if (tileentitysign != null && player instanceof EntityPlayerMP playerMP
                && !(player instanceof FakePlayer)) {
                WoodSignOpenMessage.openEditor(playerMP, tileentitysign, true);
            }
            return true;
        }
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
