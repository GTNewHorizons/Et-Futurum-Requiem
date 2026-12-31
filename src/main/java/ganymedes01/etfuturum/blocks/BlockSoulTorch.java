package ganymedes01.etfuturum.blocks;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockTorch;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.client.particle.CustomParticles;
import ganymedes01.etfuturum.core.utils.Utils;

public class BlockSoulTorch extends BlockTorch {

    public BlockSoulTorch() {
        super();
        setStepSound(Block.soundTypeWood);
        setLightLevel(10 / 15F);
        setBlockName(Utils.getUnlocalisedName("soul_torch"));
        setBlockTextureName("soul_torch");
        setCreativeTab(EtFuturum.creativeTabBlocks);
    }

    @Override
    public void randomDisplayTick(World world, int x, int y, int z, Random rand) {
        ForgeDirection wall = switch (world.getBlockMetadata(x, y, z)) {
            case 1 -> ForgeDirection.WEST;
            case 2 -> ForgeDirection.EAST;
            case 3 -> ForgeDirection.NORTH;
            case 4 -> ForgeDirection.SOUTH;
            default -> ForgeDirection.UNKNOWN; // stands on the floor
        };
        double flameX = x + 0.5D + wall.offsetX * 0.27D;
        double flameY = y + (wall == ForgeDirection.UNKNOWN ? 0.7D : 0.92D);
        double flameZ = z + 0.5D + wall.offsetZ * 0.27D;
        world.spawnParticle("smoke", flameX, flameY, flameZ, 0.0D, 0.0D, 0.0D);
        CustomParticles.spawnSoulFlame(world, flameX, flameY, flameZ);
    }
}
