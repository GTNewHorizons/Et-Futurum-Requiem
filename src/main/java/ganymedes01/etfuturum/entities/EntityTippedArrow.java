package ganymedes01.etfuturum.entities;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.ModItems;
import ganymedes01.etfuturum.items.ItemArrowTipped;
import io.netty.buffer.ByteBuf;

public class EntityTippedArrow extends EntityArrow implements IEntityAdditionalSpawnData {

    private static final int TICKS_UNTIL_PLAIN = 600;
    private static final byte STATUS_PLAIN = 1;

    /** What it gives when picked up: one tipped arrow, or a normal one when the effect has worn off. */
    private ItemStack arrow = new ItemStack(Items.arrow);
    /** Set while it does its damage, gets the effects right after. */
    private EntityLivingBase hurtEntity;

    public EntityTippedArrow(World world) {
        super(world);
    }

    public EntityTippedArrow(World world, double x, double y, double z) {
        super(world, x, y, z);
    }

    public EntityTippedArrow(World world, EntityLivingBase shooter, float speed) {
        super(world, shooter, speed);
    }

    public EntityTippedArrow(World world, EntityLivingBase shooter, EntityLivingBase target, float speed,
        float spread) {
        super(world, shooter, target, speed, spread);
    }

    public ItemStack getArrow() {
        return arrow;
    }

    /** Keeps a copy, the shooter's stack goes on shrinking. */
    public void setArrow(ItemStack stack) {
        arrow = stack.copy();
        arrow.stackSize = 1;
    }

    private boolean isTipped() {
        return arrow.getItem() instanceof ItemArrowTipped;
    }

    /** Called when the hit was not refused by the target or by another mod. */
    public void onHurt(EntityLivingBase target) {
        hurtEntity = target;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!isTipped()) return;

        if (worldObj.isRemote) {
            if (!inGround) {
                spawnParticles(2);
            } else if (ticksInGround % 5 == 0) {
                spawnParticles(1);
            }
        } else if (hurtEntity != null) {
            applyEffects(hurtEntity);
            hurtEntity = null;
        } else if (ticksInGround >= TICKS_UNTIL_PLAIN) {
            worldObj.setEntityState(this, STATUS_PLAIN);
            arrow = new ItemStack(Items.arrow);
        }
    }

    private void applyEffects(EntityLivingBase target) {
        List<PotionEffect> effects = ((ItemArrowTipped) arrow.getItem()).getEffects(arrow);
        if (effects == null) return;

        EntityLivingBase shooter = shootingEntity instanceof EntityLivingBase living ? living : null;
        for (PotionEffect effect : effects) {
            Potion potion = Potion.potionTypes[effect.getPotionID()];
            if (potion.isInstant()) {
                potion.affectEntity(shooter, target, effect.getAmplifier(), 1D);
            } else {
                target.addPotionEffect(new PotionEffect(effect));
            }
        }
    }

    @SideOnly(Side.CLIENT)
    private void spawnParticles(int count) {
        int color = arrow.getItem()
            .getColorFromItemStack(arrow, 0);
        // This particle takes its colour instead of a speed
        double red = (color >> 16 & 255) / 255D;
        double green = (color >> 8 & 255) / 255D;
        double blue = (color & 255) / 255D;
        for (int i = 0; i < count; i++) {
            worldObj.spawnParticle(
                "mobSpell",
                posX + (rand.nextDouble() - 0.5D) * width,
                posY + rand.nextDouble() * height,
                posZ + (rand.nextDouble() - 0.5D) * width,
                red,
                green,
                blue);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte status) {
        if (status == STATUS_PLAIN && isTipped()) {
            spawnParticles(20);
            arrow = new ItemStack(Items.arrow);
        } else {
            super.handleHealthUpdate(status);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setTag("Potion", arrow.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        ItemStack stack = null;
        if (tag.hasKey("Potion", 10)) {
            stack = ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Potion"));
        } else if (tag.hasKey("potionValue", 99)) {
            stack = ModItems.TIPPED_ARROW.newItemStack(1, tag.getInteger("potionValue"));
        }

        if (stack == null) {
            setDead();
        } else {
            setArrow(stack);
        }
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeInt(shootingEntity == null ? -1 : shootingEntity.getEntityId());
        buffer.writeDouble(motionX);
        buffer.writeDouble(motionY);
        buffer.writeDouble(motionZ);
        ByteBufUtils.writeItemStack(buffer, arrow);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        shootingEntity = worldObj.getEntityByID(buffer.readInt());
        motionX = buffer.readDouble();
        motionY = buffer.readDouble();
        motionZ = buffer.readDouble();
        setArrow(ByteBufUtils.readItemStack(buffer));
    }
}
