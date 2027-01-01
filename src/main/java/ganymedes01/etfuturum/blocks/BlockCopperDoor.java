package ganymedes01.etfuturum.blocks;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.client.sound.ModSounds;
import ganymedes01.etfuturum.core.utils.Utils;

public class BlockCopperDoor extends BaseDoor implements IDegradable {

    public BlockCopperDoor(int meta) {
        super(Material.iron, "copper_door");
        setBlockSound(ModSounds.soundCopper);
        setResistance(10F);
        setTickRandomly(meta < 7);
        String name = ((ISubBlocksBlock) ModBlocks.COPPER_BLOCK.get()).getTypes()[meta].replace("_block", "");
        setBlockTextureName(name.replace("waxed_", "") + "_door");
        setBlockName(Utils.getUnlocalisedName(name + "_door"));
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random rand) {
        tickDegradation(world, x, y, z, rand);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float subX,
        float subY, float subZ) {
        int meta = world.getBlockMetadata(x, y, z);
        if (!tryWaxOnWaxOff(world, x, y + (meta < 8 ? 1 : 0), z, player)) {
            // The lower half remembers whether the door is open
            int lowerY = meta < 8 ? y : y - 1;
            int lowerMeta = world.getBlockMetadata(x, lowerY, z);
            world.setBlockMetadataWithNotify(x, lowerY, z, lowerMeta ^ 4, 2);
            world.markBlockRangeForRenderUpdate(x, lowerY, z, x, lowerY + 1, z);
            world.playAuxSFXAtEntity(player, 1003, x, y, z, 0);
        }
        return true;
    }

    @Override
    public int getCopperMeta(int meta) {
        if (this == ModBlocks.COPPER_DOOR.get()) return 0;
        if (this == ModBlocks.EXPOSED_COPPER_DOOR.get()) return 1;
        if (this == ModBlocks.WEATHERED_COPPER_DOOR.get()) return 2;
        if (this == ModBlocks.OXIDIZED_COPPER_DOOR.get()) return 3;
        if (this == ModBlocks.WAXED_COPPER_DOOR.get()) return 8;
        if (this == ModBlocks.WAXED_EXPOSED_COPPER_DOOR.get()) return 9;
        if (this == ModBlocks.WAXED_WEATHERED_COPPER_DOOR.get()) return 10;
        if (this == ModBlocks.WAXED_OXIDIZED_COPPER_DOOR.get()) return 11;
        return 0;
    }

    public Block getCopperBlockFromMeta(int i) {
        return switch (i) {
            case 1 -> ModBlocks.EXPOSED_COPPER_DOOR.get();
            case 2 -> ModBlocks.WEATHERED_COPPER_DOOR.get();
            case 3 -> ModBlocks.OXIDIZED_COPPER_DOOR.get();
            case 8 -> ModBlocks.WAXED_COPPER_DOOR.get();
            case 9 -> ModBlocks.WAXED_EXPOSED_COPPER_DOOR.get();
            case 10 -> ModBlocks.WAXED_WEATHERED_COPPER_DOOR.get();
            case 11 -> ModBlocks.WAXED_OXIDIZED_COPPER_DOOR.get();
            default -> ModBlocks.COPPER_DOOR.get();
        };
    }

    @Override
    public int getFinalCopperMeta(IBlockAccess world, int x, int y, int z, int meta, int worldMeta) {
        return worldMeta;
    }

    @Override
    public void setCopperBlock(Block newBlock, int newMeta, World world, int x, int y, int z) {
        Block previousBlock = world.getBlock(x, y, z);
        boolean isUpperHalf = isUpperHalf(world, x, y, z);

        IDegradable.super.setCopperBlock(newBlock, newMeta, world, x, y, z);

        if (isUpperHalf) {
            // This is the upper half; update the lower half below
            if (previousBlock == world.getBlock(x, y - 1, z)) {
                world.setBlock(x, y - 1, z, newBlock, world.getBlockMetadata(x, y - 1, z), 2);
            }
        } else {
            // This is the lower half; update the upper half above
            if (previousBlock == world.getBlock(x, y + 1, z)) {
                world.setBlock(x, y + 1, z, newBlock, world.getBlockMetadata(x, y + 1, z), 2);
            }
        }
    }

    /** The middle of the whole door is where its halves meet. */
    @Override
    public double getMiddle(World world, int x, int y, int z) {
        return isUpperHalf(world, x, y, z) ? 0 : 1;
    }

    @Override
    public void spawnParticles(World world, int x, int y, int z, int type) {
        int otherHalf = isUpperHalf(world, x, y, z) ? y - 1 : y + 1;
        IDegradable.super.spawnParticles(world, x, y, z, type);
        IDegradable.super.spawnParticles(world, x, otherHalf, z, type);
    }

    private static boolean isUpperHalf(World world, int x, int y, int z) {
        return world.getBlockMetadata(x, y, z) > 7;
    }

}
