package it.mcmistery;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class PacketCrash implements IMessage {
    /** 0 = crash di NULL, 1 = crash di ERROR, 2 = inizio glitch. */
    public int tipo;

    public PacketCrash() {}

    public PacketCrash(int tipo) {
        this.tipo = tipo;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        tipo = buf.readByte();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(tipo);
    }

    public static class Handler implements IMessageHandler<PacketCrash, IMessage> {
        @Override
        public IMessage onMessage(PacketCrash msg, MessageContext ctx) {
            McMistery.proxy.crash(msg.tipo);
            return null;
        }
    }
}
