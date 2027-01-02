package ganymedes01.etfuturum.entities;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import ganymedes01.etfuturum.lib.Reference;

public class EntityHusk extends EntityZombie {

    /*
     * We set this to true to force the brightness to be 0 in onLivingUpdate so the husk does not burn.
     * It is set back to false after onLivingUpdate, which is nested in onUpdate, so it will not affect
     * what other code sees when it gets the entity brightness.
     */
    private boolean ignoreSunlight;

    public EntityHusk(World world) {
        super(world);
    }

    @Override
    public boolean attackEntityAsMob(final Entity entity) {
        final boolean flag = super.attackEntityAsMob(entity);
        if (flag) {
            final int i = this.worldObj.difficultySetting.getDifficultyId();
            ((EntityLivingBase) entity).addPotionEffect(new PotionEffect(Potion.hunger.id, 140 * i, 0));
        }
        return flag;
    }

    @Override
    public void onLivingUpdate() {
        ignoreSunlight = true;
        super.onLivingUpdate();
        ignoreSunlight = false;
    }

    @Override
    public float getBrightness(float p_70013_1_) {
        return ignoreSunlight ? 0F : super.getBrightness(p_70013_1_);
    }

    @Override
    protected String getLivingSound() {
        return Reference.MCAssetVer + ":entity.husk.ambient";
    }

    @Override
    protected String getHurtSound() {
        return Reference.MCAssetVer + ":entity.husk.hurt";
    }

    @Override
    protected String getDeathSound() {
        return Reference.MCAssetVer + ":entity.husk.death";
    }

    /**
     * MCP name: {@code playStepSound}
     */
    @Override
    protected void func_145780_a(final int x, final int y, final int z, final Block blockIn) {
        this.playSound(Reference.MCAssetVer + ":entity.husk.step", 0.15f, 1.0f);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return ModEntityList.getEggFromEntity(this);
    }
}
