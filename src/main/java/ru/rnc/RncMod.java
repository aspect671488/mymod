package ru.rnc;

import com.mojang.brigadier.Command;
import com.mojang.serialization.Codec;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class RncMod implements ModInitializer {
    public static final AttachmentType<String> ROLE = AttachmentRegistry.<String>builder()
            .persistent(Codec.STRING).copyOnDeath()
            .buildAndRegister(ResourceLocation.fromNamespaceAndPath("rnc", "role"));
    public static final AttachmentType<Integer> SKILLS = AttachmentRegistry.<Integer>builder()
            .persistent(Codec.INT).copyOnDeath()
            .buildAndRegister(ResourceLocation.fromNamespaceAndPath("rnc", "skills"));

    public static Item STONE;

    public static Role role(ServerPlayer p) {
        String name = p.getAttached(ROLE);
        return name == null ? null : Role.valueOf(name);
    }

    public static int skills(ServerPlayer p) {
        Integer mask = p.getAttached(SKILLS);
        return mask == null ? 0 : mask;
    }

    private static void openTree(ServerPlayer p) {
        Role r = role(p);
        ServerPlayNetworking.send(p, new Net.Open(r == null, r == null ? -1 : r.ordinal(), skills(p)));
    }

    @Override
    public void onInitialize() {
        STONE = Registry.register(BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath("rnc", "rebirth_stone"), new RebirthStone());
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(e -> e.accept(STONE));

        PayloadTypeRegistry.playS2C().register(Net.Open.TYPE, Net.Open.CODEC);
        PayloadTypeRegistry.playC2S().register(Net.Act.TYPE, Net.Act.CODEC);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            // если игра закрылась во время превращения, убираем полёт
            if (role(handler.getPlayer()) == Role.VAMPIRE) Magic.land(handler.getPlayer());
            if (!handler.getPlayer().hasAttached(ROLE)) sender.sendPacket(new Net.Open(true, -1, 0));
        });

        ServerPlayNetworking.registerGlobalReceiver(Net.Act.TYPE, (msg, context) -> {
            ServerPlayer p = context.player();
            int v = msg.value();
            switch (msg.kind()) {
                case 0 -> choose(p, v);
                case 1 -> learn(p, v);
                case 2 -> Skills.use(p);
                case 3 -> openTree(p);
                case 4 -> Magic.secret(p, v);
                default -> { }
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            server.getPlayerList().getPlayers().forEach(Perks::tick);
            Magic.tick();
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> Magic.stop(handler.getPlayer()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> Magic.forget());

        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (Magic.isLostBat(entity)) { entity.discard(); return; }
            if (entity instanceof AbstractArrow arrow && arrow.getOwner() instanceof ServerPlayer p
                    && role(p) == Role.ARCHER && arrow.addTag("rnc_boosted")) {
                arrow.setBaseDamage(arrow.getBaseDamage() * 1.3);
            }
        });

        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, killer, victim) -> {
            if (killer instanceof ServerPlayer p
                    && (role(p) == Role.VAMPIRE || role(p) == Role.NECROMANCER)) p.heal(4);
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) ->
                dispatcher.register(Commands.literal("rncreset")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            reset(p);
                            ServerPlayNetworking.send(p, new Net.Open(true, -1, 0));
                            return Command.SINGLE_SUCCESS;
                        })));
    }

    private static void reset(ServerPlayer p) {
        Magic.stop(p);
        p.removeAttached(ROLE);
        p.removeAttached(SKILLS);
        Perks.clear(p);
        p.removeAllEffects();
    }

    private static void choose(ServerPlayer p, int v) {
        if (v < 0 || v >= Role.values().length) return;
        Role next = Role.values()[v];
        Role old = role(p);
        if (old == next) return;
        if (old != null) { // смена роли стоит один Камень перерождения
            ItemStack stone = p.getItemInHand(InteractionHand.MAIN_HAND);
            if (!stone.is(STONE)) stone = p.getItemInHand(InteractionHand.OFF_HAND);
            if (!stone.is(STONE)) return;
            stone.shrink(1);
            reset(p);
        }
        p.setAttached(ROLE, next.name());
        Perks.apply(p);
        if (old == null) { // набор выдаётся только в первый раз
            p.setHealth(p.getMaxHealth());
            Kits.give(p, next);
        }
    }

    private static void learn(ServerPlayer p, int v) {
        if (role(p) == null || v < 0 || v >= Node.values().length) return;
        Node node = Node.values()[v];
        int mask = skills(p);
        if (node.in(mask) || p.experienceLevel < node.cost) return;
        if (node.parent >= 0 && !Node.values()[node.parent].in(mask)) return;
        p.giveExperienceLevels(-node.cost);
        p.setAttached(SKILLS, mask | (1 << v));
        Perks.apply(p);
        openTree(p);
    }
}
