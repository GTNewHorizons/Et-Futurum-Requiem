package ganymedes01.etfuturum.items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import net.minecraft.block.BlockDispenser;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionHelper;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.configuration.configs.ConfigBlocksItems;
import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.dispenser.DispenserBehaviourTippedArrow;

public class ItemArrowTipped extends Item {

    private IIcon tipIcon;

    private final HashMap<Integer, List<PotionEffect>> effectCache = new HashMap<>();

    public ItemArrowTipped() {
        setHasSubtypes(true);
        setTextureName("tipped_arrow");
        setUnlocalizedName(Utils.getUnlocalisedName("tipped_arrow"));
        setCreativeTab(EtFuturum.creativeTabItems);

        if (ConfigBlocksItems.enableTippedArrows)
            BlockDispenser.dispenseBehaviorRegistry.putObject(this, new DispenserBehaviourTippedArrow());
    }

    private static List<PotionEffect> getPotionEffects(int meta) {
        List<PotionEffect> list = PotionHelper.getPotionEffects(meta, false);
        if (list != null) {
            list.replaceAll(
                effect -> new PotionEffect(effect.getPotionID(), effect.getDuration() / 8, effect.getAmplifier()));
        }
        return list;
    }

    public List<PotionEffect> getEffects(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null && tag.hasKey("Potion", 10)) {
            List<PotionEffect> list = new ArrayList<>();
            list.add(PotionEffect.readCustomPotionEffectFromNBT(tag.getCompoundTag("Potion")));
            return list;
        }
        if (tag != null && tag.hasKey("CustomPotionEffects", 9)) {
            return Items.potionitem.getEffects(stack);
        }
        return effectCache.computeIfAbsent(stack.getItemDamage(), ItemArrowTipped::getPotionEffects);
    }

    @Override
    public void getSubItems(Item item, CreativeTabs tab, List<ItemStack> list) {
        List<ItemStack> potions = new ArrayList<>();
        Items.potionitem.getSubItems(Items.potionitem, tab, potions);
        for (ItemStack potion : potions) {
            int meta = potion.getItemDamage();
            if (meta != 0 && !ItemPotion.isSplash(meta)) list.add(new ItemStack(item, 1, meta));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        itemIcon = reg.registerIcon(getIconString() + "_base");
        tipIcon = reg.registerIcon(getIconString() + "_head");
    }

    @Override
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    public int getColorFromItemStack(ItemStack stack, int pass) {
        if (pass == 0 && stack.getItemDamage() == 0
            && stack.hasTagCompound()
            && stack.getTagCompound()
                .hasKey("Potion", 10)) {
            NBTTagCompound nbt = stack.getTagCompound()
                .getCompoundTag("Potion");
            PotionEffect effect = PotionEffect.readCustomPotionEffectFromNBT(nbt);
            if (effect != null && effect.getPotionID() >= 0 && effect.getPotionID() < Potion.potionTypes.length) {
                return Potion.potionTypes[effect.getPotionID()].getLiquidColor();
            }
        }
        return Items.potionitem.getColorFromItemStack(stack, pass);
    }

    @Override
    public IIcon getIcon(ItemStack stack, int pass) {
        return pass == 0 ? tipIcon : super.getIcon(stack, pass);
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {

        String s = "item.etfuturum.tipped_arrow";

        List<PotionEffect> list = getEffects(stack);
        String s1;

        if (list != null && !list.isEmpty()) {
            if (stack.getItemDamage() > 0 || (stack.hasTagCompound() && stack.getTagCompound()
                .hasKey("Potion", 10))) {
                s1 = list.get(0)
                    .getEffectName();
                return s + "." + s1;
            }
        } else if (stack.getItemDamage() == 0) {
            return "item.etfuturum.tipped_arrow.effect.empty";
        }

        return s;

    }

    @Override
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> list, boolean isComplex) {
        ItemLingeringPotion.addEffectInfo(getEffects(stack), player, list, isComplex);
    }
}
