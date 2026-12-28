package ganymedes01.etfuturum.entities;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeHooks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.ModItems;
import ganymedes01.etfuturum.items.equipment.ItemArmorElytra;
import ganymedes01.etfuturum.lib.Reference;
import ganymedes01.etfuturum.network.ArmourStandInteractMessage;
import ganymedes01.etfuturum.spectator.SpectatorMode;

/**
 * Equipment slots are numbered as in vanilla: 0 hand, 1 feet, 2 legs, 3 chest, 4 head.
 */
public class EntityArmourStand extends EntityLiving {

    /** The parts that can be turned, with their NBT names and default angles in degrees. */
    public enum Part {

        HEAD("Head", 0F, 0F, 0F),
        BODY("Body", 0F, 0F, 0F),
        LEFT_ARM("LeftArm", -10F, 0F, -10F),
        RIGHT_ARM("RightArm", -15F, 0F, 10F),
        LEFT_LEG("LeftLeg", -1F, 0F, -1F),
        RIGHT_LEG("RightLeg", 1F, 0F, 1F);

        private final String tag;
        private final float[] defaults;

        Part(String tag, float... defaults) {
            this.tag = tag;
            this.defaults = defaults;
        }

        /** Every angle is synced on its own. */
        private int watcher(int axis) {
            return WATCHER_POSE + ordinal() * 3 + axis;
        }
    }

    private static final int WATCHER_POSE = 12; // to 29
    private static final int WATCHER_OPTIONS = 30;

    private static final int SMALL = 1;
    private static final int NO_GRAVITY = 2;
    private static final int ARMS = 4;
    private static final int NO_BASE_PLATE = 8;

    private static final byte STATUS_PUNCHED = 32;
    private static final int WOBBLE_TICKS = 5;

    /** The value of {@link #ticksExisted} at the last punch. */
    private int lastPunch = -100;
    /** Whose click the server let through, until their packet arrives. */
    private final Set<EntityPlayer> clickedBy = Collections.newSetFromMap(new WeakHashMap<>());

    public EntityArmourStand(World world) {
        super(world);
        persistenceRequired = true; // some mods remove mobs without it
        updateSize();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        for (Part part : Part.values()) {
            for (int axis = 0; axis < 3; axis++) {
                dataWatcher.addObject(part.watcher(axis), part.defaults[axis]);
            }
        }
        dataWatcher.addObject(WATCHER_OPTIONS, (byte) 0);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setBoolean("Invisible", isInvisible());
        nbt.setBoolean("Small", isSmall());
        nbt.setBoolean("NoGravity", hasNoGravity());
        nbt.setBoolean("ShowArms", hasArms());
        nbt.setBoolean("NoBasePlate", hasNoBasePlate());

        NBTTagCompound pose = new NBTTagCompound();
        for (Part part : Part.values()) {
            float x = getAngle(part, 0), y = getAngle(part, 1), z = getAngle(part, 2);
            if (x != part.defaults[0] || y != part.defaults[1] || z != part.defaults[2]) {
                pose.setTag(part.tag, newFloatNBTList(x, y, z));
            }
        }
        nbt.setTag("Pose", pose);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        persistenceRequired = true;
        clearActivePotions(); // older versions kept them
        setInvisible(nbt.getBoolean("Invisible"));
        setOption(SMALL, nbt.getBoolean("Small"));
        setOption(NO_GRAVITY, nbt.getBoolean("NoGravity"));
        setOption(ARMS, nbt.getBoolean("ShowArms"));
        setOption(NO_BASE_PLATE, nbt.getBoolean("NoBasePlate"));
        updateSize();

        NBTTagCompound pose = nbt.getCompoundTag("Pose");
        for (Part part : Part.values()) {
            NBTTagList angles = pose.getTagList(part.tag, 5);
            if (angles.tagCount() == 3) {
                setAngles(part, angles.func_150308_e(0), angles.func_150308_e(1), angles.func_150308_e(2));
            } else {
                setAngles(part, part.defaults[0], part.defaults[1], part.defaults[2]);
            }
        }
    }

    public float getAngle(Part part, int axis) {
        return dataWatcher.getWatchableObjectFloat(part.watcher(axis));
    }

    public void setAngles(Part part, float x, float y, float z) {
        dataWatcher.updateObject(part.watcher(0), x);
        dataWatcher.updateObject(part.watcher(1), y);
        dataWatcher.updateObject(part.watcher(2), z);
    }

    public boolean isSmall() {
        return hasOption(SMALL);
    }

    public boolean hasNoGravity() {
        return hasOption(NO_GRAVITY);
    }

    public boolean hasArms() {
        return hasOption(ARMS);
    }

    public boolean hasNoBasePlate() {
        return hasOption(NO_BASE_PLATE);
    }

    private boolean hasOption(int option) {
        return (dataWatcher.getWatchableObjectByte(WATCHER_OPTIONS) & option) != 0;
    }

    private void setOption(int option, boolean on) {
        int options = dataWatcher.getWatchableObjectByte(WATCHER_OPTIONS);
        dataWatcher.updateObject(WATCHER_OPTIONS, (byte) (on ? options | option : options & ~option));
    }

    // Size

    private void updateSize() {
        float scale = isSmall() ? 0.5F : 1F;
        width = 0.5F * scale;
        height = 1.975F * scale;
        setPosition(posX, posY, posZ); // setSize would leave the box off centre
    }

    /** On the client, when a synced value arrives. */
    @Override
    public void func_145781_i(int watcher) {
        if (watcher == WATCHER_OPTIONS) {
            updateSize();
        }
    }

    @Override
    public float getEyeHeight() {
        return isSmall() ? height : height * 0.9F;
    }

    /** Makes armour models draw their small version. */
    @Override
    public boolean isChild() {
        return isSmall();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean isInRangeToRenderDist(double distanceSq) {
        return true; // it is only sent to players within 64 blocks
    }

    // Things that mobs do and a stand does not

    /** Vanilla turns the head at random and despawns the mob here. */
    @Override
    protected void updateEntityActionState() {}

    /** Vanilla makes mobs without an invisibility effect visible here. */
    @Override
    protected void updatePotionEffects() {}

    @Override
    public boolean isPotionApplicable(PotionEffect effect) {
        return false;
    }

    @Override
    public void heal(float amount) {}

    @Override
    public void onStruckByLightning(EntityLightningBolt lightning) {}

    @Override
    public boolean allowLeashing() {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    /** Turns the body after the head in vanilla. */
    @Override
    protected float func_110146_f(float yaw, float distance) {
        renderYawOffset = prevRenderYawOffset = rotationYawHead = prevRotationYawHead = rotationYaw;
        return 0F;
    }

    // Movement

    @Override
    public void moveEntity(double x, double y, double z) {
        if (hasNoGravity()) {
            motionX = motionY = motionZ = 0D;
        } else {
            super.moveEntity(x, y, z);
        }
    }

    /** By mobs and players. */
    @Override
    public boolean canBePushed() {
        return false;
    }

    /** Vanilla pushes all entities around it here. Only an empty minecart matters, it picks the stand up. */
    @Override
    protected void collideWithNearbyEntities() {
        if (hasNoGravity()) {
            return;
        }
        List<EntityMinecart> carts = worldObj
            .getEntitiesWithinAABB(EntityMinecart.class, boundingBox.expand(0.2D, 0D, 0.2D));
        for (EntityMinecart cart : carts) {
            if (cart.canBeRidden() && cart.riddenByEntity == null) {
                cart.applyEntityCollision(this);
            }
        }
    }

    /** The sound of a fall that would hurt a mob. */
    @Override
    protected String func_146067_o(int damage) {
        return sound("fall");
    }

    private static String sound(String name) {
        return Reference.MCAssetVer + ":entity.armor_stand." + name;
    }

    // Damage

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (worldObj.isRemote || !isEntityAlive() || ForgeHooks.onLivingAttack(this, source, amount)) {
            return false;
        }
        if (source == DamageSource.outOfWorld) {
            setDead();
            return true;
        }

        Entity attacker = source.getEntity();
        EntityPlayer player = attacker instanceof EntityPlayer ? (EntityPlayer) attacker : null;
        boolean byMob = attacker instanceof EntityLivingBase && player == null;
        if (isInvisible() || isEntityInvulnerable()
            || byMob && !worldObj.getGameRules()
                .getGameRuleBooleanValue("mobGriefing")) {
            return false;
        }

        if (source.isExplosion()) {
            fallApart();
            return true;
        }
        boolean mayBuild = player == null || player.capabilities.allowEdit;
        switch (source.getDamageType()) {
            case "inFire":
                if (isBurning()) {
                    burn(0.15F);
                } else {
                    setFire(5);
                }
                return true;
            case "onFire":
                burn(4F);
                return true;
            case "arrow":
            case "fireball":
                if (mayBuild) {
                    breakIntoSplinters(true);
                }
                return mayBuild;
            case "player":
                if (mayBuild) {
                    punch(player != null && player.capabilities.isCreativeMode);
                }
                return false; // no knockback and no wear on the weapon
            default:
                return false;
        }
    }

    private void burn(float damage) {
        setHealth(getHealth() - damage);
        if (getHealth() <= 0.5F) {
            fallApart();
        }
    }

    private void punch(boolean creative) {
        if (creative) {
            breakIntoSplinters(false);
        } else if (ticksExisted - lastPunch <= WOBBLE_TICKS) {
            breakIntoSplinters(true);
        } else {
            lastPunch = ticksExisted;
            worldObj.setEntityState(this, STATUS_PUNCHED);
        }
    }

    private void breakIntoSplinters(boolean withDrops) {
        ((WorldServer) worldObj).func_147487_a(
            "blockdust_" + Block.getIdFromBlock(Blocks.planks) + "_0",
            posX,
            posY + height / 1.5D,
            posZ,
            10,
            width / 4D,
            height / 4D,
            width / 4D,
            0.05D);
        if (withDrops) {
            ItemStack stand = ModItems.WOODEN_ARMORSTAND.newItemStack();
            if (hasCustomNameTag()) {
                stand.setStackDisplayName(getCustomNameTag());
            }
            entityDropItem(stand, 0F);
            dropEquipment(false, 0);
        }
        remove();
    }

    private void fallApart() {
        dropEquipment(false, 0);
        remove();
    }

    private void remove() {
        playSound(sound("break"), 1F, 1F);
        setDead();
    }

    /** Everything drops, undamaged. Vanilla leaves it to chance. */
    @Override
    protected void dropEquipment(boolean byPlayer, int looting) {
        for (int slot = 0; slot < 5; slot++) {
            ItemStack stack = getEquipmentInSlot(slot);
            if (stack != null) {
                setCurrentItemOrArmor(slot, null);
                entityDropItem(stack, 0F);
            }
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte status) {
        if (status == STATUS_PUNCHED) {
            lastPunch = ticksExisted;
            worldObj.playSound(posX, posY, posZ, sound("hit"), 0.3F, 1F, false);
        } else {
            super.handleHealthUpdate(status);
        }
    }

    /** How far a punch has turned it, in degrees: one swing to both sides in 3 ticks. */
    @SideOnly(Side.CLIENT)
    public float getWobble(float age) {
        float time = age - lastPunch;
        return time < WOBBLE_TICKS ? MathHelper.sin(time / 1.5F * (float) Math.PI) * 3F : 0F;
    }

    // Clicks

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return ModItems.WOODEN_ARMORSTAND.newItemStack();
    }

    /** Vanilla's right click does not say where it hit, so the client sends a packet with the point after it. */
    @Override
    protected boolean interact(EntityPlayer player) {
        if (worldObj.isRemote) {
            EtFuturum.networkWrapper.sendToServer(new ArmourStandInteractMessage(dimension, this, player));
            return true; // or the client goes on and uses the item
        }
        ItemStack held = player.getCurrentEquippedItem();
        if (held == null || held.getItem() != Items.name_tag) {
            clickedBy.add(player);
        }
        return false; // name tags do their work after this
    }

    /**
     * The packet's right click, with the point relative to the feet. Does nothing if a mod, such as a land claim, has
     * cancelled the click before it.
     */
    public void interact(EntityPlayer player, Vec3 point) {
        if (!clickedBy.remove(player) || !isEntityAlive() || SpectatorMode.isSpectator(player)) {
            return;
        }

        ItemStack held = player.getCurrentEquippedItem();
        if (player.isSneaking()) {
            swapArmour(player);
        } else if (held != null) {
            putOn(player, held);
        } else {
            int slot = getSlotAt(point.yCoord);
            player.setCurrentItemOrArmor(0, getEquipmentInSlot(slot));
            setCurrentItemOrArmor(slot, null);
        }
    }

    private void swapArmour(EntityPlayer player) {
        for (int slot = 1; slot < 5; slot++) {
            ItemStack worn = getEquipmentInSlot(slot);
            if (worn == null || worn.stackSize == 1 && worn.getItem()
                .isValidArmor(worn, 4 - slot, player)) {
                setCurrentItemOrArmor(slot, player.getEquipmentInSlot(slot));
                player.setCurrentItemOrArmor(slot, worn);
            }
        }
    }

    private void putOn(EntityPlayer player, ItemStack held) {
        int slot = getSlotFor(held, player);
        ItemStack old = getEquipmentInSlot(slot);
        if (slot == 0 && !hasArms() || old != null && held.stackSize > 1) {
            return;
        }
        ItemStack single = held.copy();
        single.stackSize = 1;
        setCurrentItemOrArmor(slot, single);

        if (old != null || held.stackSize == 1 && !player.capabilities.isCreativeMode) {
            player.setCurrentItemOrArmor(0, old);
        } else if (!player.capabilities.isCreativeMode) {
            held.stackSize--;
        }
    }

    private static int getSlotFor(ItemStack stack, EntityPlayer player) {
        if (stack.getItem() instanceof ItemArmorElytra) {
            return 0; // nothing draws it on the chest yet
        }
        int slot = getArmorPosition(stack);
        for (int type = 0; type < 4 && slot == 0; type++) { // 0 is the helmet, 3 the boots
            if (stack.getItem()
                .isValidArmor(stack, type, player)) {
                slot = 4 - type;
            }
        }
        return slot;
    }

    private int getSlotAt(double y) {
        boolean small = isSmall();
        if (small ? isAt(1, y, 0.05D, 0.45D) : isAt(1, y, 0.1D, 0.55D)) {
            return 1;
        }
        if (small ? isAt(3, y, 0.6D, 0.95D) : isAt(3, y, 0.9D, 1.6D)) {
            return 3;
        }
        if (small ? isAt(2, y, 0.2D, 0.7D) : isAt(2, y, 0.4D, 1.2D)) {
            return 2;
        }
        return isAt(4, y, small ? 0.8D : 1.6D, Double.MAX_VALUE) ? 4 : 0;
    }

    private boolean isAt(int slot, double y, double from, double to) {
        return getEquipmentInSlot(slot) != null && y >= from && y < to;
    }
}
