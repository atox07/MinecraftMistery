package it.mcmistery;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(McMistery.MODID)
public class McMistery {
    public static final String MODID = "mcmistery";

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // ---------- blocco ----------
    public static final RegistryObject<Block> BLOCCO_NULLO = BLOCKS.register("blocco_nullo",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                    .strength(1.5F, 6.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> BLOCCO_NULLO_ITEM = ITEMS.register("blocco_nullo",
            () -> new BlockItem(BLOCCO_NULLO.get(), new Item.Properties()));

    // ---------- entita' ----------
    public static final RegistryObject<EntityType<EntityWhiteEnderman>> ENDERMAN_BIANCO =
            mob("enderman_bianco", EntityWhiteEnderman::new, MobCategory.MONSTER, 0.6F, 2.9F, 8, true);
    public static final RegistryObject<EntityType<EntityNull>> NULL =
            mob("null", EntityNull::new, MobCategory.MISC, 0.6F, 1.8F, 8, true);
    public static final RegistryObject<EntityType<EntityWither4>> WITHER4 =
            mob("wither4", EntityWither4::new, MobCategory.MONSTER, 1.8F, 4.0F, 10, true);
    public static final RegistryObject<EntityType<EntityIntruder>> INTRUDER =
            mob("intruder", EntityIntruder::new, MobCategory.MISC, 0.6F, 1.8F, 8, false);
    public static final RegistryObject<EntityType<EntityError>> ERROR =
            mob("error", EntityError::new, MobCategory.MISC, 0.6F, 1.8F, 8, true);
    public static final RegistryObject<EntityType<EntityFrostGirl>> FROSTGIRL =
            mob("frostgirl", EntityFrostGirl::new, MobCategory.MISC, 0.6F, 1.8F, 10, false);
    public static final RegistryObject<EntityType<EntityNegative>> NEGATIVE =
            mob("negative", EntityNegative::new, MobCategory.MISC, 0.6F, 1.8F, 8, false);
    public static final RegistryObject<EntityType<EntityBloodCreeper>> BLOOD_CREEPER =
            mob("blood_creeper", EntityBloodCreeper::new, MobCategory.MISC, 0.6F, 1.7F, 8, true);
    public static final RegistryObject<EntityType<EntityHerobrine>> HEROBRINE =
            mob("herobrine", EntityHerobrine::new, MobCategory.MISC, 0.6F, 1.8F, 8, true);
    public static final RegistryObject<EntityType<EntityE303>> ENTITY303 =
            mob("entity303", EntityE303::new, MobCategory.MISC, 0.6F, 1.8F, 8, true);
    public static final RegistryObject<EntityType<EntityLick>> LICK =
            mob("lick", EntityLick::new, MobCategory.MISC, 0.6F, 1.8F, 8, false);
    public static final RegistryObject<EntityType<EntityM458>> ENTITY_M458 =
            mob("entity_m458", EntityM458::new, MobCategory.MISC, 0.6F, 1.8F, 8, true);
    public static final RegistryObject<EntityType<EntityRedSteve>> REDSTEVE =
            mob("redsteve", EntityRedSteve::new, MobCategory.MISC, 0.6F, 1.8F, 8, false);

    public static final RegistryObject<EntityType<EntityGhostCreeper>> GHOST_CREEPER =
            mob("ghost_creeper", EntityGhostCreeper::new, MobCategory.MISC, 0.6F, 1.7F, 8, true);

    public static final RegistryObject<EntityType<EntityLagtity>> LAGTITY =
            mob("lagtity", EntityLagtity::new, MobCategory.MISC, 0.6F, 1.8F, 8, true);

    private static <T extends Mob> RegistryObject<EntityType<T>> mob(String nome, EntityType.EntityFactory<T> factory,
            MobCategory cat, float w, float h, int range, boolean fuoco) {
        return ENTITIES.register(nome, () -> {
            EntityType.Builder<T> b = EntityType.Builder.of(factory, cat).sized(w, h).clientTrackingRange(range);
            if (fuoco) b.fireImmune();
            return b.build(nome);
        });
    }

    // ---------- uova ----------
    private static final int BIANCO = 0xFFFFFF, VERDE = 0x00E640;

    public static final RegistryObject<Item> UOVO_ENDERMAN_BIANCO = egg("uovo_enderman_bianco", BIANCO, VERDE, ctx -> {
        EntityWhiteEnderman e = spawn(ENDERMAN_BIANCO, ctx);
        e.setPersistenceRequired();
        return consuma(ctx);
    });
    public static final RegistryObject<Item> UOVO_NULL = egg("uovo_null", 0x111111, 0xFF0000, ctx -> {
        EntityNull n = ENTITY_NULL(ctx);
        // accovacciato: prova subito il jumpscare. Questo uovo non si consuma.
        if (ctx.getPlayer() instanceof ServerPlayer sp && sp.isShiftKeyDown()) n.jumpscare(sp);
        ctx.getLevel().addFreshEntity(n);
        return InteractionResult.SUCCESS;
    });
    public static final RegistryObject<Item> UOVO_WITHER4 = egg("uovo_wither4", BIANCO, VERDE, ctx -> {
        EntityWither4 e = create(WITHER4, ctx);
        e.makeInvulnerable();
        ctx.getLevel().addFreshEntity(e);
        return consuma(ctx);
    });
    public static final RegistryObject<Item> UOVO_INTRUDER = egg("uovo_intruder", BIANCO, VERDE, ctx -> {
        Vec3 p = posto(ctx);
        // con Shift compare la versione gigante
        IntruderEvents.entra(ctx.getLevel(), p.x, p.y, p.z, ctx.getPlayer() != null && ctx.getPlayer().isShiftKeyDown());
        return consuma(ctx);
    });
    public static final RegistryObject<Item> UOVO_ERROR = egg("uovo_error", BIANCO, VERDE, ctx -> {
        spawn(ERROR, ctx);
        return consuma(ctx);
    });
    public static final RegistryObject<Item> UOVO_FROSTGIRL = egg("uovo_frostgirl", BIANCO, VERDE, ctx -> {
        Vec3 p = posto(ctx);
        FrostEvents.entra(ctx.getLevel(), p.x, p.y, p.z);
        return consuma(ctx);
    });
    public static final RegistryObject<Item> UOVO_NEGATIVE = egg("uovo_negative", BIANCO, VERDE, ctx -> {
        spawn(NEGATIVE, ctx);
        return consuma(ctx);
    });
    public static final RegistryObject<Item> UOVO_SANGUE = egg("uovo_sangue", BIANCO, VERDE, ctx -> {
        spawn(BLOOD_CREEPER, ctx);
        return consuma(ctx);
    });
    public static final RegistryObject<Item> UOVO_HEROBRINE = egg("uovo_herobrine", BIANCO, VERDE, ctx -> {
        // compare lontano, come nel gioco normale
        if (ctx.getPlayer() instanceof ServerPlayer sp && HeroEvents.spawna(sp)) return consuma(ctx);
        return InteractionResult.SUCCESS;
    });
    public static final RegistryObject<Item> UOVO_ENTITY303 = egg("uovo_entity303", BIANCO, VERDE, ctx -> {
        if (ctx.getPlayer() instanceof ServerPlayer sp && E303Events.spawna(sp)) return consuma(ctx);
        return InteractionResult.SUCCESS;
    });
    public static final RegistryObject<Item> UOVO_LICK = egg("uovo_lick", BIANCO, VERDE, ctx -> {
        if (!(ctx.getPlayer() instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        // con Shift lascia solo una L (o una croce) sul terreno
        if (sp.isShiftKeyDown()) LickEvents.segno(sp, sp.getRandom().nextBoolean());
        else if (LickEvents.appariDietro(sp)) return consuma(ctx);
        return InteractionResult.SUCCESS;
    });
    public static final RegistryObject<Item> UOVO_M458 = egg("uovo_m458", BIANCO, VERDE, ctx -> {
        if (ctx.getPlayer() instanceof ServerPlayer sp && Util.persisted(sp).getInt("m458") == 0) {
            M458Events.inizia(sp);
            return consuma(ctx);
        }
        return InteractionResult.SUCCESS;
    });
    public static final RegistryObject<Item> UOVO_REDSTEVE = egg("uovo_redsteve", BIANCO, VERDE, ctx -> {
        if (ctx.getPlayer() instanceof ServerPlayer sp) {
            RedSteveEvents.costruisciCasetta(sp, 5, true);
            return consuma(ctx);
        }
        return InteractionResult.SUCCESS;
    });

    public static final RegistryObject<Item> UOVO_GHOST_CREEPER = egg("uovo_ghost_creeper", BIANCO, VERDE, ctx -> {
        spawn(GHOST_CREEPER, ctx);
        return consuma(ctx);
    });

    public static final RegistryObject<Item> UOVO_LAGTITY = egg("uovo_lagtity", BIANCO, VERDE, ctx -> {
        if (ctx.getPlayer() instanceof ServerPlayer sp && LagtityEvents.inizia(sp)) return consuma(ctx);
        return InteractionResult.SUCCESS;
    });

    private static RegistryObject<Item> egg(String nome, int c1, int c2, EggItem.Use use) {
        return ITEMS.register(nome, () -> new EggItem(c1, c2, use));
    }

    private static Vec3 posto(UseOnContext ctx) {
        return Vec3.atBottomCenterOf(ctx.getClickedPos().relative(ctx.getClickedFace()));
    }

    private static <T extends Mob> T create(RegistryObject<EntityType<T>> tipo, UseOnContext ctx) {
        T e = tipo.get().create(ctx.getLevel());
        Vec3 p = posto(ctx);
        e.moveTo(p.x, p.y, p.z, ctx.getLevel().random.nextFloat() * 360.0F, 0.0F);
        return e;
    }

    private static <T extends Mob> T spawn(RegistryObject<EntityType<T>> tipo, UseOnContext ctx) {
        T e = create(tipo, ctx);
        ctx.getLevel().addFreshEntity(e);
        return e;
    }

    private static EntityNull ENTITY_NULL(UseOnContext ctx) {
        return create(NULL, ctx);
    }

    private static InteractionResult consuma(UseOnContext ctx) {
        Player p = ctx.getPlayer();
        if (p != null && !p.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        return InteractionResult.SUCCESS;
    }

    // ---------- scheda creativa ----------
    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("mcmistery", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.mcmistery"))
            .icon(() -> new ItemStack(UOVO_ENDERMAN_BIANCO.get()))
            .displayItems((params, output) -> {
                for (RegistryObject<Item> i : ITEMS.getEntries()) output.accept(i.get());
            })
            .build());

    public McMistery() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
        bus.addListener(this::setup);
        bus.addListener(this::attributi);
        bus.addListener(this::spawnPlacement);
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(Net::register);
    }

    private void attributi(EntityAttributeCreationEvent e) {
        // creature "senza corpo": restano ferme, le muove il codice
        e.put(NULL.get(), Mob.createMobAttributes().build());
        e.put(ERROR.get(), Mob.createMobAttributes().build());
        e.put(GHOST_CREEPER.get(), Mob.createMobAttributes().build());
        e.put(LAGTITY.get(), Mob.createMobAttributes().build());
        e.put(BLOOD_CREEPER.get(), Mob.createMobAttributes().build());
        e.put(HEROBRINE.get(), Mob.createMobAttributes().build());
        e.put(ENTITY303.get(), Mob.createMobAttributes().build());
        e.put(ENTITY_M458.get(), Mob.createMobAttributes().build());

        e.put(ENDERMAN_BIANCO.get(), Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 60.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 32.0D).build());
        e.put(WITHER4.get(), WitherBoss.createAttributes().add(Attributes.MAX_HEALTH, 600.0D).build());

        // creature che camminano: velocita' 1.0 e poi si regola con il moltiplicatore
        e.put(LICK.get(), Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0D)
                .add(Attributes.MOVEMENT_SPEED, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 64.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D).build());
        e.put(NEGATIVE.get(), Mob.createMobAttributes()
                .add(Attributes.MOVEMENT_SPEED, 1.0D).add(Attributes.FOLLOW_RANGE, 48.0D).build());
        e.put(INTRUDER.get(), Mob.createMobAttributes()
                .add(Attributes.MOVEMENT_SPEED, 1.0D).add(Attributes.FOLLOW_RANGE, 32.0D).build());
        e.put(FROSTGIRL.get(), Mob.createMobAttributes()
                .add(Attributes.MOVEMENT_SPEED, 1.0D).add(Attributes.FOLLOW_RANGE, 40.0D).build());
        e.put(REDSTEVE.get(), Mob.createMobAttributes()
                .add(Attributes.MOVEMENT_SPEED, 1.0D).add(Attributes.FOLLOW_RANGE, 48.0D).build());
    }

    private void spawnPlacement(SpawnPlacementRegisterEvent e) {
        e.register(ENDERMAN_BIANCO.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                EntityWhiteEnderman::puoiSpawnare, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
