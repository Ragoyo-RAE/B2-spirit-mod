package com.b2;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public class B2Mod implements ModInitializer {
    static EntityType<B2Entity> B2;
    static EntityType<BombEntity> BOMB;

    @Override
    public void onInitialize() {
        B2 = Registry.register(BuiltInRegistries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("b2bomber", "b2"),
                EntityType.Builder.<B2Entity>of(B2Entity::new, MobCategory.MISC)
                        .sized(4f, 1.2f).clientTrackingRange(16).updateInterval(1).build("b2"));
        BOMB = Registry.register(BuiltInRegistries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("b2bomber", "fatman"),
                EntityType.Builder.<BombEntity>of(BombEntity::new, MobCategory.MISC)
                        .sized(1.5f, 1.5f).clientTrackingRange(16).updateInterval(1).build("fatman"));

        PayloadTypeRegistry.playC2S().register(Net.Drop.TYPE, Net.Drop.CODEC);
        PayloadTypeRegistry.playS2C().register(Net.Blast.TYPE, Net.Blast.CODEC);
        PayloadTypeRegistry.playS2C().register(Net.Target.TYPE, Net.Target.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(Net.Drop.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            if (player.getVehicle() instanceof B2Entity plane) plane.drop();
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
                Commands.literal("b2").requires(s -> s.hasPermission(2))
                        .executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            B2Entity plane = new B2Entity(B2, p.serverLevel());
                            plane.moveTo(p.getX(), p.getY() + 1, p.getZ(), p.getYRot(), 0);
                            p.serverLevel().addFreshEntity(plane);
                            p.startRiding(plane, true);
                            c.getSource().sendSuccess(() -> Component.literal(
                                    "W/S = speed, look = steer, T = drop, Shift = get out"), false);
                            return 1;
                        })
                        .then(Commands.literal("target")
                                .then(Commands.argument("x", IntegerArgumentType.integer())
                                        .then(Commands.argument("z", IntegerArgumentType.integer())
                                                .executes(c -> {
                                                    ServerPlayNetworking.send(c.getSource().getPlayerOrException(),
                                                            new Net.Target(IntegerArgumentType.getInteger(c, "x"),
                                                                    IntegerArgumentType.getInteger(c, "z")));
                                                    return 1;
                                                }))))));

        ServerTickEvents.END_WORLD_TICK.register(Nuke::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> Nuke.clear());
    }
}
