package ganymedes01.etfuturum.world.generate.structure;

import java.util.Random;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import ganymedes01.etfuturum.core.utils.structurenbt.BlockStateContainer;
import ganymedes01.etfuturum.core.utils.structurenbt.EFRBlockStateConverter;
import ganymedes01.etfuturum.core.utils.structurenbt.NBTStructure;

/** One of Mojang's template files. Asks the portal that is being built what to do with each block. */
class RuinedPortalTemplate extends NBTStructure {

    private RuinedPortal currentPortal;

    RuinedPortalTemplate(String name) {
        super("/data/structure/ruined_portal/" + name + ".nbt", EFRBlockStateConverter.INSTANCE);
    }

    void place(RuinedPortal portal, World world, Random rand, int x, int y, int z, ForgeDirection direction) {
        // Placing blocks can start a second portal from the same template before this one is finished
        RuinedPortal interrupted = currentPortal;
        currentPortal = portal;
        placeStructure(world, rand, x, y, z, direction);
        currentPortal = interrupted;
    }

    @Override
    protected BlockStateContainer getBlockStateContainer(World world, Random rand, int x, int y, int z,
        BlockStateContainer state) {
        return currentPortal.chooseBlock(x, y, z, state);
    }

    /** Swaps each jigsaw block for the block it stands for. */
    @Override
    public void init() {
        NBTTagList palette = getPaletteObjectFromIndex(0);
        NBTTagList blocks = getCompound().getTagList("blocks", 10);
        for (int i = 0; i < blocks.tagCount(); i++) {
            NBTTagCompound block = blocks.getCompoundTagAt(i);
            NBTTagCompound nbt = block.getCompoundTag("nbt");
            if (nbt.hasKey("final_state")) {
                NBTTagCompound finalState = new NBTTagCompound();
                finalState.setString("Name", nbt.getString("final_state"));
                block.setInteger("state", palette.tagCount());
                palette.appendTag(finalState);
                block.removeTag("nbt");
            }
        }
    }
}
