package ganymedes01.etfuturum.mixins.early.boundedparticles.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;

/**
 * Makes block break particles start inside the shape of the block, with fewer particles for a smaller shape.
 */
@Mixin(EffectRenderer.class)
public abstract class MixinEffectRenderer {

    @Shadow
    protected World worldObj;

    @WrapWithCondition(
        method = "addBlockDestroyEffects",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/particle/EffectRenderer;addEffect(Lnet/minecraft/client/particle/EntityFX;)V"))
    private boolean etfu$fitToShape(EffectRenderer instance, EntityFX particle, int x, int y, int z, Block block,
        int meta, @Share("boxes") LocalRef<List<AxisAlignedBB>> boxesRef) {
        List<AxisAlignedBB> boxes = boxesRef.get();
        if (boxes == null) {
            boxes = etfu$getBoxes(x, y, z, block);
            boxesRef.set(boxes);
        }
        if (boxes.isEmpty()) {
            return true;
        }

        int wantedParticles = 0;
        for (AxisAlignedBB box : boxes) {
            wantedParticles += etfu$countParticles(box);
        }
        // pick a box by its share of the particles, or none when the shape wants fewer than the 64 of vanilla
        int roll = worldObj.rand.nextInt(Math.max(64, wantedParticles));
        for (AxisAlignedBB box : boxes) {
            roll -= etfu$countParticles(box);
            if (roll < 0) {
                particle.setPosition(
                    box.minX + (particle.posX - x) * Math.min(1, box.maxX - box.minX),
                    box.minY + (particle.posY - y) * Math.min(1, box.maxY - box.minY),
                    box.minZ + (particle.posZ - z) * Math.min(1, box.maxZ - box.minZ));
                return true;
            }
        }
        return false;
    }

    @Unique
    private List<AxisAlignedBB> etfu$getBoxes(int x, int y, int z, Block block) {
        List<AxisAlignedBB> boxes = new ArrayList<>();
        try {
            block.addCollisionBoxesToList(
                worldObj,
                x,
                y,
                z,
                AxisAlignedBB.getBoundingBox(x, y, z, x + 1D, y + 1D, z + 1D),
                boxes,
                null);
        } catch (NullPointerException e) {
            // thrown by a block that needs the entity, which is null here. Drop any boxes it added first
            boxes.clear();
        }
        if (boxes.isEmpty()) {
            AxisAlignedBB selectedBox = block.getSelectedBoundingBoxFromPool(worldObj, x, y, z);
            if (selectedBox != null) {
                boxes.add(selectedBox);
            }
        }
        return boxes;
    }

    @Unique
    private static int etfu$countParticles(AxisAlignedBB box) {
        return etfu$getSteps(box.maxX - box.minX) * etfu$getSteps(box.maxY - box.minY)
            * etfu$getSteps(box.maxZ - box.minZ);
    }

    @Unique
    private static int etfu$getSteps(double size) {
        return MathHelper.clamp_int(MathHelper.ceiling_double_int(size * 4), 2, 4);
    }
}
