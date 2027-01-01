package ganymedes01.etfuturum.items;

import java.util.Random;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.EnderTeleportEvent;

import ganymedes01.etfuturum.lib.Reference;

public class ItemChorusFruit extends BaseFood {

    /** Minecraft has 8. */
    private static final int RANGE = 32;
    private static final int TRIES = 16;
    private static final int PARTICLES = 128;

    public ItemChorusFruit() {
        super(4, 0.3F, false);
        setAlwaysEdible();
        setNames("chorus_fruit");
    }

    @Override
    public ItemStack onEaten(ItemStack stack, World world, EntityPlayer player) {
        ItemStack result = super.onEaten(stack, world, player);
        // Machines that eat as a fake player have no connection, which moving a player needs
        if (world instanceof WorldServer server && player instanceof EntityPlayerMP eater
            && eater.playerNetServerHandler != null) {
            teleport(server, eater);
        }
        return result;
    }

    private static void teleport(WorldServer world, EntityPlayer player) {
        for (int i = 0; i < TRIES; i++) {
            EnderTeleportEvent event = new EnderTeleportEvent(
                player,
                player.posX + randomOffset(world.rand),
                player.posY + randomOffset(world.rand),
                player.posZ + randomOffset(world.rand),
                0);
            if (MinecraftForge.EVENT_BUS.post(event)) continue;

            int y = findGround(world, event.targetX, event.targetY, event.targetZ) + 1;
            if (y > 0 && hasRoom(world, player, event.targetX, y, event.targetZ)) {
                moveTo(world, player, event.targetX, y, event.targetZ);
                return;
            }
        }
    }

    private static double randomOffset(Random random) {
        return (random.nextDouble() * 2 - 1) * RANGE;
    }

    /** The first block from there down that blocks movement, -1 if there is none or the chunk is not loaded. */
    private static int findGround(World world, double targetX, double targetY, double targetZ) {
        int x = MathHelper.floor_double(targetX);
        int y = MathHelper.floor_double(targetY);
        int z = MathHelper.floor_double(targetZ);
        // The player can stick out into the next chunk
        if (!world.checkChunksExist(x - 2, 0, z - 2, x + 2, 0, z + 2)) return -1;

        while (y >= 0 && !world.getBlock(x, y, z)
            .getMaterial()
            .blocksMovement()) {
            y--;
        }
        return y;
    }

    private static boolean hasRoom(World world, EntityPlayer player, double x, double y, double z) {
        AxisAlignedBB box = player.boundingBox
            .getOffsetBoundingBox(x - player.posX, y - player.boundingBox.minY, z - player.posZ);
        return world.getCollidingBoundingBoxes(player, box)
            .isEmpty() && !world.isAnyLiquid(box);
    }

    private static void moveTo(WorldServer world, EntityPlayer player, double x, double y, double z) {
        double oldX = player.posX;
        double oldY = player.boundingBox.minY;
        double oldZ = player.posZ;
        if (player.isRiding()) player.mountEntity(null);
        player.setPositionAndUpdate(x, y, z);
        player.fallDistance = 0;

        String sound = Reference.MCAssetVer + ":item.chorus_fruit.teleport";
        world.playSoundEffect(oldX, oldY, oldZ, sound, 1, 1);
        world.playSoundEffect(x, y, z, sound, 1, 1);

        for (int i = 0; i < PARTICLES; i++) {
            double way = i / (PARTICLES - 1D);
            // An amount of 0 is a single particle at exactly this place
            world.func_147487_a(
                "portal",
                oldX + (x - oldX) * way + (world.rand.nextDouble() - 0.5) * player.width,
                oldY + (y - oldY) * way + world.rand.nextDouble() * player.height,
                oldZ + (z - oldZ) * way + (world.rand.nextDouble() - 0.5) * player.width,
                0,
                0,
                0,
                0,
                0);
        }
    }
}
