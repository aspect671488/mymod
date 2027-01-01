package ru.rnc;

import com.mojang.brigadier.Command;
import com.mojang.serialization.Codec;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.AbstractArrow;

public class RncMod implements ModInitializer {
    // Выбор хранится в игроке и переживает смерть и перезаход
    public static final AttachmentType<String> RACE = text("race");
    public static final AttachmentType<String> JOB = text("job");

    private static AttachmentType<String> text(String name) {
        return AttachmentRegistry.<String>builder()
                .persistent(Codec.STRING).copyOnDeath()
                .buildAndRegister(ResourceLocation.fromNamespaceAndPath("rnc", name));
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(Net.OpenMenu.TYPE, Net.OpenMenu.CODEC);
        PayloadTypeRegistry.playC2S().register(Net.Choose.TYPE, Net.Choose.CODEC);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!handler.getPlayer().hasAttached(RACE)) sender.sendPacket(new Net.OpenMenu());
        });

        ServerPlayNetworking.registerGlobalReceiver(Net.Choose.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            if (player.hasAttached(RACE)) return;
            if (payload.race() < 0 || payload.race() >= Race.values().length) return;
            if (payload.job() < 0 || payload.job() >= Job.values().length) return;
            Job job = Job.values()[payload.job()];
            player.setAttached(RACE, Race.values()[payload.race()].name());
            player.setAttached(JOB, job.name());
            Perks.applyAttributes(player);
            player.setHealth(player.getMaxHealth());
            Kits.give(player, job);
        });

        ServerTickEvents.END_SERVER_TICK.register(server ->
                server.getPlayerList().getPlayers().forEach(Perks::tick));

        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof AbstractArrow arrow && arrow.getOwner() instanceof ServerPlayer p
                    && Job.ARCHER.name().equals(p.getAttached(JOB)) && arrow.addTag("rnc_boosted")) {
                arrow.setBaseDamage(arrow.getBaseDamage() * 1.3);
            }
        });

        // /rncreset - выбрать заново (нужны права оператора / читы)
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) ->
                dispatcher.register(Commands.literal("rncreset")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            p.removeAttached(RACE);
                            p.removeAttached(JOB);
                            Perks.clear(p);
                            p.removeAllEffects();
                            ServerPlayNetworking.send(p, new Net.OpenMenu());
                            return Command.SINGLE_SUCCESS;
                        })));
    }
}
