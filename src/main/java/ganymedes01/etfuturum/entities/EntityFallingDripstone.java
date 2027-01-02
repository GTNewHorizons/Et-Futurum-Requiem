package ganymedes01.etfuturum.entities;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.blocks.BlockPointedDripstone;
import io.netty.buffer.ByteBuf;

/// A whole stalactite that lost its support. Its position is the middle of the topmost piece, the rest hangs below.
public class EntityFallingDripstone extends EntityFallingBlock implements IEntityAdditionalSpawnData {

    private static final int MAX_DAMAGE = 40;

    private int count = 1;

    public EntityFallingDripstone(World world) {
        super(world);
        this.field_145811_e/* block */ = ModBlocks.POINTED_DRIPSTONE.get();
    }

    public EntityFallingDripstone(World world, double x, double y, double z, int meta, int count) {
        super(world, x, y, z, ModBlocks.POINTED_DRIPSTONE.get(), meta);
        setCount(count);
    }

    public int getCount() {
        return count;
    }

    private void setCount(int count) {
        this.count = Math.max(count, 1);
        this.yOffset = this.count - 0.5F;
        this.setSize(0.98F, this.count);
        this.setPosition(this.posX, this.posY, this.posZ);
    }

    @Override
    public void onUpdate() {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        this.motionY -= 0.04D;
        this.moveEntity(this.motionX, this.motionY, this.motionZ);
        this.motionX *= 0.98D;
        this.motionY *= 0.98D;
        this.motionZ *= 0.98D;

        // A portal can take it away while it moves, dropping it here as well would double it
        if (this.worldObj.isRemote || this.isDead) return;

        int time = ++this.field_145812_b/* fallTime */;
        boolean lost = time > 600 || time > 100 && (this.posY < 1 || this.posY > 256);

        if (this.onGround || lost) {
            for (int left = this.count; left > 0; left -= 64) {
                this.entityDropItem(new ItemStack(ModBlocks.POINTED_DRIPSTONE.get(), Math.min(left, 64)), 0.5F);
            }
            this.setDead();
        }
    }

    @Override
    protected void fall(float distance) {
        int blocks = MathHelper.ceiling_float_int(distance - 1.0F);
        if (this.worldObj.isRemote || blocks <= 0) return;

        // 1 HP per piece (at least 6) for each block fallen
        float damage = Math.min(blocks * Math.max(this.count, 6), MAX_DAMAGE);

        List<EntityLivingBase> hit = this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, this.boundingBox);
        for (EntityLivingBase entity : hit) {
            ItemStack helmet = entity.getEquipmentInSlot(4);
            if (helmet != null) {
                helmet.damageItem(2, entity);
                if (helmet.stackSize <= 0) entity.setCurrentItemOrArmor(4, null);
            }
            entity.attackEntityFrom(BlockPointedDripstone.STALACTITE_DAMAGE, helmet == null ? damage : damage * 0.75F);
        }
    }

    @Override
    public void writeSpawnData(ByteBuf buf) {
        buf.writeInt(this.count);
    }

    @Override
    public void readSpawnData(ByteBuf buf) {
        setCount(buf.readInt());
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("Count", this.count);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setCount(tag.getInteger("Count"));
    }
}
