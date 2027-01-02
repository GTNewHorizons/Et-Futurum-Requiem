package ganymedes01.etfuturum.entities.ai;

import java.util.Random;

import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import ganymedes01.etfuturum.entities.EntityFox;

/** Goes to a dark spot under a roof by day and in thunderstorms. */
public class EntityAIFoxShelter extends EntityAIBase {

    private final EntityFox fox;
    private int nextSearch;
    private PathEntity path;

    public EntityAIFoxShelter(EntityFox fox) {
        this.fox = fox;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        if (fox.getAttackTarget() != null) return false;
        if (!fox.worldObj.isThundering()) {
            if (!fox.worldObj.isDaytime() || fox.ticksExisted < nextSearch) return false;
            nextSearch = fox.ticksExisted + 100
                + fox.getRNG()
                    .nextInt(100);
        }
        return fox.isUnderSky() && findPath();
    }

    private boolean findPath() {
        World world = fox.worldObj;
        Random rand = fox.getRNG();
        for (int i = 0; i < 10; i++) {
            int x = MathHelper.floor_double(fox.posX) + rand.nextInt(21) - 10;
            int y = MathHelper.floor_double(fox.posY) + rand.nextInt(7) - 3;
            int z = MathHelper.floor_double(fox.posZ) + rand.nextInt(21) - 10;
            if (!isShady(x, y, z) || world.getBlock(x, y, z)
                .getMaterial()
                .blocksMovement()) continue;

            path = fox.getNavigator()
                .getPathToXYZ(x, y, z);
            PathPoint end = path == null ? null : path.getFinalPathPoint();
            return end != null && isShady(end.xCoord, end.yCoord, end.zCoord);
        }
        return false;
    }

    private boolean isShady(int x, int y, int z) {
        return !fox.worldObj.canBlockSeeTheSky(x, y, z) && fox.isDark(x, y, z);
    }

    @Override
    public boolean continueExecuting() {
        return !fox.getNavigator()
            .noPath();
    }

    @Override
    public void startExecuting() {
        fox.getNavigator()
            .setPath(path, 1.25D);
    }
}
