package ganymedes01.etfuturum.enchantment;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.ModEnchantments;
import ganymedes01.etfuturum.configuration.configs.ConfigEnchantsPotions;

public class FrostWalker extends Enchantment {

    private static final int MAX_REACH = 16;

    /** The block each wearer stood in when it last froze water. */
    private static final Map<EntityLivingBase, BlockPos> LAST_FROZEN = new WeakHashMap<>();

    public FrostWalker() {
        super(ConfigEnchantsPotions.frostWalkerID, 1, EnumEnchantmentType.armor_feet);
        Enchantment.addToBookList(this);
        setName("frost_walker");
    }

    @Override
    public int getMinEnchantability(int level) {
        return level * 10;
    }

    @Override
    public int getMaxEnchantability(int level) {
        return getMinEnchantability(level) + 15;
    }

    @Override
    public int getMaxLevel() {
        return 2;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack) {
        return stack != null && stack.getItem() == Items.book;
    }

    /** Called on every tick for every living entity on the server. */
    public static void onLivingUpdate(EntityLivingBase entity) {
        int level = EnchantmentHelper
            .getEnchantmentLevel(ModEnchantments.frostWalker.effectId, entity.getEquipmentInSlot(1));
        if (level <= 0 || !entity.onGround || entity.isRiding()) {
            // Forgotten, so that landing or putting the boots on freezes again in the same block
            if (!LAST_FROZEN.isEmpty()) LAST_FROZEN.remove(entity);
            return;
        }

        BlockPos feet = new BlockPos(
            MathHelper.floor_double(entity.posX),
            MathHelper.floor_double(entity.posY),
            MathHelper.floor_double(entity.posZ));
        if (feet.equals(LAST_FROZEN.get(entity))) return;
        if (!(entity instanceof EntityPlayer) && !entity.worldObj.getGameRules()
            .getGameRuleBooleanValue("mobGriefing")) return;

        LAST_FROZEN.put(entity, feet);
        freezeWater(entity, feet.y - 1, Math.min(2 + level, MAX_REACH));
    }

    private static void freezeWater(EntityLivingBase walker, int y, int reach) {
        World world = walker.worldObj;
        int maxX = MathHelper.floor_double(walker.posX + reach);
        int maxZ = MathHelper.floor_double(walker.posZ + reach);
        for (int x = MathHelper.floor_double(walker.posX - reach); x <= maxX; x++) {
            for (int z = MathHelper.floor_double(walker.posZ - reach); z <= maxZ; z++) {
                double distX = x + 0.5 - walker.posX;
                double distZ = z + 0.5 - walker.posZ;
                if (distX * distX + distZ * distZ < reach * reach && canFreeze(world, x, y, z, walker)) {
                    world.setBlock(x, y, z, ModBlocks.FROSTED_ICE.get());
                }
            }
        }
    }

    private static boolean canFreeze(World world, int x, int y, int z, EntityLivingBase walker) {
        Block block = world.getBlock(x, y, z);
        return (block == Blocks.water || block == Blocks.flowing_water) && world.getBlockMetadata(x, y, z) == 0
            && world.isAirBlock(x, y + 1, z)
            && world.checkNoEntityCollision(AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1), walker);
    }
}
