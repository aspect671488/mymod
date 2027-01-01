package ru.rnc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.*;

/** Длящиеся способности: мышь, пламя и тайные сферы дворфа. */
public final class Magic {
    private static final int BLUE = 0, RED = 1, PURPLE = 2, BAT = 3, FLAME = 4;
    private static final ResourceLocation BAT_SIZE = ResourceLocation.fromNamespaceAndPath("rnc", "bat_size");

    private static final class Spell {
        final ServerPlayer p; final int type; final ServerLevel level;
        Vec3 pos, dir; int age; Bat bat;
        Spell(ServerPlayer p, int type) {
            this.p = p; this.type = type; this.level = p.serverLevel();
            this.dir = p.getLookAngle(); this.pos = p.getEyePosition().add(dir.scale(2));
        }
    }

    private static final List<Spell> ACTIVE = new ArrayList<>();
    private static final Map<String, Long> READY = new HashMap<>();

    // ---------- запуск ----------

    public static void secret(ServerPlayer p, int type) {
        if (type == 3) { teleport(p); return; }
        if (RncMod.role(p) != Role.DWARF || type < BLUE || type > PURPLE || !p.isAlive() || p.isSpectator()) return;
        Spell blue = find(p, BLUE);
        if (type == BLUE) {
            if (blue != null) { end(blue); ACTIVE.remove(blue); return; }
            if (waiting(p, BLUE)) return;
            ACTIVE.add(new Spell(p, BLUE));
        } else if (type == RED) {
            if (waiting(p, RED)) return;
            cooldown(p, RED, 12);
            ACTIVE.add(new Spell(p, RED));
        } else {
            // нужны обе сферы: синяя (в руках или готовая) и готовая красная
            if (waiting(p, PURPLE) || waiting(p, RED) || (blue == null && waiting(p, BLUE))) return;
            if (blue != null) ACTIVE.remove(blue);
            cooldown(p, BLUE, 30);
            cooldown(p, RED, 30);
            cooldown(p, PURPLE, 60);
            ACTIVE.add(new Spell(p, PURPLE));
        }
        sound(p.serverLevel(), p.position(), type == PURPLE);
    }

    private static void teleport(ServerPlayer p) {
        if (RncMod.role(p) != Role.DWARF || !p.isAlive() || p.isSpectator() || waiting(p, 5)) return;
        HitResult hit = p.pick(32, 1f, false); // куда смотрим, до 32 блоков
        Vec3 to = hit.getLocation();
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
            to = Vec3.atBottomCenterOf(block.getBlockPos().relative(block.getDirection()));
        }
        ServerLevel level = p.serverLevel();
        Vec3 from = p.position();
        // randomTeleport сам ищет твёрдый пол и не даёт застрять в стене
        if (!p.randomTeleport(to.x, to.y, to.z, false)) {
            p.displayClientMessage(Component.literal("Туда не телепортироваться"), true);
            return;
        }
        cooldown(p, 5, 5);
        p.resetFallDistance();
        for (Vec3 at : List.of(from, p.position())) {
            level.sendParticles(ParticleTypes.PORTAL, at.x, at.y + 0.7, at.z, 60, 0.4, 0.7, 0.4, 0.5);
            level.playSound(null, BlockPos.containing(at), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, 1f);
        }
    }

    public static void flame(ServerPlayer p) {
        ACTIVE.add(new Spell(p, FLAME));
    }

    public static void bat(ServerPlayer p) {
        Spell s = new Spell(p, BAT);
        s.bat = EntityType.BAT.create(s.level);
        if (s.bat == null) return;
        s.bat.setNoAi(true);
        s.bat.setInvulnerable(true);
        s.bat.setSilent(true);
        s.bat.addTag("rnc_bat");
        s.bat.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
        ACTIVE.add(s);
        s.level.addFreshEntity(s.bat);
        AttributeInstance size = p.getAttribute(Attributes.SCALE);
        if (size != null && !size.hasModifier(BAT_SIZE)) {
            size.addTransientModifier(new AttributeModifier(BAT_SIZE, -0.7,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0, false, false));
        p.getAbilities().mayfly = true;
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
    }

    // ---------- каждый тик ----------

    public static void tick() {
        for (Iterator<Spell> it = ACTIVE.iterator(); it.hasNext(); ) {
            Spell s = it.next();
            s.age++;
            boolean gone = s.p.hasDisconnected() || !s.p.isAlive() || s.p.serverLevel() != s.level;
            if (gone || !step(s)) {
                end(s);
                it.remove();
            }
        }
    }

    private static boolean step(Spell s) {
        ServerPlayer p = s.p;
        switch (s.type) {
            case BLUE -> {
                s.pos = p.getEyePosition().add(p.getLookAngle().scale(5));
                dust(s.level, s.pos, 0.1f, 0.3f, 1f, 0.4, 25);
                for (Entity e : around(s, 8)) {
                    Vec3 pull = s.pos.subtract(e.position().add(0, e.getBbHeight() / 2, 0));
                    push(e, pull.scale(0.3));
                }
                return s.age < 200;
            }
            case RED -> {
                Vec3 next = s.pos.add(s.dir.scale(1.2));
                boolean hit = !s.level.getBlockState(BlockPos.containing(next)).getCollisionShape(s.level, BlockPos.containing(next)).isEmpty();
                if (!hit) s.pos = next;
                dust(s.level, s.pos, 1f, 0.05f, 0.05f, 0.3, 20);
                // врезалась в моба или игрока (самого дворфа не задевает)
                hit |= around(s, 0.8).stream().anyMatch(e -> e instanceof LivingEntity);
                if (hit || s.age >= 35) {
                    // сила 4 = как у динамита
                    s.level.explode(p, s.pos.x, s.pos.y, s.pos.z, 4f, Level.ExplosionInteraction.TNT);
                    return false;
                }
                return true;
            }
            case PURPLE -> {
                s.pos = s.pos.add(s.dir);
                dust(s.level, s.pos, 0.65f, 0.1f, 0.9f, 1.4, 120);
                BlockPos c = BlockPos.containing(s.pos);
                for (BlockPos b : BlockPos.betweenClosed(c.offset(-3, -3, -3), c.offset(3, 3, 3))) {
                    if (!b.closerToCenterThan(s.pos, 2.8)) continue;
                    BlockState state = s.level.getBlockState(b);
                    // бедрок и порталы не трогаем
                    if (!state.isAir() && state.getDestroySpeed(s.level, b) >= 0) {
                        s.level.setBlock(b, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
                for (Entity e : around(s, 3)) {
                    if (e instanceof LivingEntity) e.hurt(p.damageSources().magic(), 1000);
                }
                return s.age < 48;
            }
            case BAT -> {
                s.bat.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
                p.resetFallDistance();
                return s.age < 100;
            }
            default -> { // FLAME
                Vec3 look = p.getLookAngle();
                Vec3 mouth = p.getEyePosition().add(look.scale(0.8)).add(0, -0.25, 0);
                for (int i = 0; i < 25; i++) {
                    Vec3 d = look.add((s.level.random.nextDouble() - 0.5) * 0.5,
                            (s.level.random.nextDouble() - 0.5) * 0.5,
                            (s.level.random.nextDouble() - 0.5) * 0.5);
                    ParticleOptions kind = i % 5 == 0 ? ParticleTypes.SMOKE : ParticleTypes.FLAME;
                    // count = 0: частица летит в заданную сторону
                    s.level.sendParticles(kind, mouth.x, mouth.y, mouth.z, 0, d.x, d.y, d.z, 0.6);
                }
                if (s.age % 5 == 1) {
                    for (Entity e : s.level.getEntities(p, p.getBoundingBox().inflate(7))) {
                        Vec3 to = e.getBoundingBox().getCenter().subtract(p.getEyePosition());
                        if (e instanceof LivingEntity living && to.length() < 7
                                && to.normalize().dot(look) > 0.8 && p.hasLineOfSight(living)) {
                            living.igniteForSeconds(5);
                            living.hurt(p.damageSources().magic(), 3);
                        }
                    }
                    s.level.playSound(null, p.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1f, 0.7f);
                }
                return s.age < 25;
            }
        }
    }

    // ---------- окончание ----------

    private static void end(Spell s) {
        if (s.type == BLUE) cooldown(s.p, BLUE, 15);
        if (s.type == BAT) {
            s.bat.discard();
            AttributeInstance size = s.p.getAttribute(Attributes.SCALE);
            if (size != null) size.removeModifier(BAT_SIZE);
            s.p.removeEffect(MobEffects.INVISIBILITY);
            land(s.p);
            s.p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100));
        }
    }

    public static void land(ServerPlayer p) {
        if (p.isCreative() || p.isSpectator()) return;
        p.getAbilities().mayfly = false;
        p.getAbilities().flying = false;
        p.onUpdateAbilities();
    }

    public static void stop(ServerPlayer p) {
        ACTIVE.removeIf(s -> {
            if (!s.p.getUUID().equals(p.getUUID())) return false;
            end(s);
            return true;
        });
    }

    public static boolean isLostBat(Entity e) {
        return e.getTags().contains("rnc_bat") && ACTIVE.stream().noneMatch(s -> s.bat == e);
    }

    public static void forget() { ACTIVE.clear(); READY.clear(); }

    // ---------- мелочи ----------

    private static Spell find(ServerPlayer p, int type) {
        return ACTIVE.stream().filter(s -> s.type == type && s.p.getUUID().equals(p.getUUID())).findFirst().orElse(null);
    }

    private static boolean waiting(ServerPlayer p, int type) {
        long left = READY.getOrDefault(p.getUUID() + ":" + type, 0L) - p.server.getTickCount();
        if (left <= 0) return false;
        p.displayClientMessage(Component.literal("Перезарядка: " + (left / 20 + 1) + " с"), true);
        return true;
    }

    private static void cooldown(ServerPlayer p, int type, int seconds) {
        READY.put(p.getUUID() + ":" + type, p.server.getTickCount() + seconds * 20L);
    }

    private static List<Entity> around(Spell s, double r) {
        return s.level.getEntities(s.p, new AABB(s.pos, s.pos).inflate(r),
                e -> !e.isSpectator() && !e.getTags().contains("rnc_bat"));
    }

    private static void push(Entity e, Vec3 velocity) {
        e.setDeltaMovement(velocity);
        e.hurtMarked = true;
        e.resetFallDistance();
    }

    private static void dust(ServerLevel level, Vec3 at, float r, float g, float b, double spread, int count) {
        level.sendParticles(new DustParticleOptions(new Vector3f(r, g, b), 2f),
                at.x, at.y, at.z, count, spread, spread, spread, 0);
    }

    private static void sound(ServerLevel level, Vec3 at, boolean big) {
        level.playSound(null, BlockPos.containing(at),
                big ? SoundEvents.WARDEN_SONIC_BOOM : SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.5f, 1f);
    }
}
