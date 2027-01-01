package ganymedes01.etfuturum.entities;

import java.util.ArrayList;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityMooshroom;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.ModItems;
import ganymedes01.etfuturum.items.ItemSuspiciousStew;
import ganymedes01.etfuturum.lib.Reference;

/** Keeps the effect of its last flower in getEntityData(), under the same names as the stew. */
public class EntityBrownMooshroom extends EntityMooshroom {

    private static final int DEFAULT_EFFECT_TICKS = 160;

    public EntityBrownMooshroom(World world) {
        super(world);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (held != null && !isChild() && ModItems.SUSPICIOUS_STEW.isEnabled()) {
            PotionEffect flower = EtFuturum.getSuspiciousStewEffect(held);
            if (flower != null) {
                if (!worldObj.isRemote) feed(player, held, flower);
                return true;
            }
            if (held.getItem() == Items.bowl) {
                // Only the server knows which stew it will be
                if (worldObj.isRemote) return true;
                if (hasEffect()) {
                    giveSuspiciousStew(player, held);
                    return true;
                }
            }
        }
        return super.interact(player);
    }

    private boolean hasEffect() {
        // Older versions saved 0 when there was no flower
        return getEntityData().getByte(ItemSuspiciousStew.stewEffect) != 0;
    }

    private void feed(EntityPlayer player, ItemStack flower, PotionEffect effect) {
        if (hasEffect()) {
            spawnParticles("smoke", 2, 0D);
            return;
        }
        getEntityData().setByte(ItemSuspiciousStew.stewEffect, (byte) effect.getPotionID());
        getEntityData().setInteger(ItemSuspiciousStew.stewEffectDuration, effect.getDuration());
        if (!player.capabilities.isCreativeMode) flower.stackSize--;
        // This particle takes its colour instead of a speed, this is white
        spawnParticles("mobSpell", 4, 1D);
        playSound(Reference.MCAssetVer + ":entity.mooshroom.eat", 2F, 1F);
    }

    private void spawnParticles(String name, int count, double speed) {
        for (int i = 0; i < count; i++) {
            double x = posX + (rand.nextDouble() - 0.5D) * width;
            double y = posY + (0.5D + rand.nextDouble() * 0.5D) * height;
            double z = posZ + (rand.nextDouble() - 0.5D) * width;
            // An amount of 0 is one particle with exactly this speed
            ((WorldServer) worldObj).func_147487_a(name, x, y, z, 0, speed, speed, speed, 1D);
        }
    }

    private void giveSuspiciousStew(EntityPlayer player, ItemStack bowls) {
        NBTTagCompound data = getEntityData();
        NBTTagCompound effect = new NBTTagCompound();
        effect.setByte(ItemSuspiciousStew.stewEffect, data.getByte(ItemSuspiciousStew.stewEffect));
        effect.setInteger(
            ItemSuspiciousStew.stewEffectDuration,
            data.hasKey(ItemSuspiciousStew.stewEffectDuration) ? data.getInteger(ItemSuspiciousStew.stewEffectDuration)
                : DEFAULT_EFFECT_TICKS);
        data.removeTag(ItemSuspiciousStew.stewEffect);
        data.removeTag(ItemSuspiciousStew.stewEffectDuration);

        NBTTagList effects = new NBTTagList();
        effects.appendTag(effect);
        ItemStack stew = ModItems.SUSPICIOUS_STEW.newItemStack();
        stew.setTagInfo(ItemSuspiciousStew.effectsList, effects);

        if (!player.capabilities.isCreativeMode && --bowls.stackSize <= 0) {
            player.inventory.setInventorySlotContents(player.inventory.currentItem, stew);
        } else if (!player.inventory.addItemStackToInventory(stew)) {
            player.entityDropItem(stew, 0F);
        }
    }

    @Override
    public ArrayList<ItemStack> onSheared(ItemStack shears, IBlockAccess world, int x, int y, int z, int fortune) {
        replace(this, new EntityCow(worldObj));
        playSound("mob.sheep.shear", 1F, 1F);
        ArrayList<ItemStack> drops = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            drops.add(new ItemStack(Blocks.brown_mushroom));
        }
        return drops;
    }

    /** The new cow gets everything that is saved, so also the name, the age and the health. */
    public static void replace(EntityMooshroom old, EntityCow replacement) {
        replacement.copyDataFrom(old, true);
        replacement.renderYawOffset = old.renderYawOffset;
        old.setDead();
        old.worldObj.spawnEntityInWorld(replacement);
        // Otherwise it finds the lead by itself, but without telling the players
        if (old.getLeashedToEntity() != null) replacement.setLeashedToEntity(old.getLeashedToEntity(), true);
    }

    @Override
    public EntityMooshroom createChild(EntityAgeable other) {
        return rand.nextInt(1024) == 0 ? new EntityMooshroom(worldObj) : new EntityBrownMooshroom(worldObj);
    }
}
