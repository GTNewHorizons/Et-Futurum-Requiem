package ganymedes01.etfuturum.entities;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityFireworkRocket;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.elytra.ElytraFlight;

/** The rocket a gliding player used. It stays with the player, is not drawn, and pushes for as long as it burns. */
public class EntityBoostingFireworkRocket extends EntityFireworkRocket {

    /** The entity id of the player, or one of the two values below. */
    private static final int PLAYER = 9;
    /** Not saved, so a loaded rocket has none and rises like a normal one. */
    private static final int NO_PLAYER = 0;
    private static final int PLAYER_IS_GONE = -1;

    public EntityBoostingFireworkRocket(World world) {
        super(world);
    }

    public EntityBoostingFireworkRocket(EntityPlayer player, ItemStack rocket) {
        super(player.worldObj, player.posX, player.boundingBox.minY, player.posZ, rocket);
        dataWatcher.updateObject(PLAYER, player.getEntityId());
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(PLAYER, NO_PLAYER);
    }

    @Override
    public void onUpdate() {
        int playerId = dataWatcher.getWatchableObjectInt(PLAYER);
        if (playerId > 0) {
            Entity player = worldObj.getEntityByID(playerId);
            if (player != null && player.isEntityAlive()) {
                follow(player);
            } else if (!worldObj.isRemote) {
                dataWatcher.updateObject(PLAYER, PLAYER_IS_GONE);
            }
        }
        super.onUpdate();
    }

    private void follow(Entity player) {
        if (ElytraFlight.isGliding(player)) {
            Vec3 look = player.getLookVec();
            player.motionX += look.xCoord * 0.1D + (look.xCoord * 1.5D - player.motionX) * 0.5D;
            player.motionY += look.yCoord * 0.1D + (look.yCoord * 1.5D - player.motionY) * 0.5D;
            player.motionZ += look.zCoord * 0.1D + (look.zCoord * 1.5D - player.motionZ) * 0.5D;
        }
        // Where the player was a tick ago, or the sparks would be in front of the first person camera.
        // They appear 0.3 below the rocket.
        double feet = player.boundingBox.minY - player.posY + player.prevPosY;
        setPosition(player.prevPosX, feet + 0.3D, player.prevPosZ);
    }

    @Override
    public void moveEntity(double x, double y, double z) {
        if (dataWatcher.getWatchableObjectInt(PLAYER) == NO_PLAYER) {
            super.moveEntity(x, y, z);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean isInRangeToRenderDist(double distance) {
        return false;
    }
}
