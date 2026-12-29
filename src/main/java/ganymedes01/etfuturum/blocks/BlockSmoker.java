package ganymedes01.etfuturum.blocks;

import java.util.Random;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.configuration.configs.ConfigSounds;
import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.lib.GUIIDs;
import ganymedes01.etfuturum.lib.Reference;
import ganymedes01.etfuturum.tileentities.TileEntitySmoker;

public class BlockSmoker extends BaseFurnace {

    private final boolean isCooking;
    private IIcon blockTop;
    private IIcon blockFront;
    private IIcon blockBottom;

    public BlockSmoker(boolean cooking) {
        super(cooking);
        isCooking = cooking;
        this.setHardness(3.5F);
        this.setResistance(3.5F);
        this.setLightLevel(cooking ? .875F : 0);
        this.setBlockName(Utils.getUnlocalisedName("smoker"));
        this.setCreativeTab(!cooking ? EtFuturum.creativeTabBlocks : null);
    }

    @Override
    public IIcon getIcon(int side, int meta) {
        return side == 1 ? this.blockTop
            : (side == 0 ? this.blockBottom
                : (side != meta ? (side == 3 && meta == 0 ? this.blockFront : this.blockIcon) : this.blockFront));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.blockIcon = reg.registerIcon("smoker_side");
        this.blockFront = reg.registerIcon(isCooking ? "smoker_front_on" : "smoker_front");
        this.blockTop = reg.registerIcon("smoker_top");
        this.blockBottom = reg.registerIcon("smoker_bottom");
    }

    @Override
    public void randomDisplayTick(World worldIn, int x, int y, int z, Random random) {
        if (this.isCooking) {
            float f = (4 + (random.nextInt(8) + 1) + random.nextFloat()) / 16;
            if (ConfigSounds.furnaceCrackling && random.nextDouble() < 0.1D) {
                worldIn.playSound(
                    x + .5D,
                    y + .5D,
                    z + .5D,
                    Reference.MCAssetVer + ":block.smoker.smoke",
                    1,
                    (worldIn.rand.nextFloat() * 0.1F) + 0.9F,
                    false);
            }
            worldIn.spawnParticle("smoke", x + f, y + 1, z + f, 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return Item.getItemFromBlock(ModBlocks.SMOKER.get());
    }

    @Override
    public Item getItem(World worldIn, int x, int y, int z) {
        return Item.getItemFromBlock(ModBlocks.SMOKER.get());
    }

    @Override
    public TileEntity createNewTileEntity(World worldIn, int meta) {
        return new TileEntitySmoker();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float subX,
        float subY, float subZ) {
        if (world.isRemote) {
            return true;
        }
        player.openGui(EtFuturum.instance, GUIIDs.SMOKER, world, x, y, z);
        return true;
    }

}
