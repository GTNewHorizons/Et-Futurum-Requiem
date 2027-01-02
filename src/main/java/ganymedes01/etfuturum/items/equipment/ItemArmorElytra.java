package ganymedes01.etfuturum.items.equipment;

import java.util.List;

import net.minecraft.block.BlockDispenser;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.client.resources.I18n;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import baubles.api.BaubleType;
import baubles.api.expanded.BaubleItemHelper;
import baubles.api.expanded.IBaubleExpanded;
import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.compat.CompatBaublesExpanded;
import ganymedes01.etfuturum.compat.ModsList;
import ganymedes01.etfuturum.configuration.configs.ConfigModCompat;
import ganymedes01.etfuturum.configuration.configs.ConfigSounds;
import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.items.BaseItem;
import ganymedes01.etfuturum.lib.Reference;

@Optional.Interface(modid = "Baubles|Expanded", iface = "baubles.api.expanded.IBaubleExpanded")
public class ItemArmorElytra extends BaseItem implements IBaubleExpanded {

    private IIcon broken;

    public ItemArmorElytra() {
        super("elytra");
        setMaxStackSize(1);
        setMaxDamage(432);
        BlockDispenser.dispenseBehaviorRegistry.putObject(this, new BehaviorDefaultDispenseItem() {

            @Override
            protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
                EnumFacing facing = BlockDispenser.func_149937_b(source.getBlockMetadata());
                int x = source.getXInt() + facing.getFrontOffsetX();
                int y = source.getYInt() + facing.getFrontOffsetY();
                int z = source.getZInt() + facing.getFrontOffsetZ();
                AxisAlignedBB inFront = AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1);
                for (EntityPlayer player : source.getWorld()
                    .getEntitiesWithinAABB(EntityPlayer.class, inFront)) {
                    if (putOnChest(stack, player)) return stack;
                }
                return super.dispenseStack(source, stack);
            }
        });
    }

    /** The last use is never spent, so that the wings are not destroyed. */
    public static boolean isBroken(ItemStack stack) {
        return stack.getItemDamage() >= stack.getMaxDamage() - 1;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.epic;
    }

    /**
     * Return whether this item is repairable in an anvil.
     */
    @Override
    public boolean getIsRepairable(ItemStack toRepair, ItemStack repair) {
        return repair.getItem() == Items.leather;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote && getElytra(player) == null) {
            if (ModsList.BAUBLES_EXPANDED.isLoaded() && ConfigModCompat.elytraBaublesExpandedCompat != 0) {
                BaubleItemHelper.onBaubleRightClick(stack, world, player);
            }
            putOnChest(stack, player);
        }
        return stack;
    }

    /** Only if the player wears nothing there, and no wings anywhere else. */
    private boolean putOnChest(ItemStack stack, EntityPlayer player) {
        if (player.getEquipmentInSlot(3) != null || !isValidArmor(stack, 1, player)) return false;
        player.setCurrentItemOrArmor(3, stack.splitStack(1));
        return true;
    }

    @Override
    public boolean isValidArmor(ItemStack stack, int armorType, Entity entity) {
        return (!ModsList.BAUBLES_EXPANDED.isLoaded() || ConfigModCompat.elytraBaublesExpandedCompat != 2)
            && armorType == 1
            && entity instanceof EntityLivingBase
            && getElytra((EntityLivingBase) entity) == null;
    }

    @Override
    public IIcon getIconFromDamage(int meta) {
        return meta >= getMaxDamage() - 1 ? broken : super.getIconFromDamage(meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        super.registerIcons(reg);
        broken = reg.registerIcon("broken_elytra");
    }

    public static ItemStack getElytra(EntityLivingBase entity) {
        if (!ModsList.BAUBLES_EXPANDED.isLoaded() || ConfigModCompat.elytraBaublesExpandedCompat != 2) {
            ItemStack armorSlot = entity.getEquipmentInSlot(3);
            if (armorSlot != null && armorSlot.getItem() instanceof ItemArmorElytra) {
                return armorSlot;
            }
        }
        if (ModsList.BAUBLES_EXPANDED.isLoaded() && ConfigModCompat.elytraBaublesExpandedCompat != 0) {
            return CompatBaublesExpanded.getElytraFromBaubles(entity);
        }
        return null;
    }

    @Override
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean debug) {
        if (Utils.badBetterFPSAlgorithm()) {
            tooltip.add(I18n.format("efr.elytra.betterfps.warn1"));
            tooltip.add(I18n.format("efr.elytra.betterfps.warn2"));
            tooltip.add(I18n.format("efr.elytra.betterfps.warn3"));
        } else if (ModsList.BAUBLES_EXPANDED.isLoaded()) {
            String[] slots;
            switch (ConfigModCompat.elytraBaublesExpandedCompat) {
                case 1:
                    slots = new String[] { "chestplate", "wings" };
                    break;
                case 2:
                    slots = new String[] { "wings" };
                    break;
                default:
                    slots = new String[] { "chestplate" };
                    break;
            }
            BaubleItemHelper.addSlotInformation(tooltip, slots);
        }
    }

    @Optional.Method(modid = "Baubles|Expanded")
    @Override
    public BaubleType getBaubleType(ItemStack itemstack) {
        return null;
    }

    @Optional.Method(modid = "Baubles|Expanded")
    @Override
    public void onWornTick(ItemStack itemstack, EntityLivingBase player) {}

    @Optional.Method(modid = "Baubles|Expanded")
    @Override
    public void onEquipped(ItemStack itemstack, EntityLivingBase player) {
        if (ConfigSounds.armorEquip) {
            player.worldObj.playSoundAtEntity(player, Reference.MCAssetVer + ":item.armor.equip_elytra", 1, 1);
        }
    }

    @Optional.Method(modid = "Baubles|Expanded")
    @Override
    public void onUnequipped(ItemStack itemstack, EntityLivingBase player) {}

    @Optional.Method(modid = "Baubles|Expanded")
    @Override
    public boolean canEquip(ItemStack itemstack, EntityLivingBase player) {
        return getElytra(player) == null;
    }

    @Optional.Method(modid = "Baubles|Expanded")
    @Override
    public boolean canUnequip(ItemStack itemstack, EntityLivingBase player) {
        return true;
    }

    @Optional.Method(modid = "Baubles|Expanded")
    @Override
    public String[] getBaubleTypes(ItemStack itemstack) {
        if (ConfigModCompat.elytraBaublesExpandedCompat == 0) {
            return null;
        }
        return new String[] { "wings" };
    }

}
