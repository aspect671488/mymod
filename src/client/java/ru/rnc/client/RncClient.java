package ru.rnc.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;
import ru.rnc.Net;

public class RncClient implements ClientModInitializer {
    private static Net.Open pending;

    @Override
    public void onInitializeClient() {
        KeyMapping ability = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.rnc.ability", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.rnc"));
        KeyMapping tree = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.rnc.tree", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.rnc"));

        // тайные сферы дворфа: синяя, красная, фиолетовая
        int[] codes = {GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_V};
        KeyMapping[] spheres = new KeyMapping[4];
        for (int i = 0; i < 4; i++) {
            spheres[i] = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                    "key.rnc.sphere" + i, InputConstants.Type.KEYSYM, codes[i], "key.categories.rnc"));
        }

        ClientPlayNetworking.registerGlobalReceiver(Net.Open.TYPE, (msg, context) -> pending = msg);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> pending = null);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            while (ability.consumeClick()) ClientPlayNetworking.send(new Net.Act(2, 0));
            while (tree.consumeClick()) ClientPlayNetworking.send(new Net.Act(3, 0));
            for (int i = 0; i < 4; i++) {
                while (spheres[i].consumeClick()) ClientPlayNetworking.send(new Net.Act(4, i));
            }
            if (pending != null && (client.screen == null || client.screen instanceof SkillScreen)) {
                client.setScreen(pending.choose() ? new ChooseScreen() : new SkillScreen(pending.role(), pending.skills()));
                pending = null;
            }
        });
    }
}
