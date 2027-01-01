package ganymedes01.etfuturum.mixins.early.elytra.lowpose;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import ganymedes01.etfuturum.elytra.ILowPosePlayer;

/** Hitbox and eye height of a low player. */
@Mixin(EntityPlayer.class)
public abstract class MixinEntityPlayer extends EntityLivingBase implements ILowPosePlayer {

    @Unique
    private static final float ETFU$WIDTH = 0.6F;
    @Unique
    private static final float ETFU$LOW_HEIGHT = 0.6F;
    @Unique
    private static final float ETFU$NORMAL_HEIGHT = 1.8F;
    /** From 1.62 to 0.4 above the feet. */
    @Unique
    private static final float ETFU$EYE_DROP = 1.22F;

    @Unique
    private boolean etfu$low;
    @Unique
    private float etfu$eyeDrop;
    @Unique
    private float etfu$previousEyeDrop;

    private MixinEntityPlayer(World world) {
        super(world);
    }

    @Shadow
    public abstract boolean isPlayerSleeping();

    @Override
    public void etfu$updateLowPose(boolean low) {
        if (isPlayerSleeping() || !isEntityAlive()) {
            etfu$low = false; // They have a hitbox of their own
        } else if (low || etfu$low) {
            // Every tick, because Galacticraft sets the height of the client's own player every tick
            setSize(ETFU$WIDTH, ETFU$LOW_HEIGHT);
            etfu$low = low || !etfu$hasRoomToStand();
            if (!etfu$low) {
                setSize(ETFU$WIDTH, ETFU$NORMAL_HEIGHT);
            }
        }

        float goal = etfu$low ? ETFU$EYE_DROP : 0;
        etfu$previousEyeDrop = etfu$eyeDrop;
        etfu$eyeDrop = worldObj.isRemote ? (etfu$eyeDrop + goal) / 2 : goal;
    }

    @Unique
    private boolean etfu$hasRoomToStand() {
        // Other players on a client have noClip, and their position is not exact enough to look for room
        return noClip || worldObj
            .getCollidingBoundingBoxes(
                this,
                boundingBox.addCoord(0, ETFU$NORMAL_HEIGHT - height, 0)
                    .contract(0.001D, 0.001D, 0.001D))
            .isEmpty();
    }

    @Override
    public float etfu$getEyeDrop(float partialTicks) {
        return etfu$previousEyeDrop + (etfu$eyeDrop - etfu$previousEyeDrop) * partialTicks;
    }

    @ModifyReturnValue(method = "getEyeHeight", at = @At("RETURN"))
    private float etfu$lowerEyes(float eyeHeight) {
        return eyeHeight - etfu$eyeDrop;
    }
}
