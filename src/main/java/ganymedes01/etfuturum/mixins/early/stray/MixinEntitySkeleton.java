package ganymedes01.etfuturum.mixins.early.stray;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import ganymedes01.etfuturum.entities.EntityStray;

@Mixin(EntitySkeleton.class)
public class MixinEntitySkeleton {

    @WrapOperation(
        method = "attackEntityWithRangedAttack",
        at = @At(value = "NEW", target = "net/minecraft/entity/projectile/EntityArrow"))
    private EntityArrow etfuturum$createStrayArrow(World world, EntityLivingBase shooter, EntityLivingBase target,
        float speed, float spread, Operation<EntityArrow> original) {
        if ((Object) this instanceof EntityStray stray) return stray.createArrow(target, speed, spread);
        return original.call(world, shooter, target, speed, spread);
    }

    /** In the Nether, 0 means it does not become a wither skeleton. */
    @ModifyExpressionValue(
        method = "onSpawnWithEgg",
        at = @At(value = "INVOKE", target = "Ljava/util/Random;nextInt(I)I", remap = false))
    private int etfuturum$keepStrayNormal(int original) {
        return (Object) this instanceof EntityStray ? 0 : original;
    }
}
