package ru.rnc.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import ru.rnc.Net;

public class RncClient implements ClientModInitializer {
    private static boolean pending;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(Net.OpenMenu.TYPE, (payload, context) -> pending = true);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> pending = false);
        // Ждём, пока закроется экран загрузки
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (pending && client.player != null && client.screen == null) {
                pending = false;
                client.setScreen(new ChooseScreen());
            }
        });
    }
}
