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
    private static List<Perk> of(Role role) {
        return switch (role) {
            case HUMAN -> List.of(add(Attributes.MAX_HEALTH, 2), add(Attributes.LUCK, 1));
            case ELF -> List.of(add(Attributes.MAX_HEALTH, -2), add(Attributes.JUMP_STRENGTH, 0.12),
                    add(Attributes.SAFE_FALL_DISTANCE, 1));
            case DWARF -> List.of(percent(Attributes.BLOCK_BREAK_SPEED, 0.3), add(Attributes.ARMOR, 2),
                    percent(Attributes.SCALE, -0.15));
            case ORC -> List.of(add(Attributes.ATTACK_DAMAGE, 2), add(Attributes.MAX_HEALTH, 4));
            case UNDEAD, VAMPIRE -> List.of();
            case DRAGONBORN -> List.of(add(Attributes.MAX_HEALTH, 2), percent(Attributes.ATTACK_SPEED, -0.1));
            case ASSASSIN -> List.of(add(Attributes.MAX_HEALTH, -6));
            case WARRIOR -> List.of(add(Attributes.MAX_HEALTH, 4), add(Attributes.KNOCKBACK_RESISTANCE, 0.3),
                    percent(Attributes.ATTACK_SPEED, -0.1));
            case BERSERKER -> List.of(add(Attributes.ARMOR, -2));
            case ARCHER -> List.of(add(Attributes.ATTACK_DAMAGE, -2));
            case PALADIN -> List.of(percent(Attributes.MOVEMENT_SPEED, -0.1));
            case MAGE -> List.of(add(Attributes.MAX_HEALTH, -4));
            case NECROMANCER -> List.of(add(Attributes.MAX_HEALTH, -2));
        };
    }

    private static List<Perk> of(Node node) {
        return switch (node) {
            case VITALITY -> List.of(add(Attributes.MAX_HEALTH, 4));
            case TOUGH -> List.of(add(Attributes.ARMOR, 4));
            case ABILITY, MASTERY -> List.of();
        };
    }

    public static void apply(ServerPlayer p) {
        apply(p, "role", of(RncMod.role(p)));
        for (Node n : Node.values()) {
            if (n.in(RncMod.skills(p))) apply(p, "node" + n.ordinal(), of(n));
        }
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
        for (Role r : Role.values()) remove(p, "role", of(r));
        for (Node n : Node.values()) remove(p, "node" + n.ordinal(), of(n));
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
        Role role = RncMod.role(p);
        if (role == null || !p.isAlive() || p.isSpectator()) return;

        if (role == Role.ORC) p.causeFoodExhaustion(0.005f);
        if (role == Role.UNDEAD) p.removeEffect(MobEffects.POISON);

        if (p.tickCount % 20 != 0) return;
        apply(p);

        if (role == Role.ELF || role == Role.VAMPIRE || role == Role.NECROMANCER) effect(p, MobEffects.NIGHT_VISION, 400);
        if (role == Role.UNDEAD) effect(p, MobEffects.WATER_BREATHING, 100);
        if (role == Role.DRAGONBORN || role == Role.MAGE) effect(p, MobEffects.FIRE_RESISTANCE, 100);
        if (role == Role.UNDEAD || role == Role.VAMPIRE) {
            BlockPos eyes = BlockPos.containing(p.getEyePosition());
            if (p.level().isDay() && p.level().canSeeSky(eyes) && !p.isInWaterRainOrBubble()
                    && p.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
                p.igniteForSeconds(3);
            }
        }
        if (role == Role.ASSASSIN) effect(p, MobEffects.MOVEMENT_SPEED, 100);
        if (role == Role.BERSERKER && p.getHealth() <= p.getMaxHealth() / 2) effect(p, MobEffects.DAMAGE_BOOST, 40);
        if (role == Role.PALADIN) {
            if (p.tickCount % 100 == 0) p.heal(1);
            if (p.tickCount % 40 == 0) {
                p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(4),
                                m -> m.getType().is(EntityTypeTags.UNDEAD))
                        .forEach(m -> m.hurt(p.damageSources().magic(), 2));
            }
        }
    }
}
