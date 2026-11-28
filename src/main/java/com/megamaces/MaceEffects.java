package com.megamaces;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Everything the maces do. Runs on the server. */
public final class MaceEffects {

    private MaceEffects() {}

    /** Players protected from fall damage until this game time (after Sky Leap). */
    private static final Map<UUID, Long> NO_FALL_UNTIL = new HashMap<>();

    // =================================================================== hooks

    public static InteractionResult onAttack(Player player, Level world, InteractionHand hand, Entity entity, EntityHitResult hit) {
        if (world.isClientSide() || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(entity instanceof LivingEntity target) || !(world instanceof ServerLevel level)) return InteractionResult.PASS;
        if (player.getAttackStrengthScale(0.5f) < 0.9f) return InteractionResult.PASS;
        ItemStack stack = player.getMainHandItem();
        boolean smash = MaceItem.canSmashAttack(player);
        if (stack.is(ModItems.TITAN_MACE)) titanHit(level, player, target, smash);
        else if (stack.is(ModItems.DETONATOR_MACE)) detonatorHit(level, player, target, smash);
        else if (stack.is(ModItems.TNT_MACE)) tntHit(level, player, target, stack);
        return InteractionResult.PASS;
    }

    public static boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
        if (entity instanceof Player p && source.is(DamageTypes.FALL)) {
            Long until = NO_FALL_UNTIL.get(p.getUUID());
            if (until != null && p.level().getGameTime() <= until) {
                NO_FALL_UNTIL.remove(p.getUUID());
                return false;
            }
        }
        return true;
    }

    // =================================================================== helpers

    private static Vec3 mid(Entity e) {
        return e.position().add(0, e.getBbHeight() * 0.55, 0);
    }

    private static List<LivingEntity> enemiesNear(ServerLevel level, Vec3 c, double r, Player owner) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(c.x - r, c.y - r, c.z - r, c.x + r, c.y + r, c.z + r),
                e -> e != owner && e.isAlive() && e.position().distanceTo(c) <= r);
    }

    private static void launch(Entity e, Vec3 from, double strength, double up) {
        Vec3 d = e.position().subtract(from);
        Vec3 flat = new Vec3(d.x, 0, d.z);
        if (flat.lengthSqr() < 1.0E-4) flat = new Vec3(0.01, 0, 0);
        flat = flat.normalize().scale(strength);
        e.setDeltaMovement(e.getDeltaMovement().add(flat.x, up, flat.z));
        e.hurtMarked = true;
    }

    private static void boom(ServerLevel level, Vec3 at, boolean big) {
        Fx.burst(level, big ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION, at, big ? 1 : 3, 0.4, 0);
        Fx.burst(level, ParticleTypes.FLAME, at, big ? 60 : 25, big ? 1.2 : 0.6, 0.15);
        Fx.burst(level, ParticleTypes.LARGE_SMOKE, at, big ? 40 : 15, big ? 1.0 : 0.5, 0.05);
        Fx.burst(level, ParticleTypes.LAVA, at, big ? 15 : 5, 0.5, 0.2);
        Fx.sound(level, at, SoundEvents.GENERIC_EXPLODE, big ? 1.6f : 1.0f, 0.8f + level.random.nextFloat() * 0.3f);
    }

    // =================================================================== Titan Mace

    private static void titanHit(ServerLevel level, Player player, LivingEntity target, boolean smash) {
        Vec3 c = target.position();
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
        launch(target, player.position(), 0.6, 0.65);
        Fx.burst(level, ParticleTypes.ENCHANTED_HIT, mid(target), 30, 0.4, 0.4);
        Fx.burst(level, ParticleTypes.GUST, mid(target), 2, 0.2, 0);
        Fx.ring(level, ParticleTypes.CLOUD, c.add(0, 0.1, 0), 1.6, 24);
        Fx.sound(level, c, SoundEvents.ANVIL_LAND, 0.7f, 0.6f);
        for (LivingEntity e : enemiesNear(level, c, 3.0, player)) {
            if (e == target) continue;
            e.hurtServer(level, level.damageSources().playerAttack(player), 4.0f);
            launch(e, c, 0.6, 0.4);
        }
        if (smash) earthquake(level, player, c);
    }

    private static void earthquake(ServerLevel level, Player player, Vec3 c) {
        Fx.sound(level, c, SoundEvents.WARDEN_SONIC_BOOM, 1.0f, 0.7f);
        Fx.sound(level, c, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.7f, 0.6f);
        Fx.burst(level, ParticleTypes.EXPLOSION, c.add(0, 0.3, 0), 4, 0.8, 0);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
        int[] t = {0};
        java.util.Set<Integer> hitOnce = new java.util.HashSet<>();
        Fx.schedule(() -> {
            t[0]++;
            double r = t[0] * 1.0;
            Fx.ring(level, ParticleTypes.CLOUD, c.add(0, 0.15, 0), r, (int) (r * 16));
            Fx.ring(level, ParticleTypes.CRIT, c.add(0, 0.4, 0), r, (int) (r * 10));
            Fx.ring(level, ParticleTypes.GUST, c.add(0, 0.3, 0), r, Math.max(3, (int) r * 2));
            for (LivingEntity e : enemiesNear(level, c, r + 0.6, player)) {
                if (hitOnce.add(e.getId())) {
                    e.hurtServer(level, level.damageSources().playerAttack(player), 7.0f);
                    launch(e, c, 0.8, 1.1);
                    Fx.burst(level, ParticleTypes.ENCHANTED_HIT, mid(e), 15, 0.3, 0.3);
                }
            }
            return t[0] < 7;
        });
    }

    public static void skyLeap(ServerLevel level, Player player) {
        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(look.x * 0.6, 1.75, look.z * 0.6);
        player.hurtMarked = true;
        player.resetFallDistance();
        NO_FALL_UNTIL.put(player.getUUID(), level.getGameTime() + 160);
        Vec3 c = player.position();
        Fx.burst(level, ParticleTypes.GUST_EMITTER_SMALL, c, 1, 0, 0);
        Fx.ring(level, ParticleTypes.CLOUD, c.add(0, 0.1, 0), 1.2, 20);
        Fx.sound(level, c, SoundEvents.PHANTOM_FLAP, 1.0f, 0.6f);
        int[] t = {0};
        Fx.schedule(() -> {                         // wind trail while rising
            t[0]++;
            Vec3 p = player.position();
            level.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 3, 0.2, 0.1, 0.2, 0.01);
            level.sendParticles(ParticleTypes.END_ROD, p.x, p.y + 0.2, p.z, 1, 0.2, 0.1, 0.2, 0.0);
            return t[0] < 16;
        });
    }

    // =================================================================== Detonator Mace

    private static void detonatorHit(ServerLevel level, Player player, LivingEntity target, boolean smash) {
        Vec3 c = mid(target);
        boom(level, c, smash);
        target.igniteForSeconds(4.0f);
        for (LivingEntity e : enemiesNear(level, c, smash ? 5.0 : 3.5, player)) {
            if (e != target) e.hurtServer(level, level.damageSources().playerAttack(player), smash ? 8.0f : 5.0f);
            e.igniteForSeconds(3.0f);
            launch(e, c, smash ? 1.1 : 0.7, smash ? 0.8 : 0.5);
        }
        if (!smash) return;

        // CHAIN REACTION: 8 explosions racing around the target
        Vec3 ground = target.position();
        int[] t = {0};
        Fx.schedule(() -> {
            t[0]++;
            if (t[0] % 2 == 0) {
                int k = t[0] / 2 - 1;
                double a = Math.PI * 2 * k / 8;
                Vec3 at = ground.add(Math.cos(a) * 4.0, 0.6, Math.sin(a) * 4.0);
                boom(level, at, false);
                for (LivingEntity e : enemiesNear(level, at, 2.5, player)) {
                    e.hurtServer(level, level.damageSources().playerAttack(player), 5.0f);
                    launch(e, at, 0.8, 0.6);
                }
            }
            return t[0] < 16;
        });
    }

    public static void orbitalStrike(ServerLevel level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 hit = player.pick(40.0, 0f, false).getLocation();
        if (hit.distanceTo(eye) > 40) hit = eye.add(player.getLookAngle().scale(40));
        Vec3 c = hit;
        Fx.sound(level, c, SoundEvents.BEACON_ACTIVATE, 1.5f, 1.4f);
        Fx.sound(level, player.position(), SoundEvents.BEACON_ACTIVATE, 0.6f, 1.4f);

        int charge = 40;
        int[] t = {0};
        Fx.schedule(() -> {
            t[0]++;
            if (t[0] < charge) {
                // targeting rings shrink while a beam builds from the sky
                double r = 5.0 * (1.0 - t[0] / (double) charge) + 0.4;
                Fx.ring(level, ParticleTypes.FLAME, c.add(0, 0.15, 0), r, 28);
                Fx.ring(level, ParticleTypes.SMALL_FLAME, c.add(0, 0.15, 0), 5.2, 36);
                double top = 25 - t[0] * 0.5;
                Fx.line(level, ParticleTypes.END_ROD, c.add(0, top, 0), c.add(0, Math.max(0.5, top - 6), 0), 0.6);
                if (t[0] % 8 == 0) Fx.sound(level, c, SoundEvents.NOTE_BLOCK_BIT, 1.2f, 0.6f + t[0] / 40f);
                return true;
            }
            // IMPACT
            boom(level, c.add(0, 0.5, 0), true);
            boom(level, c.add(2, 0.5, 1), true);
            boom(level, c.add(-2, 0.5, -1), true);
            Fx.line(level, ParticleTypes.END_ROD, c.add(0, 30, 0), c, 0.4);
            for (int r = 1; r <= 7; r++) Fx.ring(level, ParticleTypes.FLAME, c.add(0, 0.2, 0), r, 12 * r);
            Fx.sound(level, c, SoundEvents.LIGHTNING_BOLT_THUNDER, 2.0f, 0.5f);
            Fx.sound(level, c, SoundEvents.WARDEN_SONIC_BOOM, 1.5f, 0.6f);
            for (LivingEntity e : enemiesNear(level, c, 7.0, player)) {
                e.hurtServer(level, level.damageSources().playerAttack(player), 16.0f);
                e.igniteForSeconds(6.0f);
                launch(e, c, 1.5, 1.2);
            }
            return false;
        });
    }

    // =================================================================== TNT Mace

    private static void tntHit(ServerLevel level, Player player, LivingEntity target, ItemStack stack) {
        if (player.getCooldowns().isOnCooldown(stack)) return;
        player.getCooldowns().addCooldown(stack, 60);
        Vec3 c = target.position();
        Fx.sound(level, c, SoundEvents.TNT_PRIMED, 1.5f, 0.8f);
        Fx.burst(level, ParticleTypes.LARGE_SMOKE, c.add(0, 1, 0), 20, 0.6, 0.05);
        Fx.burst(level, ParticleTypes.FLAME, c.add(0, 1, 0), 20, 0.6, 0.1);
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * 2 * i / 10;
            double dx = Math.cos(a), dz = Math.sin(a);
            PrimedTnt tnt = new PrimedTnt(level, c.x + dx * 1.2, c.y + 1.0, c.z + dz * 1.2, player);
            tnt.setDeltaMovement(dx * 0.55, 0.5, dz * 0.55);
            tnt.setFuse(40 + level.random.nextInt(20));
            level.addFreshEntity(tnt);
        }
    }
}
