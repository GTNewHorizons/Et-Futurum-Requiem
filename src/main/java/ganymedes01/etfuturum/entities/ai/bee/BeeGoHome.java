package ganymedes01.etfuturum.entities.ai.bee;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

import ganymedes01.etfuturum.entities.EntityBee;
import ganymedes01.etfuturum.entities.ai.path.MobPath;
import ganymedes01.etfuturum.tileentities.TileEntityBeeHive;

/** Flies to the bee's hive, or looks for one first. The bee goes in by itself as soon as it is close enough. */
public class BeeGoHome extends EntityAIBase {

    private static final int SEARCH_RANGE = 20;
    private static final int SEARCH_INTERVAL = 200;
    private static final int GIVE_UP_AFTER = 2400;
    private static final int MAX_AVOIDED = 3;

    private final EntityBee bee;
    /** The last hives it couldn't get to. */
    private final List<BlockPos> avoided = new ArrayList<>();
    private int nextSearch;
    private int ticks;

    public BeeGoHome(EntityBee bee) {
        this.bee = bee;
        setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        if (!bee.wantsHome()) {
            return false;
        }
        if (bee.getHive() == null && bee.ticksExisted >= nextSearch) {
            nextSearch = bee.ticksExisted + SEARCH_INTERVAL;
            bee.setHive(findHive());
        }
        return bee.getHive() != null;
    }

    private BlockPos findHive() {
        World world = bee.worldObj;
        int minX = MathHelper.floor_double(bee.posX - SEARCH_RANGE) >> 4;
        int maxX = MathHelper.floor_double(bee.posX + SEARCH_RANGE) >> 4;
        int minZ = MathHelper.floor_double(bee.posZ - SEARCH_RANGE) >> 4;
        int maxZ = MathHelper.floor_double(bee.posZ + SEARCH_RANGE) >> 4;
        List<BlockPos> hives = new ArrayList<>();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (!world.getChunkProvider()
                    .chunkExists(x, z)) {
                    continue;
                }
                for (TileEntity tile : world.getChunkFromChunkCoords(x, z).chunkTileEntityMap.values()) {
                    if (tile instanceof TileEntityBeeHive hive && !hive.isFullOfBees()) {
                        BlockPos pos = new BlockPos(hive.xCoord, hive.yCoord, hive.zCoord);
                        if (bee.distanceTo(pos) <= SEARCH_RANGE) {
                            hives.add(pos);
                        }
                    }
                }
            }
        }
        if (avoided.containsAll(hives)) {
            avoided.clear();
        }
        hives.removeAll(avoided);
        return hives.stream()
            .min(Comparator.comparingDouble(bee::distanceTo))
            .orElse(null);
    }

    @Override
    public void startExecuting() {
        ticks = 0;
    }

    @Override
    public boolean continueExecuting() {
        return bee.getHive() != null && bee.wantsHome();
    }

    @Override
    public void updateTask() {
        if (++ticks > GIVE_UP_AFTER) {
            avoidHive();
        } else if (bee.getNavigator()
            .noPath()) {
                if (bee.distanceTo(bee.getHive()) > 16) {
                    bee.flyTowards(bee.getHive());
                    return;
                }
                MobPath path = bee.findPathTo(bee.getHive(), 10);
                if (path != null && !path.arrives) {
                    avoidHive();
                } else {
                    bee.getNavigator()
                        .setPath(path, 1);
                }
            }
    }

    private void avoidHive() {
        avoided.add(bee.getHive());
        if (avoided.size() > MAX_AVOIDED) {
            avoided.remove(0);
        }
        bee.setHive(null);
        nextSearch = bee.ticksExisted + SEARCH_INTERVAL;
    }

    @Override
    public void resetTask() {
        bee.getNavigator()
            .clearPathEntity();
    }
}
