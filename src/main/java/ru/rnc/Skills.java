package ru.rnc;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class Skills {
    private static final Map<UUID, Long> READY = new HashMap<>();

    public static void use(ServerPlayer p) {
        Role role = RncMod.role(p);
        int mask = RncMod.skills(p);
        if (role == null || !p.isAlive() || p.isSpectator()) return;
        if (!Node.ABILITY.in(mask)) { say(p, "Сначала изучи способность (клавиша K)"); return; }

        long now = p.server.getTickCount();
        long ready = READY.getOrDefault(p.getUUID(), 0L);
        // второе условие нужно после перезахода в мир, когда счётчик тиков начинается заново
        if (now < ready && ready - now <= role.cooldown * 20L) {
            say(p, "Перезарядка: " + ((ready - now) / 20 + 1) + " с");
            return;
        }
        READY.put(p.getUUID(), now + role.cooldown * (Node.MASTERY.in(mask) ? 10L : 20L));

        switch (role) {
            case HUMAN -> p.heal(8);
            case ELF -> { buff(p, MobEffects.MOVEMENT_SPEED, 10, 1); buff(p, MobEffects.JUMP, 10, 1); }
            case DWARF -> buff(p, MobEffects.DAMAGE_RESISTANCE, 10, 1);
            case ORC -> buff(p, MobEffects.DAMAGE_BOOST, 12, 1);
            case UNDEAD -> buff(p, MobEffects.INVISIBILITY, 12, 0);
            case VAMPIRE, ASSASSIN -> {
                p.setDeltaMovement(p.getLookAngle().scale(1.6).add(0, 0.2, 0));
                p.hurtMarked = true;
            }
            case DRAGONBORN -> near(p, 5).stream()
                    .filter(m -> m.position().subtract(p.position()).normalize().dot(p.getLookAngle()) > 0.5)
                    .forEach(m -> { m.igniteForSeconds(5); m.hurt(p.damageSources().magic(), 6); });
            case WARRIOR -> { buff(p, MobEffects.DAMAGE_RESISTANCE, 8, 0); buff(p, MobEffects.ABSORPTION, 20, 1); }
            case BERSERKER -> { buff(p, MobEffects.DAMAGE_BOOST, 10, 1); buff(p, MobEffects.MOVEMENT_SPEED, 10, 0); }
            case ARCHER -> near(p, 24).forEach(m -> m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200)));
            case PALADIN -> { p.heal(6); near(p, 6).forEach(m -> m.hurt(p.damageSources().magic(), 6)); }
            case MAGE -> {
                Vec3 look = p.getLookAngle();
                SmallFireball ball = new SmallFireball(p.level(), p, look);
                ball.setPos(p.getX() + look.x, p.getEyeY() - 0.1 + look.y, p.getZ() + look.z);
                p.level().addFreshEntity(ball);
            }
            case NECROMANCER -> near(p, 6).forEach(m -> {
                if (m.hurt(p.damageSources().magic(), 5)) p.heal(2);
            });
        }
    }

    private static List<Mob> near(ServerPlayer p, double radius) {
        return p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(radius));
    }

    private static void buff(ServerPlayer p, Holder<MobEffect> e, int seconds, int level) {
        p.addEffect(new MobEffectInstance(e, seconds * 20, level));
    }

    private static void say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }
}
