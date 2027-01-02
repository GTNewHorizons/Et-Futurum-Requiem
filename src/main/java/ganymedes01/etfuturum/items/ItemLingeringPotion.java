package ganymedes01.etfuturum.items;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.BlockDispenser;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.configuration.configs.ConfigBlocksItems;
import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.dispenser.DispenserBehaviourLingeringPotion;
import ganymedes01.etfuturum.entities.EntityLingeringPotion;

public class ItemLingeringPotion extends ItemPotion {

    private IIcon bottle;

    public ItemLingeringPotion() {
        setTextureName("potion");
        setUnlocalizedName(Utils.getUnlocalisedName("lingering_potion"));
        setCreativeTab(EtFuturum.creativeTabItems);

        if (ConfigBlocksItems.enableLingeringPotions)
            BlockDispenser.dispenseBehaviorRegistry.putObject(this, new DispenserBehaviourLingeringPotion());
    }

    @Override
    public ItemStack onEaten(ItemStack stack, World world, EntityPlayer player) {
        return stack;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 0;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.none;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!player.capabilities.isCreativeMode) stack.stackSize--;

        world.playSoundAtEntity(player, "random.bow", 0.5F, 0.4F / (itemRand.nextFloat() * 0.4F + 0.8F));

        if (!world.isRemote) world.spawnEntityInWorld(new EntityLingeringPotion(world, player, stack));

        return stack;
    }

    @Override
    public List<PotionEffect> getEffects(int meta) {
        List<PotionEffect> effects = new ArrayList<PotionEffect>();
        List<PotionEffect> effects2 = super.getEffects(meta);

        if (effects2 != null && !effects2.isEmpty()) for (PotionEffect effect : effects2) {
            PotionEffect e;

            if (Potion.potionTypes[effect.getPotionID()].isInstant()) e = new PotionEffect(effect);
            else {
                e = new PotionEffect(
                    effect.getPotionID(),
                    effect.getDuration() / 4,
                    effect.getAmplifier(),
                    effect.getIsAmbient());
                e.setCurativeItems(effect.getCurativeItems());
            }
            effects.add(e);
        }

        return effects;
    }

    @Override
    public List<PotionEffect> getEffects(ItemStack stack) {
        boolean custom = stack.hasTagCompound() && stack.getTagCompound()
            .hasKey("CustomPotionEffects", 9);
        return custom ? super.getEffects(stack) : getEffects(stack.getItemDamage());
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        // Lingering potions are brewed from splash potions and keep their metadata
        ItemStack potion = new ItemStack(Items.potionitem, 1, stack.getItemDamage() & ~16384);
        potion.setTagCompound(stack.getTagCompound());
        String name = Items.potionitem.getItemStackDisplayName(potion);
        if (stack.getItemDamage() == 0) return name;
        return StatCollector.translateToLocal("potion.prefix.lingering")
            .trim() + " "
            + name;
    }

    @Override
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> list, boolean isComplex) {
        if (stack.getItemDamage() != 0) addEffectInfo(getEffects(stack), player, list, isComplex);
    }

    /** Adds the same lines as a potion with these effects. */
    static void addEffectInfo(List<PotionEffect> effects, EntityPlayer player, List<String> list, boolean isComplex) {
        NBTTagList tag = new NBTTagList();
        if (effects != null) {
            for (PotionEffect effect : effects) {
                tag.appendTag(effect.writeCustomPotionEffectToNBT(new NBTTagCompound()));
            }
        }
        // Metadata 0 is a water bottle, which has no lines
        ItemStack potion = new ItemStack(Items.potionitem, 1, 1);
        potion.setTagInfo("CustomPotionEffects", tag);
        Items.potionitem.addInformation(potion, player, list, isComplex);
    }

    @Override
    public void getSubItems(Item item, CreativeTabs tab, List<ItemStack> list) {
        List<ItemStack> potions = new ArrayList<ItemStack>();
        super.getSubItems(item, tab, potions);

        for (ItemStack potion : potions) if (!isSplash(potion.getItemDamage())) list.add(potion);
    }

    @Override
    public IIcon getIconFromDamage(int meta) {
        return bottle;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        super.registerIcons(reg);
        bottle = reg.registerIcon(getIconString() + "_bottle_lingering");
    }

    @Override
    public boolean hasEffect(ItemStack stack, int pass) {
        return super.hasEffect(stack, pass) && pass == 0;
    }
}
