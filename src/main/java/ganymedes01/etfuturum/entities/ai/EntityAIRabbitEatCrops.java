package ganymedes01.etfuturum.entities.ai;

import net.minecraft.block.Block;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import ganymedes01.etfuturum.entities.EntityRabbit;

/**
 * Now and then looks for a ripe carrot crop. It eats a growth stage of it if it is next to it, otherwise it only goes
 * there, and eats if it is still there the next time it looks.
 */
public class EntityAIRabbitEatCrops extends EntityAIBase {

    private static final int RANGE = 16;
    private static final int RIPE = 7;

    private final EntityRabbit rabbit;
    private final double speed;
    private int nextLook;
    private int cropX, cropY, cropZ;

    public EntityAIRabbitEatCrops(EntityRabbit rabbit, double speed) {
        this.rabbit = rabbit;
        this.speed = speed;
        setMutexBits(1);
        delay();
    }

    private void delay() {
        nextLook = rabbit.ticksExisted + 200
            + rabbit.getRNG()
                .nextInt(200);
    }

    @Override
    public boolean shouldExecute() {
        if (rabbit.ticksExisted < nextLook) return false;
        delay();
        return rabbit.isHungry() && rabbit.worldObj.getGameRules()
            .getGameRuleBooleanValue("mobGriefing") && findCrop();
    }

    /** Finds the closest ripe crop in the loaded chunks. */
    private boolean findCrop() {
        int rabbitX = MathHelper.floor_double(rabbit.posX);
        int rabbitY = MathHelper.floor_double(rabbit.posY);
        int rabbitZ = MathHelper.floor_double(rabbit.posZ);
        double closest = Double.MAX_VALUE;
        for (int x = rabbitX - RANGE; x <= rabbitX + RANGE; x++) {
            for (int z = rabbitZ - RANGE; z <= rabbitZ + RANGE; z++) {
                if (!rabbit.worldObj.blockExists(x, 0, z)) continue;
                for (int y = rabbitY - 1; y <= rabbitY + 1; y++) {
                    double distance = distanceSqTo(x, y, z);
                    if (distance < closest && isRipeCrop(x, y, z)) {
                        closest = distance;
                        cropX = x;
                        cropY = y;
                        cropZ = z;
                    }
                }
            }
        }
        return closest < Double.MAX_VALUE;
    }

    private double distanceSqTo(int x, int y, int z) {
        return rabbit.getDistanceSq(x + 0.5D, y, z + 0.5D);
    }

    private boolean isRipeCrop(int x, int y, int z) {
        World world = rabbit.worldObj;
        return world.getBlock(x, y, z) == Blocks.carrots && world.getBlockMetadata(x, y, z) == RIPE
            && world.getBlock(x, y - 1, z) == Blocks.farmland;
    }

    @Override
    public void startExecuting() {
        if (distanceSqTo(cropX, cropY, cropZ) < 1D) {
            World world = rabbit.worldObj;
            world.playAuxSFX(2001, cropX, cropY, cropZ, Block.getIdFromBlock(Blocks.carrots) + (RIPE << 12));
            world.setBlockMetadataWithNotify(cropX, cropY, cropZ, RIPE - 1, 2);
            rabbit.onCarrotEaten();
            nextLook = rabbit.ticksExisted + 20;
        } else {
            rabbit.getNavigator()
                .tryMoveToXYZ(cropX, cropY, cropZ, speed);
        }
    }

    @Override
    public boolean continueExecuting() {
        return !rabbit.getNavigator()
            .noPath();
    }
}
