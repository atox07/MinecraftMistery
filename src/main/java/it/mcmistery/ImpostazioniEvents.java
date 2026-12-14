package it.mcmistery;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.util.UUID;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Applica le impostazioni: salvataggio nel nuovo mondo, forza delle creature e comando. */
@Mod.EventBusSubscriber(modid = McMistery.MODID)
public class ImpostazioniEvents {
    private static final UUID SCATTO = UUID.fromString("3f0c9a52-1d7e-4b8a-9c36-7a2e5d41b908");

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        // solo un mondo appena creato (tempo di gioco a zero)
        if (Impostazioni.inArrivo != null && server.overworld().getGameTime() == 0L) {
            Impostazioni dati = Impostazioni.get(server);
            Impostazioni.inArrivo.forEach(dati::imposta);
        }
        Impostazioni.inArrivo = null;
    }

    /** Id di una creatura della mod, oppure null. */
    private static String id(Entity e) {
        if (e == null) return null;
        ResourceLocation r = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        return r != null && r.getNamespace().equals(McMistery.MODID) ? r.getPath() : null;
    }

    /** HIGH: deve girare prima del controllo sul colpo mortale di Lick. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent event) {
        MinecraftServer server = event.getEntity().getServer();
        float danno = event.getAmount();
        if (server == null || danno >= 1000.0F) return; // le uccisioni "definitive" restano tali

        // creatura colpita: piu' e' forte, meno danno subisce
        String colpita = id(event.getEntity());
        if (colpita != null) danno /= Impostazioni.forza(server, colpita);

        // creatura (o evento) che colpisce
        DamageSource s = event.getSource();
        String autore = id(s.getEntity());
        if (autore == null && s.is(Util.source(event.getEntity().level(), "lunar").typeHolder().unwrapKey().get())) {
            autore = "lunar";
        }
        if (autore == null && s.is(Util.source(event.getEntity().level(), "fulmine303").typeHolder().unwrapKey().get())) {
            autore = "entity303";
        }
        if (autore != null) danno *= Impostazioni.forza(server, autore);
        event.setAmount(danno);
    }

    /** Sopra il livello standard le creature corrono anche un po' di piu'. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Mob m)) return;
        String id = id(m);
        if (id == null) return;
        double extra = Impostazioni.extra(event.getLevel().getServer(), id);
        AttributeInstance v = m.getAttribute(Attributes.MOVEMENT_SPEED);
        if (extra <= 0 || v == null || v.getModifier(SCATTO) != null) return;
        // la velocita' conta al quadrato (vedi Util.v): con la radice si arriva a +25%
        v.addTransientModifier(new AttributeModifier(SCATTO, "Livello McMistery",
                Math.sqrt(1.0D + 0.25D * extra) - 1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    /** /mcmistery  -> elenco;  /mcmistery <nome> <0-20>  (0 = disabilita). */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        var base = Commands.literal("mcmistery").requires(s -> s.hasPermission(2)).executes(c -> {
            MinecraftServer server = c.getSource().getServer();
            Impostazioni.VOCI.keySet().forEach(k -> c.getSource().sendSuccess(
                    () -> Component.literal(k + ": " + Impostazioni.livello(server, k)), false));
            return 1;
        });
        for (String k : Impostazioni.VOCI.keySet()) {
            base.then(Commands.literal(k).then(Commands.argument("livello", IntegerArgumentType.integer(0, Impostazioni.MASSIMO))
                    .executes(c -> {
                        int l = IntegerArgumentType.getInteger(c, "livello");
                        Impostazioni.get(c.getSource().getServer()).imposta(k, l);
                        c.getSource().sendSuccess(() -> Component.literal(k + " = " + l), true);
                        return 1;
                    })));
        }
        event.getDispatcher().register(base);
    }
}
