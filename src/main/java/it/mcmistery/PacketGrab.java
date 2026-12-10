package it.mcmistery;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Il server dice al client per quanti tick il giocatore resta bloccato (0 = libero). */
public class PacketGrab implements IMessage {
    public int entityId;
    public int ticks;

    public PacketGrab() {}

    public PacketGrab(int entityId, int ticks) {
        this.entityId = entityId;
        this.ticks = ticks;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        entityId = buf.readInt();
        ticks = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(entityId);
        buf.writeInt(ticks);
    }

    public static class Handler implements IMessageHandler<PacketGrab, IMessage> {
        @Override
        public IMessage onMessage(PacketGrab msg, MessageContext ctx) {
            McMistery.proxy.grab(msg.entityId, msg.ticks);
            return null;
        }
    }
}
