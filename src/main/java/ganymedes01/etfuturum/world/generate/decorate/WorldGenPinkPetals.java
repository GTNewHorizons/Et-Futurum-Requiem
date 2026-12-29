package ganymedes01.etfuturum.world.generate.decorate;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenerator;

/** Scatters petals around a spot, most of them close to it. */
public class WorldGenPinkPetals extends WorldGenerator {

    private final Block petals;

    public WorldGenPinkPetals(Block petals) {
        this.petals = petals;
    }

    @Override
    public boolean generate(World world, Random random, int centerX, int centerY, int centerZ) {
        for (int tries = 257 + random.nextInt(256); tries > 0; tries--) {
            int x = centerX + offset(random, 8);
            int y = centerY + offset(random, 4);
            int z = centerZ + offset(random, 8);
            if (world.isAirBlock(x, y, z) && petals.canBlockStay(world, x, y, z)) {
                world.setBlock(x, y, z, petals, random.nextInt(16), 2);
            }
        }
        return true;
    }

    private static int offset(Random random, int range) {
        return random.nextInt(range) - random.nextInt(range);
    }
}
