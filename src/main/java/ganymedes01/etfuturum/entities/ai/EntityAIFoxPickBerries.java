package ganymedes01.etfuturum.entities.ai;

import java.util.Random;

import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.ModItems;
import ganymedes01.etfuturum.entities.EntityFox;
import ganymedes01.etfuturum.lib.Reference;

/** Walks to a ripe berry bush and picks it. */
public class EntityAIFoxPickBerries extends EntityAIBase {

    private static final int RANGE = 11;
    private static final int DEPTH = 2;

    private final EntityFox fox;
    private int nextSearch;
    private int bushX, bushY, bushZ;
    private int ticks;
    private int ticksAtBush;

    public EntityAIFoxPickBerries(EntityFox fox) {
        this.fox = fox;
        setMutexBits(1);
        delay();
    }

    private void delay() {
        nextSearch = fox.ticksExisted + 200
            + fox.getRNG()
                .nextInt(200);
    }

    @Override
    public boolean shouldExecute() {
        if (fox.ticksExisted < nextSearch) return false;
        if (ModBlocks.SWEET_BERRY_BUSH.isEnabled() && fox.canGrief() && findBush()) return true;
        delay();
        return false;
    }

    /** Finds the closest ripe bush. */
    private boolean findBush() {
        int foxX = MathHelper.floor_double(fox.posX);
        int foxY = MathHelper.floor_double(fox.posY);
        int foxZ = MathHelper.floor_double(fox.posZ);
        double closest = Double.MAX_VALUE;
        for (int x = foxX - RANGE; x <= foxX + RANGE; x++) {
            for (int z = foxZ - RANGE; z <= foxZ + RANGE; z++) {
                for (int y = foxY - DEPTH; y <= foxY; y++) {
                    double distance = fox.getDistanceSq(x + 0.5D, y, z + 0.5D);
                    if (distance < closest && isRipe(x, y, z)) {
                        closest = distance;
                        bushX = x;
                        bushY = y;
                        bushZ = z;
                    }
                }
            }
        }
        return closest < Double.MAX_VALUE;
    }

    private boolean isRipe(int x, int y, int z) {
        return fox.worldObj.getBlock(x, y, z) == ModBlocks.SWEET_BERRY_BUSH.get()
            && fox.worldObj.getBlockMetadata(x, y, z) >= 2;
    }

    @Override
    public boolean continueExecuting() {
        return ticks < 1200 && isRipe(bushX, bushY, bushZ);
    }

    @Override
    public void startExecuting() {
        ticks = 0;
        ticksAtBush = 0;
    }

    @Override
    public void resetTask() {
        delay();
        fox.getNavigator()
            .clearPathEntity();
    }

    @Override
    public void updateTask() {
        if (fox.getDistanceSq(bushX + 0.5D, bushY, bushZ + 0.5D) <= 2D * 2D) {
            fox.getNavigator()
                .clearPathEntity();
            if (++ticksAtBush >= 40) {
                pick();
            }
        } else {
            if (ticks % 40 == 0) {
                fox.getNavigator()
                    .tryMoveToXYZ(bushX + 0.5D, bushY, bushZ + 0.5D, 1.2D);
            }
            if (fox.getRNG()
                .nextInt(20) == 0) {
                fox.playFoxSound("sniff");
            }
        }
        ticks++;
    }

    private void pick() {
        World world = fox.worldObj;
        Random rand = fox.getRNG();
        int count = 1 + rand.nextInt(2) + (world.getBlockMetadata(bushX, bushY, bushZ) == 3 ? 1 : 0);
        ItemStack berries = ModItems.SWEET_BERRIES.newItemStack(count);
        if (fox.getHeldItem() == null) {
            fox.holdItem(berries.splitStack(1));
        }
        fox.entityDropItem(berries, 0F); // does nothing if the mouth took the only one
        world.setBlockMetadataWithNotify(bushX, bushY, bushZ, 1, 2);
        world.playSoundEffect(
            bushX + 0.5D,
            bushY + 0.5D,
            bushZ + 0.5D,
            Reference.MCAssetVer + ":block.sweet_berry_bush.pick_berries",
            1F,
            0.8F + rand.nextFloat() * 0.4F);
    }
}
