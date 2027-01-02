package ganymedes01.etfuturum.blocks;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.lib.Reference;
import ganymedes01.etfuturum.lib.RenderIDs;

/**
 * The meta is the age: 0 to 4 grow, from 5 on the flower is dead.
 */
public class BlockChorusFlower extends BaseChorus {

    private static final int DEAD = 5;

    @SideOnly(Side.CLIENT)
    private IIcon deadIcon;

    public BlockChorusFlower() {
        super("chorus_flower");
        setTickRandomly(true);
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        Block below = world.getBlock(x, y - 1, z);
        if (below == ModBlocks.CHORUS_PLANT.get() || BlockChorusPlant.canPlaceOn(below)) {
            return true;
        }
        if (!world.isAirBlock(x, y - 1, z)) {
            return false;
        }
        int plants = 0;
        for (ForgeDirection side : Utils.HORIZONTAL_FORGE_DIRECTIONS) {
            if (world.getBlock(x + side.offsetX, y, z + side.offsetZ) == ModBlocks.CHORUS_PLANT.get()) {
                plants++;
            } else if (!world.isAirBlock(x + side.offsetX, y, z + side.offsetZ)) {
                return false;
            }
        }
        return plants == 1;
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random rand) {
        if (!canBlockStay(world, x, y, z)) {
            world.func_147480_a(x, y, z, false);
            return;
        }
        int age = world.getBlockMetadata(x, y, z);
        if (age >= DEAD || y + 1 >= world.getHeight() || !world.isAirBlock(x, y + 1, z)) {
            return;
        }

        // A stem of 5 on ground counts as 4 without ground, both are too high to go on
        int stem = 0;
        while (stem < 4 && world.getBlock(x, y - 1 - stem, z) == ModBlocks.CHORUS_PLANT.get()) {
            stem++;
        }
        boolean onGround = BlockChorusPlant.canPlaceOn(world.getBlock(x, y - 1 - stem, z));

        int maxStem = onGround ? 5 : 4;
        boolean goesUp = stem < 2 || rand.nextInt(maxStem) < maxStem - stem;
        if (goesUp && world.isAirBlock(x, y + 2, z) && areSidesAir(world, x, y + 1, z, null)) {
            world.setBlock(x, y, z, ModBlocks.CHORUS_PLANT.get());
            placeNewFlower(world, x, y + 1, z, age);
            return;
        }

        boolean branched = false;
        if (age < DEAD - 1) {
            int tries = rand.nextInt(4) + (onGround && stem > 0 ? 1 : 0);
            for (int i = 0; i < tries; i++) {
                ForgeDirection side = randomSide(rand);
                if (canBranchTo(world, x, y, z, side)) {
                    world.setBlock(x, y, z, ModBlocks.CHORUS_PLANT.get());
                    placeNewFlower(world, x + side.offsetX, y, z + side.offsetZ, age + 1);
                    branched = true;
                }
            }
        }
        if (!branched) {
            world.setBlockMetadataWithNotify(x, y, z, DEAD, 3);
            playSound(world, x, y, z, "death");
        }
    }

    private void placeNewFlower(World world, int x, int y, int z, int age) {
        world.setBlock(x, y, z, this, age, 3);
        playSound(world, x, y, z, "grow");
    }

    private static void playSound(World world, int x, int y, int z, String name) {
        world
            .playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, Reference.MCAssetVer + ":block.chorus_flower." + name, 1, 1);
    }

    private static ForgeDirection randomSide(Random rand) {
        return Utils.HORIZONTAL_FORGE_DIRECTIONS[rand.nextInt(4)];
    }

    /**
     * Is there room for a branch on this side of the top of a stem?
     */
    private static boolean canBranchTo(World world, int x, int y, int z, ForgeDirection side) {
        x += side.offsetX;
        z += side.offsetZ;
        return world.isAirBlock(x, y, z) && world.isAirBlock(x, y - 1, z)
            && areSidesAir(world, x, y, z, side.getOpposite());
    }

    private static boolean areSidesAir(World world, int x, int y, int z, ForgeDirection ignored) {
        for (ForgeDirection side : Utils.HORIZONTAL_FORGE_DIRECTIONS) {
            if (side != ignored && !world.isAirBlock(x + side.offsetX, y, z + side.offsetZ)) {
                return false;
            }
        }
        return true;
    }

    public static boolean canPlantStay(World world, int x, int y, int z) {
        return world.isAirBlock(x, y, z) && BlockChorusPlant.canPlaceOn(world.getBlock(x, y - 1, z));
    }

    /**
     * Places a full-grown plant. Its branches stay less than {@code limit} blocks from the foot in x and in z.
     */
    public static void generatePlant(World world, int x, int y, int z, Random rand, int limit) {
        generateStem(world, x, y, z, rand, x, z, limit, 0);
    }

    /**
     * Flag 2 keeps the neighbours from being told, which could load more chunks.
     *
     * @param depth 0 for the main stem, 1 for its branches, 2 for their branches...
     */
    private static void generateStem(World world, int x, int y, int z, Random rand, int footX, int footZ, int limit,
        int depth) {
        boolean main = depth == 0;
        world.setBlock(x, y, z, ModBlocks.CHORUS_PLANT.get(), 0, 2);
        int top = y + rand.nextInt(4) + (main ? 2 : 1);
        while (y < top) {
            y++;
            if (!world.isAirBlock(x, y, z) || !areSidesAir(world, x, y, z, null)) {
                return;
            }
            world.setBlock(x, y, z, ModBlocks.CHORUS_PLANT.get(), 0, 2);
        }

        boolean branched = false;
        if (depth < 4) {
            int tries = rand.nextInt(4) + (main ? 1 : 0);
            for (int i = 0; i < tries; i++) {
                ForgeDirection side = randomSide(rand);
                int branchX = x + side.offsetX;
                int branchZ = z + side.offsetZ;
                if (Math.abs(branchX - footX) < limit && Math.abs(branchZ - footZ) < limit
                    && canBranchTo(world, x, y, z, side)) {
                    generateStem(world, branchX, y, branchZ, rand, footX, footZ, limit, depth + 1);
                    branched = true;
                }
            }
        }
        if (!branched) {
            world.setBlock(x, y, z, ModBlocks.CHORUS_FLOWER.get(), DEAD, 2);
        }
    }

    @Override
    public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) {
        if (!world.isRemote && entity instanceof EntityArrow) {
            world.func_147480_a(x, y, z, true);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon("chorus_flower");
        deadIcon = reg.registerIcon("chorus_flower_dead");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return meta >= DEAD ? deadIcon : blockIcon;
    }

    @Override
    public int getRenderType() {
        return RenderIDs.CHORUS_FLOWER;
    }
}
