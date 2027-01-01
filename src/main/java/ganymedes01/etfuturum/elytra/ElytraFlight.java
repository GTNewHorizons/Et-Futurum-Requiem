package ganymedes01.etfuturum.elytra;

import net.minecraft.block.Block;
import net.minecraft.block.BlockVine;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import ganymedes01.etfuturum.blocks.BaseCaveVines;
import ganymedes01.etfuturum.blocks.BlockTwistingVines;
import ganymedes01.etfuturum.blocks.BlockWeepingVines;
import ganymedes01.etfuturum.configuration.configs.ConfigMixins;
import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.items.equipment.ItemArmorElytra;
import ganymedes01.etfuturum.potion.ModPotions;

/** The rules and the movement of gliding with an elytra. {@link IElytraPlayer} holds the state. */
public class ElytraFlight {

    public static final DamageSource FLY_INTO_WALL = new DamageSource("flyIntoWall").setDamageBypassesArmor();

    private static final int TICKS_PER_USE = 20;

    public static boolean isGliding(Entity entity) {
        return entity instanceof IElytraPlayer player && player.etfu$isElytraFlying();
    }

    public static double getSpeedSquared(Entity entity) {
        return entity.motionX * entity.motionX + entity.motionY * entity.motionY + entity.motionZ * entity.motionZ;
    }

    /**
     * The player pressed jump. The client asks this for itself and starts at once, the server then decides.
     *
     * @return whether the player glides now
     */
    public static boolean tryTakeOff(EntityPlayer player) {
        if (!(player instanceof IElytraPlayer glider) || glider.etfu$isElytraFlying()
            || glider.etfu$wasCreativeFlying()
            || player.isOnLadder()
            || !canGlide(player)
            || Utils.badBetterFPSAlgorithm()) {
            return false;
        }
        if (!ConfigMixins.enableNewElytraTakeoffLogic && player.motionY >= 0) return false;
        glider.etfu$setElytraFlying(true);
        return true;
    }

    /** Before a gliding player moves on the server. {@code onGround} is still what the client reported. */
    public static void tickOnServer(EntityPlayerMP player, IElytraPlayer glider) {
        if (!canGlide(player) || player.isOnLadder() && !isInVines(player)) {
            glider.etfu$setElytraFlying(false);
            return;
        }
        if ((glider.etfu$getTicksElytraFlying() + 1) % TICKS_PER_USE == 0) {
            ItemArmorElytra.getElytra(player)
                .damageItem(1, player);
        }
        player.playerNetServerHandler.floatingTickCount = 0;
    }

    private static boolean canGlide(EntityPlayer player) {
        ItemStack wings = ItemArmorElytra.getElytra(player);
        return wings != null && !ItemArmorElytra.isBroken(wings)
            && player.isEntityAlive()
            && !player.onGround
            && !player.isRiding()
            && !player.capabilities.isFlying
            && !player.worldObj.isMaterialInBB(player.boundingBox, Material.water)
            && !player.worldObj.isMaterialInBB(player.boundingBox, Material.lava)
            && (ModPotions.levitation == null || !player.isPotionActive(ModPotions.levitation));
    }

    private static boolean isInVines(EntityPlayer player) {
        Block block = player.worldObj.getBlock(
            MathHelper.floor_double(player.posX),
            MathHelper.floor_double(player.boundingBox.minY),
            MathHelper.floor_double(player.posZ));
        return block instanceof BlockVine || block instanceof BaseCaveVines
            || block instanceof BlockWeepingVines
            || block instanceof BlockTwistingVines;
    }

    /** One tick of gliding, in place of walking and falling. */
    public static void move(EntityPlayer player) {
        // Before the movement: landing sets motionY to 0, and a steep dive should still hurt
        if (player.motionY > -0.5D && player.fallDistance > 1) {
            player.fallDistance = 1;
        }
        double startSpeed = getFlatSpeed(player);
        updateMotion(player, startSpeed);
        player.moveEntity(player.motionX, player.motionY, player.motionZ);
        if (!player.worldObj.isRemote && player.isCollidedHorizontally) {
            hitWall(player, startSpeed - getFlatSpeed(player));
        }
        updateLimbSwing(player);
    }

    private static double getFlatSpeed(EntityPlayer player) {
        return Math.sqrt(player.motionX * player.motionX + player.motionZ * player.motionZ);
    }

    private static void updateMotion(EntityPlayer player, double startSpeed) {
        Vec3 look = player.getLookVec();
        // Both 1 when looking level and 0 when looking straight up or down
        double flatLook = Math.sqrt(look.xCoord * look.xCoord + look.zCoord * look.zCoord);
        double lift = flatLook * flatLook;

        player.motionY += 0.06D * lift - 0.08D;

        if (flatLook > 0.001D) {
            double lookX = look.xCoord / flatLook;
            double lookZ = look.zCoord / flatLook;

            // Sinking makes the player faster
            if (player.motionY < 0) {
                double gained = -player.motionY * 0.1D * lift;
                player.motionX += lookX * gained;
                player.motionY += gained;
                player.motionZ += lookZ * gained;
            }

            // Looking up turns speed into height
            if (look.yCoord > 0) {
                double lost = startSpeed * look.yCoord * 0.04D;
                player.motionX -= lookX * lost;
                player.motionY += lost * 3.2D;
                player.motionZ -= lookZ * lost;
            }

            // Steering
            player.motionX += (lookX * startSpeed - player.motionX) * 0.1D;
            player.motionZ += (lookZ * startSpeed - player.motionZ) * 0.1D;
        }

        player.motionX *= 0.99D;
        player.motionY *= 0.98D;
        player.motionZ *= 0.99D;
    }

    private static void hitWall(EntityPlayer player, double lostSpeed) {
        float damage = (float) (lostSpeed * 10 - 3);
        if (damage > 0) {
            String size = (int) damage > 4 ? "big" : "small";
            player.worldObj.playSoundAtEntity(player, "game.player.hurt.fall." + size, 1, 1);
            player.attackEntityFrom(FLY_INTO_WALL, damage);
        }
    }

    /** The movement that gliding replaces also counts how much arms and legs swing. */
    private static void updateLimbSwing(EntityPlayer player) {
        double x = player.posX - player.prevPosX;
        double z = player.posZ - player.prevPosZ;
        float swing = Math.min(MathHelper.sqrt_double(x * x + z * z) * 4, 1);
        player.prevLimbSwingAmount = player.limbSwingAmount;
        player.limbSwingAmount += (swing - player.limbSwingAmount) * 0.4F;
        player.limbSwing += player.limbSwingAmount;
    }
}
