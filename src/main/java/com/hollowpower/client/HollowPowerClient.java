package com.hollowpower.client;

import com.hollowpower.HollowPowerMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.UUID;

public class HollowPowerClient implements ClientModInitializer {
    private static KeyBinding activateKey;

    @Override
    public void onInitializeClient() {
        activateKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.hollowpower.activate", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.hollowpower"));

        ClientPlayNetworking.registerGlobalReceiver(HollowPowerMod.STATE_PACKET, (client, handler, buf, sender) -> {
            int phase = buf.readUnsignedByte();
            int tick = buf.readInt();
            Vec3d anchor = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
            Vec3d aim = new Vec3d(buf.readFloat(), buf.readFloat(), buf.readFloat());
            float wave = buf.readFloat();
            boolean cinematic = buf.readBoolean();
            client.execute(() -> CinematicCamera.onState(client, phase, tick, anchor, aim, wave, cinematic));
        });

        ClientPlayNetworking.registerGlobalReceiver(HollowPowerMod.POSE_PACKET, (client, handler, buf, sender) -> {
            UUID id = buf.readUuid();
            int pose = buf.readUnsignedByte();
            client.execute(() -> PoseClient.set(id, pose));
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (activateKey.wasPressed()) {
                if (client.player == null) continue;
                if (CinematicCamera.isActive()) CinematicCamera.skip(client);   // camera cholar somoy H = skip
                else ClientPlayNetworking.send(HollowPowerMod.ACTIVATE_PACKET, PacketByteBufs.create());
            }
            CinematicCamera.tick(client);
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            CinematicCamera.stop(client);
            PoseClient.clear();
        });
    }
}
