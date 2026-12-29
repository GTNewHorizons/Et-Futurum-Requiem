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
import ganymedes01.etfuturum.tileentities.TileEntityBlastFurnace;

public class BlockBlastFurnace extends BaseFurnace {

    private final boolean isCooking;
    private IIcon blockTop;
    public IIcon blockFront;

    public BlockBlastFurnace(boolean cooking) {
        super(cooking);
        isCooking = cooking;
        this.setHardness(3.5F);
        this.setResistance(3.5F);
        this.setLightLevel(cooking ? .875F : 0);
        this.setBlockName(Utils.getUnlocalisedName("blast_furnace"));
        this.setCreativeTab(!cooking ? EtFuturum.creativeTabBlocks : null);
    }

    @Override
    public IIcon getIcon(int side, int meta) {
        return side == 1 ? this.blockTop
            : (side == 0 ? this.blockTop
                : (side != meta ? (side == 3 && meta == 0 ? this.blockFront : this.blockIcon) : this.blockFront));
    }

    @Override
    public void randomDisplayTick(World worldIn, int x, int y, int z, Random random) {
        if (this.isCooking) {
            if (ConfigSounds.furnaceCrackling && random.nextDouble() < 0.1D) {
                worldIn.playSound(
                    x + .5D,
                    y + .5D,
                    z + .5D,
                    Reference.MCAssetVer + ":block.blastfurnace.fire_crackle",
                    1,
                    (worldIn.rand.nextFloat() * 0.1F) + 0.9F,
                    false);
            }

            int l = worldIn.getBlockMetadata(x, y, z);
            float r = .0625F;
            float f = x + (r * 8);
            float f1 = y + (r * 3) + random.nextFloat() * 5.0F / 16.0F;
            float f2 = z + (r * 8);
            float f3 = r * 9;
            float f4 = random.nextFloat() * 0.6F - 0.3F;
            worldIn.spawnParticle(
                "smoke",
                f + (l == 4 ? -f3 : l == 5 ? f3 : f4),
                f1,
                f2 + (l == 3 ? f3 : l == 2 ? -f3 : f4),
                0.0D,
                0.0D,
                0.0D);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.blockIcon = reg.registerIcon("blast_furnace_side");
        this.blockFront = reg.registerIcon(isCooking ? "blast_furnace_front_on" : "blast_furnace_front");
        this.blockTop = reg.registerIcon("blast_furnace_top");
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return Item.getItemFromBlock(ModBlocks.BLAST_FURNACE.get());
    }

    @Override
    public Item getItem(World worldIn, int x, int y, int z) {
        return Item.getItemFromBlock(ModBlocks.BLAST_FURNACE.get());
    }

    @Override
    public TileEntity createNewTileEntity(World worldIn, int meta) {
        return new TileEntityBlastFurnace();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float subX,
        float subY, float subZ) {
        if (world.isRemote) {
            return true;
        }
        player.openGui(EtFuturum.instance, GUIIDs.BLAST_FURNACE, world, x, y, z);
        return true;
    }

}
