package it.mcmistery;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Dice ai client quale giocatore ha la skin distrutta. */
public class PacketSkin implements IMessage {
    public int entityId;
    public boolean attiva;

    public PacketSkin() {}

    public PacketSkin(int entityId, boolean attiva) {
        this.entityId = entityId;
        this.attiva = attiva;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        entityId = buf.readInt();
        attiva = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(entityId);
        buf.writeBoolean(attiva);
    }

    public static class Handler implements IMessageHandler<PacketSkin, IMessage> {
        @Override
        public IMessage onMessage(PacketSkin msg, MessageContext ctx) {
            McMistery.proxy.skin(msg.entityId, msg.attiva);
            return null;
        }
    }
}
