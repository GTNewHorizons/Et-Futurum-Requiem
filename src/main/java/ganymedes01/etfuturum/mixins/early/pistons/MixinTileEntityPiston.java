package ganymedes01.etfuturum.mixins.early.pistons;

import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntityPiston;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import ganymedes01.etfuturum.pistons.IMovingBlock;
import ganymedes01.etfuturum.pistons.PistonGroupEntities;

@Mixin(TileEntityPiston.class)
public class MixinTileEntityPiston implements IMovingBlock {

    @Shadow
    private float progress;

    /** Null if vanilla moves the block, or if it was loaded while it moved. */
    @Unique
    private PistonGroupEntities etfu$groupEntities;

    @Override
    public void etfu$setGroupEntities(PistonGroupEntities entities) {
        etfu$groupEntities = entities;
    }

    @Override
    public boolean etfu$isInGroup() {
        return etfu$groupEntities != null;
    }

    /** Before vanilla pushes, because that also moves what has sunk into the block, and out of the reach of slime. */
    @Inject(method = "updateEntity", at = @At("HEAD"))
    private void etfu$moveEntities(CallbackInfo ci) {
        if (etfu$groupEntities == null) return;
        if (progress < 1) {
            etfu$groupEntities.moveTo(progress + 0.5);
        } else {
            etfu$groupEntities.arrive();
        }
    }

    /** Vanilla takes what it pushes for airborne, and then what slime throws would slide too far. */
    @WrapOperation(
        method = "func_145863_a",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;moveEntity(DDD)V"))
    private void etfu$pushEntity(Entity entity, double x, double y, double z, Operation<Void> original) {
        if (etfu$groupEntities != null && etfu$groupEntities.isLeftToClient(entity)) return;
        boolean onGround = entity.onGround;
        original.call(entity, x, y, z);
        if (etfu$groupEntities != null && y == 0) entity.onGround = onGround;
    }

    /** A short pulse puts the block down before it has arrived. */
    @Inject(method = "clearPistonTileEntity", at = @At("HEAD"))
    private void etfu$finishMovingEntities(CallbackInfo ci) {
        if (etfu$groupEntities != null) etfu$groupEntities.moveTo(1);
    }
}
