package dev.munebase.gravity_api;

import net.minecraft.core.Direction;
import dev.munebase.gravity_api.api.GravityChangerAPI;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import dev.munebase.gravity_api.api.RotationParameters;
import dev.munebase.gravity_api.command.GravityCommand;
import dev.munebase.gravity_api.config.GravityChangerConfig;
import dev.munebase.gravity_api.item.ModItems;
import dev.munebase.gravity_api.item.Verifier;
import dev.munebase.gravity_api.util.GravityAttachments;
import dev.munebase.gravity_api.util.GravityDirectionComponent;
import dev.munebase.gravity_api.util.GravityPackets;
import dev.munebase.gravity_api.util.NetworkUtil;
import dev.munebase.gravity_api.util.packet.DefaultGravityPacket;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.function.Supplier;

@Mod(GravityChangerMod.MOD_ID)
public class GravityChangerMod {
    public static final String MOD_ID = "gravity_api";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    private static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);
    public static final Supplier<CreativeModeTab> GRAVITY_CHANGER_GROUP = CREATIVE_TABS.register("general", () -> CreativeModeTab.builder()
            .icon(() -> ModItems.GRAVITY_CHANGER_UP.get().getDefaultInstance())
            .title(Component.translatable("itemGroup.gravity_api.general"))
            .displayItems((params, output) -> ModItems.ITEMS.getEntries().forEach(item -> output.accept(item.get())))
            .build());

    public GravityChangerMod(IEventBus modBus, ModContainer container) {
        DefaultGravityPacket.VERIFIERS.register(Verifier.FIELD_GRAVITY_SOURCE, Verifier::check);

        GravityAttachments.ATTACHMENT_TYPES.register(modBus);
        ModItems.ITEMS.register(modBus);
        CREATIVE_TABS.register(modBus);
        modBus.addListener(GravityPackets::registerPackets);

        container.registerConfig(ModConfig.Type.CLIENT, GravityChangerConfig.CLIENT_SPEC);
        container.registerConfig(ModConfig.Type.SERVER, GravityChangerConfig.SERVER_SPEC);
        modBus.register(GravityChangerConfig.class);

        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> GravityCommand.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener(GravityChangerMod::onEntityTick);
        NeoForge.EVENT_BUS.addListener(GravityChangerMod::onStartTracking);
        NeoForge.EVENT_BUS.addListener(GravityChangerMod::onPlayerClone);
        NeoForge.EVENT_BUS.addListener(GravityChangerMod::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(GravityChangerMod::onPlayerChangedDimension);
        NeoForge.EVENT_BUS.addListener(GravityChangerMod::onCanPlayerSleep);
    }

    public static ResourceLocation asResource(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private static void onEntityTick(EntityTickEvent.Post event) {
        tickGravity(event.getEntity());
    }

    /**
     * Per-tick gravity update (timed gravity, initial sync). EntityTickEvent covers non-passengers; EntityMixin calls
     * this from rideTick for passengers. Riders take their vehicle's gravity, so they get gravity data even without any.
     */
    public static void tickGravity(Entity entity) {
        if (entity.hasData(GravityAttachments.GRAVITY) || entity.getVehicle() != null) {
            entity.getData(GravityAttachments.GRAVITY).tick();
        }
    }

    // A player who starts seeing an entity needs its current gravity
    private static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget().hasData(GravityAttachments.GRAVITY) && event.getEntity() instanceof ServerPlayer player) {
            NetworkUtil.sendFullState(event.getTarget(), player, new RotationParameters(false, false, false, 0), true);
        }
    }

    // Respawning after death keeps gravity unless resetGravityOnRespawn; any other clone (leaving the End) always keeps it.
    private static void onPlayerClone(PlayerEvent.Clone event) {
        Player original = event.getOriginal();
        Player respawned = event.getEntity();
        if (!original.hasData(GravityAttachments.GRAVITY) || respawned.hasData(GravityAttachments.GRAVITY)) return;
        if (event.isWasDeath() && GravityChangerConfig.resetGravityOnRespawn) return;

        CompoundTag tag = new CompoundTag();
        original.getData(GravityAttachments.GRAVITY).writeToNbt(tag, respawned.registryAccess());
        GravityDirectionComponent copy = new GravityDirectionComponent(respawned);
        copy.readFromNbt(tag, respawned.registryAccess());
        respawned.setData(GravityAttachments.GRAVITY, copy);
    }

    // Unless the server allows it, no sleeping while your gravity isn't pointing down
    private static void onCanPlayerSleep(CanPlayerSleepEvent event) {
        if (event.getProblem() != null || GravityChangerConfig.allowSleepingInChangedGravity) return;
        if (GravityChangerAPI.getGravityDirection(event.getEntity()) == Direction.DOWN) return;
        event.setProblem(Player.BedSleepingProblem.OTHER_PROBLEM);
        event.getEntity().displayClientMessage(Component.translatable("gravity_api.bed.changed_gravity"), true);
    }

    private static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        syncDimensionStrength(event.getEntity());
    }

    private static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        syncDimensionStrength(event.getEntity());
    }

    private static void syncDimensionStrength(Player player) {
        Level level = player.level();
        if (player instanceof ServerPlayer serverPlayer && level.hasData(GravityAttachments.DIMENSION_STRENGTH)) {
            level.getData(GravityAttachments.DIMENSION_STRENGTH).syncTo(serverPlayer);
        }
    }
}
