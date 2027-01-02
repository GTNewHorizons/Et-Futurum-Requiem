package ganymedes01.etfuturum.blocks.itemblocks;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import ganymedes01.etfuturum.configuration.configs.ConfigSounds;

public class ItemBlockDyedBed extends ItemBlock {

    public ItemBlockDyedBed(Block block) {
        super(block);
        setMaxStackSize(1);
    }

    /** The vanilla bed item places the bed, MixinItemBed makes it use this one. */
    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        int count = stack.stackSize;
        boolean used = Items.bed.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
        // Vanilla beds are silent too, without this option
        if (stack.stackSize < count && ConfigSounds.fixSilentPlacing) {
            Block.SoundType sound = field_150939_a.stepSound;
            world.playSoundEffect(
                x + 0.5D,
                y + 1.5D,
                z + 0.5D,
                sound.func_150496_b(),
                (sound.getVolume() + 1.0F) / 2.0F,
                sound.getPitch() * 0.8F);
        }
        return used;
    }
}
