package ganymedes01.etfuturum.mixins.early.elytra;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;

import ganymedes01.etfuturum.configuration.configs.ConfigFunctions;
import ganymedes01.etfuturum.elytra.ElytraFlight;
import ganymedes01.etfuturum.elytra.ElytraWings;
import ganymedes01.etfuturum.elytra.IElytraPlayer;
import ganymedes01.etfuturum.elytra.ILowPosePlayer;

@Mixin(EntityPlayer.class)
public abstract class MixinEntityPlayer extends EntityLivingBase implements IElytraPlayer {

    @Shadow
    public PlayerCapabilities capabilities;

    @Unique
    private int etfu$ticksElytraFlying;
    @Unique
    private boolean etfu$wasCreativeFlying;
    @Unique
    private final ElytraWings etfu$elytraWings = new ElytraWings();

    private MixinEntityPlayer(World world) {
        super(world);
    }

    @Override
    public boolean etfu$isElytraFlying() {
        return getFlag(ConfigFunctions.elytraDataWatcherFlag);
    }

    @Override
    public void etfu$setElytraFlying(boolean flying) {
        setFlag(ConfigFunctions.elytraDataWatcherFlag, flying);
    }

    @Override
    public int etfu$getTicksElytraFlying() {
        return etfu$ticksElytraFlying;
    }

    @Override
    public boolean etfu$wasCreativeFlying() {
        return etfu$wasCreativeFlying;
    }

    @Override
    public ElytraWings etfu$getElytraWings() {
        return etfu$elytraWings;
    }

    @Inject(method = "onUpdate", at = @At("HEAD"))
    private void etfu$beforeTick(CallbackInfo ci) {
        if (etfu$isElytraFlying() && (Object) this instanceof EntityPlayerMP player) {
            ElytraFlight.tickOnServer(player, this);
        }
    }

    @WrapWithCondition(
        method = "moveEntityWithHeading",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/EntityLivingBase;moveEntityWithHeading(FF)V",
            ordinal = 1))
    private boolean etfu$glideInstead(EntityLivingBase self, float strafe, float forward) {
        if (!etfu$isElytraFlying()) return true;
        ElytraFlight.move((EntityPlayer) (Object) this);
        return false;
    }

    @Inject(method = "onUpdate", at = @At("TAIL"))
    private void etfu$afterTick(CallbackInfo ci) {
        boolean gliding = etfu$isElytraFlying();
        etfu$ticksElytraFlying = gliding ? etfu$ticksElytraFlying + 1 : 0;
        etfu$wasCreativeFlying = capabilities.isFlying;
        if (worldObj.isRemote) {
            etfu$elytraWings.tick((EntityPlayer) (Object) this, gliding);
        }
        ((ILowPosePlayer) this).etfu$updateLowPose(gliding);
    }

    @Inject(method = "writeEntityToNBT", at = @At("TAIL"))
    private void etfu$saveElytraFlying(NBTTagCompound tag, CallbackInfo ci) {
        tag.setBoolean("FallFlying", etfu$isElytraFlying());
    }

    @Inject(method = "readEntityFromNBT", at = @At("TAIL"))
    private void etfu$loadElytraFlying(NBTTagCompound tag, CallbackInfo ci) {
        etfu$setElytraFlying(tag.getBoolean("FallFlying"));
    }
}
