package ganymedes01.etfuturum;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.event.entity.player.PlayerPickupXpEvent;

import ganymedes01.etfuturum.configuration.configs.ConfigEnchantsPotions;
import ganymedes01.etfuturum.enchantment.FrostWalker;
import ganymedes01.etfuturum.enchantment.Mending;
import ganymedes01.etfuturum.enchantment.SwiftSneak;

public class ModEnchantments {

    public static Enchantment frostWalker;
    public static Enchantment mending;
    public static Enchantment swiftSneak;

    public static void init() {
        if (ConfigEnchantsPotions.enableFrostWalker) frostWalker = new FrostWalker();
        if (ConfigEnchantsPotions.enableMending) mending = new Mending();
        if (ConfigEnchantsPotions.enableSwiftSneak) swiftSneak = new SwiftSneak();
    }

    public static void onLivingUpdate(EntityLivingBase entity) {
        if (frostWalker != null && !entity.worldObj.isRemote) FrostWalker.onLivingUpdate(entity);
    }

    public static void onPlayerPickupXP(PlayerPickupXpEvent event) {
        if (mending != null && !event.entityPlayer.worldObj.isRemote) Mending.repairGear(event.entityPlayer, event.orb);
    }
}
