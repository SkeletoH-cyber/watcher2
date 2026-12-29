package dev.watcher;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public class Watcher implements ModInitializer {
    public static final String ID = "watcher";

    public static final EntityType<WatcherEntity> ENTITY = Registry.register(Registries.ENTITY_TYPE, id("watcher"),
            EntityType.Builder.create(WatcherEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.9f, 2.95f).maxTrackingRange(10).build("watcher"));

    public static final SoundEvent BREATH = sound("breath");
    public static final SoundEvent KNOCK = sound("knock");
    public static final SoundEvent GROWL = sound("growl");
    public static final SoundEvent SCREAM = sound("scream");
    public static final SoundEvent HEART = sound("heart");
    public static final SoundEvent IGNITE = sound("ignite");

    public static final net.minecraft.registry.RegistryKey<net.minecraft.world.World> FOREST =
            net.minecraft.registry.RegistryKey.of(net.minecraft.registry.RegistryKeys.WORLD, Identifier.of(ID, "forest"));

    public static Identifier id(String path) { return Identifier.of(ID, path); }

    private static SoundEvent sound(String name) {
        return Registry.register(Registries.SOUND_EVENT, id(name), SoundEvent.of(id(name)));
    }

    @Override
    public void onInitialize() {
        Config.load();
        FabricDefaultAttributeRegistry.register(ENTITY, WatcherEntity.attributes());
        Item egg = Registry.register(Registries.ITEM, id("watcher_spawn_egg"),
                new SpawnEggItem(ENTITY, 0x0b0b0d, 0xd8d2c0, new Item.Settings()));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(e -> e.add(egg));

        ServerTickEvents.END_SERVER_TICK.register(Director::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> Lights.remove(server, handler.player.getUuid()));
        ServerLifecycleEvents.SERVER_STOPPING.register(Lights::clear);
        ServerLifecycleEvents.SERVER_STARTED.register(Lights::cleanLeftovers);

        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
                CommandManager.literal("watcher").requires(s -> s.hasPermissionLevel(2))
                        .then(CommandManager.literal("phase").then(CommandManager.argument("n", IntegerArgumentType.integer(1, 4))
                                .executes(c -> Director.setPhase(c.getSource(), IntegerArgumentType.getInteger(c, "n")))))
                        .then(CommandManager.literal("summon").executes(c -> Director.force(c.getSource())))
                        .then(CommandManager.literal("habits").executes(c -> Director.habits(c.getSource())))));
    }
}
