package ganymedes01.etfuturum.mixins.early.zombievillager;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import ganymedes01.etfuturum.entities.EntityZombieVillager;

@Mixin(EntityZombie.class)
public class MixinEntityZombie {

    @WrapOperation(
        method = "onKillEntity",
        at = @At(value = "NEW", target = "net/minecraft/entity/monster/EntityZombie"))
    private EntityZombie etfuturum$infectVillager(World world, Operation<EntityZombie> original,
        EntityLivingBase killed) {
        return new EntityZombieVillager((EntityVillager) killed);
    }

    /** Vanilla makes some of them babies or chicken riders unless it gets some data. */
    @ModifyArg(
        method = "onKillEntity",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/monster/EntityZombie;onSpawnWithEgg(Lnet/minecraft/entity/IEntityLivingData;)Lnet/minecraft/entity/IEntityLivingData;"))
    private IEntityLivingData etfuturum$keepAge(IEntityLivingData data) {
        return new IEntityLivingData() {};
    }

    @Inject(
        method = "convertToVillager",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/World;spawnEntityInWorld(Lnet/minecraft/entity/Entity;)Z"))
    private void etfuturum$cureVillager(CallbackInfo ci, @Local EntityVillager villager) {
        if ((Object) this instanceof EntityZombieVillager zombie) zombie.onCured(villager);
    }
}
