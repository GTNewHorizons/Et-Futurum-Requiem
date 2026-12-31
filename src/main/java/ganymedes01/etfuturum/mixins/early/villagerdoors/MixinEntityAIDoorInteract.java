package ganymedes01.etfuturum.mixins.early.villagerdoors;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.ai.EntityAIDoorInteract;
import net.minecraft.entity.ai.EntityAIOpenDoor;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Blocks;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

@Mixin(EntityAIDoorInteract.class)
public abstract class MixinEntityAIDoorInteract {

    @Shadow
    protected EntityLiving theEntity;

    /**
     * Vanilla only finds oak doors. Lets villagers open every other door too, except iron ones.
     */
    @ModifyReturnValue(method = "func_151503_a", at = @At("RETURN"))
    private BlockDoor etfuturum$findOtherDoors(BlockDoor door, int x, int y, int z) {
        if (door == null && theEntity instanceof EntityVillager && (Object) this instanceof EntityAIOpenDoor) {
            Block block = theEntity.worldObj.getBlock(x, y, z);
            if (block instanceof BlockDoor && block != Blocks.iron_door) {
                return (BlockDoor) block;
            }
        }
        return door;
    }
}
