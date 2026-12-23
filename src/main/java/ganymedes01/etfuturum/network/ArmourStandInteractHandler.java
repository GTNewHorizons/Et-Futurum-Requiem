package ganymedes01.etfuturum.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import ganymedes01.etfuturum.entities.EntityArmourStand;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;

public class ArmourStandInteractHandler implements IMessageHandler<ArmourStandInteractMessage, IMessage> {

	// Same limit vanilla uses for entity interaction
	private static final double MAX_INTERACT_DISTANCE_SQ = 36.0D;

	@Override
	public IMessage onMessage(ArmourStandInteractMessage message, MessageContext ctx) {
		EntityPlayerMP player = ctx.getServerHandler().playerEntity;
		Entity entity = player.worldObj.getEntityByID(message.standID);

		if (entity instanceof EntityArmourStand stand && player.getDistanceSqToEntity(stand) < MAX_INTERACT_DISTANCE_SQ) {
			stand.interact(player, message.hitPos);
		}
		return null;
	}
}