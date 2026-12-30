package ganymedes01.etfuturum.world.structure;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.MapGenStructureIO;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureMineshaftPieces;
import net.minecraftforge.common.util.Constants;

import ganymedes01.etfuturum.ModBlocks;

/** The vanilla mineshaft pieces, with dark oak wood if our fences are enabled. */
public class StructureMesaMineshaftPieces {

    public static void registerStructurePieces() {
        // The names are vanilla's with "Mesa" after the "MS", see fromVanilla
        MapGenStructureIO.func_143031_a(MesaCorridor.class, "MSMesaCorridor");
        MapGenStructureIO.func_143031_a(MesaCross.class, "MSMesaCrossing");
        MapGenStructureIO.func_143031_a(MesaRoom.class, "MSMesaRoom");
        MapGenStructureIO.func_143031_a(MesaStairs.class, "MSMesaStairs");
        MapGenStructureIO.registerStructure(StructureMesaMineshaftStart.class, "Mineshaft");
    }

    /** Turns a vanilla piece into ours by saving it and loading it under our name. */
    static StructureComponent fromVanilla(World world, StructureComponent piece, int yOffset) {
        NBTTagCompound nbt = piece.func_143010_b();
        nbt.setString(
            "id",
            "MSMesa" + nbt.getString("id")
                .substring(2));
        moveUp(nbt.getIntArray("BB"), yOffset);
        // Vanilla forgets to move these with the room, which leaves its entrances closed
        NBTTagList entrances = nbt.getTagList("Entrances", Constants.NBT.TAG_INT_ARRAY);
        for (int i = 0; i < entrances.tagCount(); i++) {
            moveUp(entrances.func_150306_c(i), yOffset);
        }
        return MapGenStructureIO.func_143032_b(nbt, world);
    }

    /** A saved box is minX, minY, minZ, maxX, maxY, maxZ. */
    private static void moveUp(int[] box, int yOffset) {
        box[1] += yOffset;
        box[4] += yOffset;
    }

    private static Block getWood(Block block) {
        return block == Blocks.fence && ModBlocks.FENCE_DARK_OAK.isEnabled() ? ModBlocks.FENCE_DARK_OAK.get() : block;
    }

    private static int getWoodMeta(Block block, int meta) {
        return block == Blocks.planks && ModBlocks.FENCE_DARK_OAK.isEnabled() ? 5 : meta;
    }

    /** Mesa mines often leave the ground, so only build them where the sky is covered. Rails need a floor anyway. */
    private static boolean canPlace(World world, Block block, int x, int y, int z, StructureBoundingBox bounds) {
        return block == Blocks.air || block == Blocks.rail
            || bounds.isVecInside(x, y, z) && !world.canBlockSeeTheSky(x, y, z);
    }

    public static class MesaCorridor extends StructureMineshaftPieces.Corridor {

        @Override
        protected void placeBlockAtCurrentPosition(World world, Block block, int meta, int x, int y, int z,
            StructureBoundingBox bounds) {
            if (canPlace(world, block, getXWithOffset(x, z), getYWithOffset(y), getZWithOffset(x, z), bounds)) {
                super.placeBlockAtCurrentPosition(world, getWood(block), getWoodMeta(block, meta), x, y, z, bounds);
            }
        }

        @Override
        protected boolean generateStructureChestContents(World world, StructureBoundingBox bounds, Random rand, int x,
            int y, int z, WeightedRandomChestContent[] items, int count) {
            return canPlace(world, Blocks.chest, getXWithOffset(x, z), getYWithOffset(y), getZWithOffset(x, z), bounds)
                && super.generateStructureChestContents(world, bounds, rand, x, y, z, items, count);
        }

        /**
         * Vanilla places the cave spider spawner without asking canPlace, so remove it again where the sky is visible.
         */
        @Override
        public boolean addComponentParts(World world, Random rand, StructureBoundingBox bounds) {
            boolean built = super.addComponentParts(world, rand, bounds);
            for (int z = 0; z < Math.max(boundingBox.getXSize(), boundingBox.getZSize()); z++) {
                if (getBlockAtCurrentPosition(world, 1, 0, z, bounds) == Blocks.mob_spawner && !canPlace(
                    world,
                    Blocks.mob_spawner,
                    getXWithOffset(1, z),
                    getYWithOffset(0),
                    getZWithOffset(1, z),
                    bounds)) {
                    super.placeBlockAtCurrentPosition(world, Blocks.air, 0, 1, 0, z, bounds);
                }
            }
            return built;
        }
    }

    public static class MesaCross extends StructureMineshaftPieces.Cross {

        @Override
        protected void placeBlockAtCurrentPosition(World world, Block block, int meta, int x, int y, int z,
            StructureBoundingBox bounds) {
            if (canPlace(world, block, getXWithOffset(x, z), getYWithOffset(y), getZWithOffset(x, z), bounds)) {
                super.placeBlockAtCurrentPosition(world, getWood(block), getWoodMeta(block, meta), x, y, z, bounds);
            }
        }
    }

    public static class MesaRoom extends StructureMineshaftPieces.Room {
    }

    public static class MesaStairs extends StructureMineshaftPieces.Stairs {
    }
}
