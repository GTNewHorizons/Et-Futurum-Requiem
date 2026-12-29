package ganymedes01.etfuturum.blocks;

import java.util.List;

import net.minecraft.block.BlockCarpet;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.client.sound.ModSounds;
import ganymedes01.etfuturum.core.utils.Utils;

/** A vanilla carpet with its own texture and without the 16 colors. */
public class BlockMossCarpet extends BlockCarpet {

    public BlockMossCarpet() {
        setHardness(0.1F);
        setResistance(0.1F);
        setHarvestLevel("hoe", 0);
        setBlockName(Utils.getUnlocalisedName("moss_carpet"));
        setBlockTextureName("moss_block");
        Utils.setBlockSound(this, ModSounds.soundMossCarpet);
        setCreativeTab(EtFuturum.creativeTabBlocks);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon(getTextureName());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return blockIcon;
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List<ItemStack> list) {
        list.add(new ItemStack(item));
    }
}
