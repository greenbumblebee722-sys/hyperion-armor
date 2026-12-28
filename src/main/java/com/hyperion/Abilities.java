package com.hyperion;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Abilities {
    private static final Identifier HEALTH = Identifier.fromNamespaceAndPath("hyperion", "health");
    private static final Map<UUID, State> STATES = new HashMap<>();

    private static final class State {
        boolean jumpHeld, airborne, jumped;
        long jumpReady, beamReady;
    }

    private static State state(ServerPlayer p) {
        return STATES.computeIfAbsent(p.getUUID(), k -> new State());
    }

    private static long now(ServerPlayer p) {
        return p.level().getServer().getTickCount();
    }

    public static void tick(ServerPlayer p) {
        effect(p, Armor.HELMET.worn(p), MobEffects.STRENGTH, 1);
        effect(p, Armor.CHESTPLATE.worn(p), MobEffects.RESISTANCE, 0);
        effect(p, Armor.LEGGINGS.worn(p), MobEffects.FIRE_RESISTANCE, 0);
        effect(p, Armor.BOOTS.worn(p), MobEffects.SPEED, 1);
        health(p);
        doubleJump(p);
    }

    private static void effect(ServerPlayer p, boolean worn, Holder<MobEffect> type, int amp) {
        MobEffectInstance cur = p.getEffect(type);
        if (worn) {
            if (cur == null || !cur.isInfiniteDuration()) {
                p.addEffect(new MobEffectInstance(type, MobEffectInstance.INFINITE_DURATION, amp, true, false, true));
            }
        } else if (cur != null && cur.isInfiniteDuration() && cur.isAmbient() && cur.getAmplifier() == amp) {
            p.removeEffect(type);
        }
    }

    private static void health(ServerPlayer p) {
        AttributeInstance max = p.getAttribute(Attributes.MAX_HEALTH);
        if (max == null) return;
        if (Armor.CHESTPLATE.worn(p)) {
            if (!max.hasModifier(HEALTH)) {
                max.addOrReplacePermanentModifier(new AttributeModifier(HEALTH, 20.0, AttributeModifier.Operation.ADD_VALUE));
            }
        } else if (max.hasModifier(HEALTH)) {
            max.removeModifier(HEALTH);
            if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
        }
    }

    private static void doubleJump(ServerPlayer p) {
        State s = state(p);
        boolean held = p.getLastClientInput().jump();
        boolean air = !p.onGround() && !p.isInWater() && !p.onClimbable() && !p.isPassenger()
            && !p.getAbilities().flying;
        if (!air) s.jumped = false;
        // needs a fresh press while already airborne, so the first jump doesn't count
        if (air && s.airborne && held && !s.jumpHeld && !s.jumped && now(p) >= s.jumpReady && Armor.BOOTS.worn(p)) {
            Vec3 move = p.getKnownMovement();
            p.setDeltaMovement(move.x, 0.62, move.z);
            p.connection.send(new ClientboundSetEntityMotionPacket(p));
            p.resetFallDistance();
            s.jumped = true;
            s.jumpReady = now(p) + 20;
            p.level().sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY(), p.getZ(), 12, 0.3, 0.05, 0.3, 0.02);
        }
        s.jumpHeld = held;
        s.airborne = air;
    }

    public static void solarFlare(ServerPlayer p) {
        State s = state(p);
        long left = s.beamReady - now(p);
        if (left > 0) {
            p.displayClientMessage(Component.literal("Solar Flare: " + (left + 19) / 20 + "s"), true);
            return;
        }
        s.beamReady = now(p) + 200;

        ServerLevel level = p.level();
        Vec3 start = p.getEyePosition();
        Vec3 end = level.clip(new ClipContext(start, start.add(p.getLookAngle().scale(30)),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();

        int steps = (int) (start.distanceTo(end) * 3);
        for (int i = 3; i <= steps; i++) {
            Vec3 at = start.lerp(end, i / (double) steps);
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y - 0.2, at.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y - 0.2, at.z, 2, 0.08, 0.08, 0.08, 0);
        }
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(1),
                e -> e != p && e.isAlive())) {
            if (target.getBoundingBox().inflate(0.3).clip(start, end).isPresent()) {
                target.hurtServer(level, level.damageSources().indirectMagic(p, p), 8.0f);
            }
        }
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0f, 1.6f);
    }
}
