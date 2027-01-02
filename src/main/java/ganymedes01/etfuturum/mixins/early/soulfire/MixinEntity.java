package ganymedes01.etfuturum.mixins.early.soulfire;

import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import ganymedes01.etfuturum.ducks.ISoulFireInfo;

@Mixin(Entity.class)
public abstract class MixinEntity {

    @Shadow
    public World worldObj;

    @Shadow
    @Final
    public AxisAlignedBB boundingBox;

    @ModifyArg(
        method = "dealFireDamage",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;attackEntityFrom(Lnet/minecraft/util/DamageSource;F)Z"),
        index = 1)
    private float dealSoulFireDamage(float amount) {
        return etfuturum$touchesSoulFire() ? amount * 2 : amount;
    }

    @Unique
    private boolean etfuturum$touchesSoulFire() {
        // The same slightly smaller box that vanilla looks for fire in
        AxisAlignedBB box = boundingBox.contract(0.001D, 0.001D, 0.001D);
        int maxX = MathHelper.floor_double(box.maxX);
        int maxY = MathHelper.floor_double(box.maxY);
        int maxZ = MathHelper.floor_double(box.maxZ);
        for (int x = MathHelper.floor_double(box.minX); x <= maxX; x++) {
            for (int z = MathHelper.floor_double(box.minZ); z <= maxZ; z++) {
                for (int y = MathHelper.floor_double(box.minY); y <= maxY; y++) {
                    if (worldObj.blockExists(x, y, z) && worldObj.getBlock(x, y, z) instanceof ISoulFireInfo fire
                        && fire.isSoulFire(worldObj, x, y, z)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
