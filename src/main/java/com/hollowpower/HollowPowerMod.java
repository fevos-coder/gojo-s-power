package com.hollowpower;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.Identifier;

public class HollowPowerMod implements ModInitializer {
    public static final String MOD_ID = "hollowpower";
    public static final Identifier ACTIVATE_PACKET = new Identifier(MOD_ID, "activate");
    public static final Identifier STATE_PACKET = new Identifier(MOD_ID, "state");
    public static final Identifier POSE_PACKET = new Identifier(MOD_ID, "pose");

    @Override
    public void onInitialize() {
        ServerPlayNetworking.registerGlobalReceiver(ACTIVATE_PACKET,
                (server, player, handler, buf, sender) -> server.execute(() -> AbilityManager.start(player)));
        ServerTickEvents.END_SERVER_TICK.register(AbilityManager::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> AbilityManager.onDisconnect(handler.player));
    }
}
