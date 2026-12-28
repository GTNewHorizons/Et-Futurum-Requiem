package ganymedes01.etfuturum.entities;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import ganymedes01.etfuturum.ModItems;
import ganymedes01.etfuturum.lib.Reference;

public class EntityStray extends EntitySkeleton {

    private static final String SOUND = Reference.MCAssetVer + ":entity.stray.";
    /** Damage value of an arrow of slowness, gives its colour and its name. */
    private static final int ARROW_TYPE = 8202;
    private static final int ARROW_EFFECT_TICKS = 600;

    public EntityStray(World world) {
        super(world);
    }

    /** Never a wither skeleton, whatever an old save says. */
    @Override
    public void setSkeletonType(int type) {
        super.setSkeletonType(0);
    }

    /** Vanilla's attack shoots this one instead of a plain arrow, see MixinEntitySkeleton. */
    public EntityArrow createArrow(EntityLivingBase target, float speed, float spread) {
        NBTTagList effects = new NBTTagList();
        effects.appendTag(
            new PotionEffect(Potion.moveSlowdown.id, ARROW_EFFECT_TICKS)
                .writeCustomPotionEffectToNBT(new NBTTagCompound()));
        ItemStack stack = ModItems.TIPPED_ARROW.newItemStack(1, ARROW_TYPE);
        stack.setTagInfo("CustomPotionEffects", effects);

        EntityTippedArrow arrow = new EntityTippedArrow(worldObj, this, target, speed, spread);
        arrow.setArrow(stack);
        return arrow;
    }

    @Override
    protected void dropFewItems(boolean killedByPlayer, int looting) {
        super.dropFewItems(killedByPlayer, looting);
        if (killedByPlayer && ModItems.TIPPED_ARROW.isEnabled() && rand.nextInt(2 + looting) > 0) {
            entityDropItem(ModItems.TIPPED_ARROW.newItemStack(1, ARROW_TYPE), 0F);
        }
    }

    @Override
    protected String getLivingSound() {
        return SOUND + "ambient";
    }

    @Override
    protected String getHurtSound() {
        return SOUND + "hurt";
    }

    @Override
    protected String getDeathSound() {
        return SOUND + "death";
    }

    /** Step sound */
    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {
        playSound(SOUND + "step", 0.15F, 1F);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return ModEntityList.getEggFromEntity(this);
    }
}
