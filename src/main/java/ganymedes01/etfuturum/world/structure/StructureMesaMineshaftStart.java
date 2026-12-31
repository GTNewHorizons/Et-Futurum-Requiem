package ganymedes01.etfuturum.world.structure;

import java.util.ListIterator;
import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureMineshaftStart;

/** The vanilla mineshaft, moved up into the mesa and built from our pieces. */
public class StructureMesaMineshaftStart extends StructureMineshaftStart {

    public StructureMesaMineshaftStart() {}

    public StructureMesaMineshaftStart(World world, Random rand, int chunkX, int chunkZ) {
        super(world, rand, chunkX, chunkZ);
    }

    /** Vanilla calls this once the layout is done, to pick its height. */
    @Override
    protected void markAvailableHeight(World world, Random rand, int belowSeaLevel) {
        int offset = 68 - boundingBox.maxY + boundingBox.getYSize() / 2;
        boundingBox.offset(0, offset, 0);
        ListIterator<StructureComponent> pieces = components.listIterator();
        while (pieces.hasNext()) {
            pieces.set(StructureMesaMineshaftPieces.fromVanilla(world, pieces.next(), offset));
        }
    }
}
