package ganymedes01.etfuturum.entities.ai.bee;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

import ganymedes01.etfuturum.entities.EntityBee;
import ganymedes01.etfuturum.entities.ai.path.MobPath;
import ganymedes01.etfuturum.lib.Reference;

/** Looks for a flower nearby and hovers over it until the bee has nectar. */
public class BeePollinate extends EntityAIBase {

    private static final int RANGE = 5;
    private static final int TICKS_AT_FLOWER = 400;
    private static final int GIVE_UP_AFTER = 600;
    private static final int PATHS_PER_LOOK = 3;
    /** All blocks in range, nearest first. */
    private static final List<BlockPos> AROUND = new ArrayList<>();

    static {
        for (int x = -RANGE; x <= RANGE; x++) {
            for (int y = -RANGE; y <= RANGE; y++) {
                for (int z = -RANGE; z <= RANGE; z++) {
                    if (x * x + y * y + z * z <= RANGE * RANGE) {
                        AROUND.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        AROUND.sort(Comparator.comparingInt(pos -> pos.x * pos.x + pos.y * pos.y + pos.z * pos.z));
    }

    private final EntityBee bee;
    /** Flowers it couldn't get to, and until when it leaves them alone. */
    private final Map<BlockPos, Integer> unreachable = new HashMap<>();
    private int nextLook;
    private BlockPos flower;
    private MobPath path;
    private boolean running;
    private int ticks;
    private int ticksAtFlower;
    private int nextBuzz;
    private double offsetX;
    private double offsetZ;

    public BeePollinate(EntityBee bee) {
        this.bee = bee;
        setMutexBits(3);
    }

    public boolean isRunning() {
        return running;
    }

    public void stop() {
        running = false;
    }

    @Override
    public boolean shouldExecute() {
        if (bee.ticksExisted < nextLook || bee.hasNectar() || bee.isAngry() || bee.worldObj.isRaining()) {
            return false;
        }
        nextLook = bee.ticksExisted + 20
            + bee.getRNG()
                .nextInt(41);
        return findFlower();
    }

    private boolean findFlower() {
        World world = bee.worldObj;
        int x = MathHelper.floor_double(bee.posX);
        int y = MathHelper.floor_double(bee.posY);
        int z = MathHelper.floor_double(bee.posZ);
        if (!world.checkChunksExist(x - RANGE, y, z - RANGE, x + RANGE, y, z + RANGE)) {
            return false;
        }
        unreachable.values()
            .removeIf(until -> until < bee.ticksExisted);
        int paths = 0;
        for (BlockPos offset : AROUND) {
            if (!EntityBee.isFlower(world, x + offset.x, y + offset.y, z + offset.z)) {
                continue;
            }
            flower = new BlockPos(x + offset.x, y + offset.y, z + offset.z);
            if (unreachable.containsKey(flower)) {
                continue;
            }
            path = bee.findPathTo(flower, 1);
            if (path == null || path.arrives) {
                return path != null;
            }
            unreachable.put(flower, bee.ticksExisted + 600);
            if (++paths == PATHS_PER_LOOK) {
                return false;
            }
        }
        return false;
    }

    @Override
    public void startExecuting() {
        running = true;
        ticks = 0;
        ticksAtFlower = 0;
        nextBuzz = 0;
        bee.setFlower(flower);
        bee.getNavigator()
            .setPath(path, 1.2D);
    }

    @Override
    public boolean continueExecuting() {
        return running && ticks < GIVE_UP_AFTER
            && ticksAtFlower < TICKS_AT_FLOWER
            && flower.equals(bee.getFlower())
            && !bee.isAngry()
            && !bee.worldObj.isRaining();
    }

    @Override
    public void resetTask() {
        if (ticksAtFlower >= TICKS_AT_FLOWER) {
            bee.setNectar(true);
        } else if (ticks >= GIVE_UP_AFTER) {
            bee.setFlower(null);
        }
        running = false;
        nextLook = bee.ticksExisted + 200;
        bee.getNavigator()
            .clearPathEntity();
    }

    @Override
    public void updateTask() {
        ticks++;
        double x = flower.x + 0.5D;
        double y = flower.y + 0.6D;
        double z = flower.z + 0.5D;
        bee.getLookHelper()
            .setLookPosition(x, y, z, 30, 30);
        if (bee.getDistanceSq(x, y - bee.height / 2, z) > 1) {
            if (bee.getNavigator()
                .noPath()) {
                if (ticks % 20 == 0) {
                    path = bee.findPathTo(flower, 1);
                    bee.getNavigator()
                        .setPath(path, 1.2D);
                }
                if (path != null && path.arrives && path.isFinished()) {
                    // The path ends next to the flower, which can still be too far away
                    bee.getMoveHelper()
                        .setMoveTo(x, y, z, 0.35D);
                }
            }
            return;
        }
        bee.getNavigator()
            .clearPathEntity();
        if (bee.getRNG()
            .nextInt(25) == 0) {
            offsetX = (bee.getRNG()
                .nextDouble() - 0.5D) * 0.66D;
            offsetZ = (bee.getRNG()
                .nextDouble() - 0.5D) * 0.66D;
        }
        bee.getMoveHelper()
            .setMoveTo(x + offsetX, y, z + offsetZ, 0.35D);
        ticksAtFlower++;
        if (ticks >= nextBuzz && bee.getRNG()
            .nextFloat() < 0.05F) {
            nextBuzz = ticks + 60;
            bee.playSound(Reference.MCAssetVer + ":entity.bee.pollinate", 1, 1);
        }
    }
}
