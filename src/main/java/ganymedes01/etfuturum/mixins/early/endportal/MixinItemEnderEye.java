package ganymedes01.etfuturum.mixins.early.endportal;

import net.minecraft.block.BlockEndPortalFrame;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemEnderEye;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S29PacketSoundEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import ganymedes01.etfuturum.lib.Reference;

/** Compares the world before and after the click, so the sounds always fit what the eye did. */
@Mixin(ItemEnderEye.class)
public class MixinItemEnderEye {

    @WrapMethod(method = "onItemUse")
    private boolean etfu$playPortalSounds(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
        int side, float subX, float subY, float subZ, Operation<Boolean> original) {
        boolean hadEye = etfu$hasEye(world, x, y, z);
        boolean wasOpen = etfu$isBesidePortal(world, x, y, z);
        boolean used = original.call(stack, player, world, x, y, z, side, subX, subY, subZ);

        if (!world.isRemote && !hadEye && etfu$hasEye(world, x, y, z)) {
            world.playSoundEffect(
                x + 0.5,
                y + 0.5,
                z + 0.5,
                Reference.MCAssetVer + ":block.end_portal_frame.fill",
                1,
                1);
            if (!wasOpen && etfu$isBesidePortal(world, x, y, z)) {
                etfu$playSpawnSound();
            }
        }
        return used;
    }

    @Unique
    private static boolean etfu$hasEye(World world, int x, int y, int z) {
        return world.getBlock(x, y, z) == Blocks.end_portal_frame
            && BlockEndPortalFrame.isEnderEyeInserted(world.getBlockMetadata(x, y, z));
    }

    @Unique
    private static boolean etfu$isBesidePortal(World world, int x, int y, int z) {
        return world.getBlock(x - 1, y, z) == Blocks.end_portal || world.getBlock(x + 1, y, z) == Blocks.end_portal
            || world.getBlock(x, y, z - 1) == Blocks.end_portal
            || world.getBlock(x, y, z + 1) == Blocks.end_portal;
    }

    /** To all players in all dimensions, each at their own position. */
    @Unique
    private static void etfu$playSpawnSound() {
        for (EntityPlayerMP player : MinecraftServer.getServer()
            .getConfigurationManager().playerEntityList) {
            player.playerNetServerHandler.sendPacket(
                new S29PacketSoundEffect(
                    Reference.MCAssetVer + ":block.end_portal.spawn",
                    player.posX,
                    player.posY,
                    player.posZ,
                    1,
                    1));
        }
    }
}
