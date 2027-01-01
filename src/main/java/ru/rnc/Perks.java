package ru.rnc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.List;

public final class Perks {
    private record Perk(Holder<Attribute> attr, double value, Operation op) {}

    private static Perk add(Holder<Attribute> a, double v) { return new Perk(a, v, Operation.ADD_VALUE); }
    private static Perk percent(Holder<Attribute> a, double v) { return new Perk(a, v, Operation.ADD_MULTIPLIED_TOTAL); }

    // Здесь удобно менять баланс. 2 единицы здоровья = 1 сердце
    private static List<Perk> of(Race race) {
        return switch (race) {
            case HUMAN -> List.of(add(Attributes.GENERIC_MAX_HEALTH, 2), add(Attributes.GENERIC_LUCK, 1));
            case ELF -> List.of(add(Attributes.GENERIC_MAX_HEALTH, -2), add(Attributes.GENERIC_JUMP_STRENGTH, 0.12),
                    add(Attributes.GENERIC_SAFE_FALL_DISTANCE, 1));
            case DWARF -> List.of(percent(Attributes.PLAYER_BLOCK_BREAK_SPEED, 0.3), add(Attributes.GENERIC_ARMOR, 2),
                    percent(Attributes.GENERIC_MOVEMENT_SPEED, -0.1), percent(Attributes.GENERIC_SCALE, -0.15));
            case ORC -> List.of(add(Attributes.GENERIC_ATTACK_DAMAGE, 2), add(Attributes.GENERIC_MAX_HEALTH, 4));
            case UNDEAD -> List.of();
        };
    }

    private static List<Perk> of(Job job) {
        return switch (job) {
            case ASSASSIN -> List.of(add(Attributes.GENERIC_MAX_HEALTH, -6));
            case WARRIOR -> List.of(add(Attributes.GENERIC_MAX_HEALTH, 4), add(Attributes.GENERIC_KNOCKBACK_RESISTANCE, 0.3),
                    percent(Attributes.GENERIC_ATTACK_SPEED, -0.1));
            case BERSERKER -> List.of(add(Attributes.GENERIC_ARMOR, -2));
            case ARCHER -> List.of(add(Attributes.GENERIC_ATTACK_DAMAGE, -2));
            case PALADIN -> List.of(percent(Attributes.GENERIC_MOVEMENT_SPEED, -0.1));
        };
    }

    public static void applyAttributes(ServerPlayer p) {
        apply(p, "race", of(Race.valueOf(p.getAttached(RncMod.RACE))));
        apply(p, "job", of(Job.valueOf(p.getAttached(RncMod.JOB))));
    }

    private static ResourceLocation id(String source, Holder<Attribute> attr) {
        String name = attr.unwrapKey().orElseThrow().location().getPath().replace('.', '_');
        return ResourceLocation.fromNamespaceAndPath("rnc", source + "_" + name);
    }

    private static void apply(ServerPlayer p, String source, List<Perk> perks) {
        for (Perk perk : perks) {
            AttributeInstance inst = p.getAttribute(perk.attr());
            ResourceLocation id = id(source, perk.attr());
            if (inst != null && !inst.hasModifier(id)) {
                inst.addPermanentModifier(new AttributeModifier(id, perk.value(), perk.op()));
            }
        }
    }

    public static void clear(ServerPlayer p) {
        for (Race r : Race.values()) remove(p, "race", of(r));
        for (Job j : Job.values()) remove(p, "job", of(j));
    }

    private static void remove(ServerPlayer p, String source, List<Perk> perks) {
        for (Perk perk : perks) {
            AttributeInstance inst = p.getAttribute(perk.attr());
            if (inst != null) inst.removeModifier(id(source, perk.attr()));
        }
    }

    private static void effect(ServerPlayer p, Holder<MobEffect> e, int ticks) {
        p.addEffect(new MobEffectInstance(e, ticks, 0, true, false, true));
    }

    public static void tick(ServerPlayer p) {
        if (!p.hasAttached(RncMod.RACE) || !p.hasAttached(RncMod.JOB) || !p.isAlive() || p.isSpectator()) return;
        Race race = Race.valueOf(p.getAttached(RncMod.RACE));
        Job job = Job.valueOf(p.getAttached(RncMod.JOB));

        if (race == Race.ORC) p.causeFoodExhaustion(0.005f);
        if (race == Race.UNDEAD) p.removeEffect(MobEffects.POISON);

        if (p.tickCount % 20 != 0) return;
        applyAttributes(p); // восстанавливает бонусы после смерти

        if (race == Race.ELF) effect(p, MobEffects.NIGHT_VISION, 400);
        if (race == Race.UNDEAD) {
            effect(p, MobEffects.WATER_BREATHING, 100);
            BlockPos eyes = BlockPos.containing(p.getEyePosition());
            if (p.level().isDay() && p.level().canSeeSky(eyes) && !p.isInWaterRainOrBubble()
                    && p.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
                p.igniteForSeconds(3);
            }
        }

        if (job == Job.ASSASSIN) effect(p, MobEffects.MOVEMENT_SPEED, 100);
        if (job == Job.BERSERKER && p.getHealth() <= p.getMaxHealth() / 2) effect(p, MobEffects.DAMAGE_BOOST, 40);
        if (job == Job.PALADIN) {
            if (p.tickCount % 100 == 0) p.heal(1);
            if (p.tickCount % 40 == 0) {
                p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(4),
                                m -> m.getType().is(EntityTypeTags.UNDEAD))
                        .forEach(m -> m.hurt(p.damageSources().magic(), 2));
            }
        }
    }
}
