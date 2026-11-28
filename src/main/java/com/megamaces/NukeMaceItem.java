package com.megamaces;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Nuke Mace: every full hit throws 100 lit TNT out in a giant circle. */
public class NukeMaceItem extends MegaMaceItem {

    public NukeMaceItem(Properties s) {
        super(s, 0,
                "§a☢ NUKE §7- every full hit throws 100 lit TNT",
                "§7  in a giant circle (10s cooldown)",
                "§8  Warning: massive destruction and lag!");
    }

    public static InteractionResult onAttack(Player player, Level world, InteractionHand hand, Entity entity, EntityHitResult hit) {
        if (world.isClientSide() || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(entity instanceof LivingEntity target) || !(world instanceof ServerLevel level)) return InteractionResult.PASS;
        if (player.getAttackStrengthScale(0.5f) < 0.9f) return InteractionResult.PASS;
        ItemStack stack = player.getMainHandItem();
        if (!stack.is(ModItems.NUKE_MACE) || player.getCooldowns().isOnCooldown(stack)) return InteractionResult.PASS;
        player.getCooldowns().addCooldown(stack, 200);

        Vec3 c = target.position();
        Fx.sound(level, c, SoundEvents.TNT_PRIMED, 2.0f, 0.5f);
        Fx.sound(level, c, SoundEvents.WARDEN_SONIC_BOOM, 1.0f, 0.5f);
        Fx.burst(level, ParticleTypes.LARGE_SMOKE, c.add(0, 1, 0), 60, 1.5, 0.08);
        Fx.burst(level, ParticleTypes.FLAME, c.add(0, 1, 0), 60, 1.5, 0.15);
        for (int r = 1; r <= 6; r++) Fx.ring(level, ParticleTypes.FLAME, c.add(0, 0.2, 0), r, 12 * r);

        // 100 TNT: an inner ring of 50 and a faster outer ring of 50
        for (int i = 0; i < 100; i++) {
            int ring = i % 2;
            double a = Math.PI * 2 * (i / 2) / 50.0 + ring * (Math.PI / 50.0);
            double dx = Math.cos(a), dz = Math.sin(a);
            double speed = ring == 0 ? 0.45 : 0.9;
            PrimedTnt tnt = new PrimedTnt(level, c.x + dx * 1.5, c.y + 1.0, c.z + dz * 1.5, player);
            tnt.setDeltaMovement(dx * speed, 0.55 + ring * 0.15, dz * speed);
            tnt.setFuse(50 + level.random.nextInt(40));
            level.addFreshEntity(tnt);
        }
        return InteractionResult.PASS;
    }
}
