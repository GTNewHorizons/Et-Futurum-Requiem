package ganymedes01.etfuturum.network;

import net.minecraft.entity.player.EntityPlayerMP;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import ganymedes01.etfuturum.elytra.ElytraFlight;

public class StartElytraFlyingHandler implements IMessageHandler<StartElytraFlyingMessage, IMessage> {

    @Override
    public IMessage onMessage(StartElytraFlyingMessage message, MessageContext ctx) {
        EntityPlayerMP player = ctx.getServerHandler().playerEntity;
        if (!ElytraFlight.tryTakeOff(player)) {
            // The client glides already. Nothing changed here, so the flags have to be marked to be sent.
            player.getDataWatcher()
                .setObjectWatched(0);
        }
        return null;
    }
}
