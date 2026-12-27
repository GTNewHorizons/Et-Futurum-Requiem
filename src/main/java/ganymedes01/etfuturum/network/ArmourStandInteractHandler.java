package ganymedes01.etfuturum.network;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import ganymedes01.etfuturum.entities.EntityArmourStand;

public class ArmourStandInteractHandler implements IMessageHandler<ArmourStandInteractMessage, IMessage> {

    @Override
    public IMessage onMessage(ArmourStandInteractMessage message, MessageContext ctx) {
        EntityPlayerMP player = ctx.getServerHandler().playerEntity;
        Entity entity = player.worldObj.getEntityByID(message.standID);

        if (entity instanceof EntityArmourStand stand) {
            // Same limits as NetHandlerPlayServer#processUseEntity
            double maxDistanceSq = player.canEntityBeSeen(stand) ? 36.0D : 9.0D;
            if (player.getDistanceSqToEntity(stand) < maxDistanceSq) {
                stand.interact(player, message.hitPos);
            }
        }
        return null;
    }
}
