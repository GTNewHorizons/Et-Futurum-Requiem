package ganymedes01.etfuturum.world.generate.decorate;

import static net.minecraft.world.EnumSkyBlock.Sky;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenerator;
import net.minecraftforge.common.util.ForgeDirection;

public class WorldGenGlowLichen extends WorldGenerator {

    private final Block glowLichen;

    public WorldGenGlowLichen(Block glowLichen) {
        this.glowLichen = glowLichen;
    }

    @Override
    public boolean generate(World world, Random rand, int x, int y, int z) {
        if (!world.isAirBlock(x, y, z) || world.getSavedLightValue(Sky, x, y, z) > 3) return false;
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            if (!glowLichen.canPlaceBlockOnSide(
                world,
                x,
                y,
                z,
                side.getOpposite()
                    .ordinal()))
                continue;
            if (!world.setBlock(x, y, z, glowLichen, side.flag, 3)) return false;
            for (int i = 0; i < rand.nextInt(7); i++) {
                ((IGrowable) glowLichen).func_149853_b(world, rand, x, y, z);
            }
            return true;
        }
        return false;
    }
}
