package com.megamaces;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Huge TNT maces (1,000 / 10,000 / 100,000 TNT).
 * The TNT arrives in waves (40 per tick, short fuses) spiralling out from the target,
 * so only ~1,500 are alive at once and the game doesn't freeze.
 * Right-click with the mace to stop your barrage.
 */
public class BarrageMaceItem extends MegaMaceItem {

    private static final int PER_TICK = 40;
    private static final Map<UUID, List<boolean[]>> ACTIVE = new HashMap<>();

    private final int total;
    private final double maxRadius;
    private final int hitCooldown;

    public BarrageMaceItem(Properties s, int total, double maxRadius, int hitCooldown, String name) {
        super(s, 0,
                "§a☢ " + name + " §7- a full hit unleashes " + String.format("%,d", total) + " TNT",
                "§7  raining down in a spiral (" + (hitCooldown / 20) + "s cooldown)",
                "§e  Right-click to STOP the barrage",
                "§8  Warning: destroys a huge area!");
        this.total = total;
        this.maxRadius = maxRadius;
        this.hitCooldown = hitCooldown;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        List<boolean[]> list = ACTIVE.remove(player.getUUID());
        if (list != null && !list.isEmpty()) {
            for (boolean[] stop : list) stop[0] = true;
            tell(player, ("§aTNT barrage stopped."));
        }
        return InteractionResult.SUCCESS;
    }

    public static InteractionResult onAttack(Player player, Level world, InteractionHand hand, Entity entity, EntityHitResult hit) {
        if (world.isClientSide() || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(entity instanceof LivingEntity target) || !(world instanceof ServerLevel level)) return InteractionResult.PASS;
        if (player.getAttackStrengthScale(0.5f) < 0.9f) return InteractionResult.PASS;
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof BarrageMaceItem mace) || player.getCooldowns().isOnCooldown(stack)) return InteractionResult.PASS;
        player.getCooldowns().addCooldown(stack, mace.hitCooldown);
        mace.start(level, player, target.position());
        return InteractionResult.PASS;
    }

    private static void tell(Player player, String msg) {
        if (player instanceof ServerPlayer sp) sp.sendSystemMessage(Component.literal(msg));
    }

    private void start(ServerLevel level, Player player, Vec3 c) {
        Fx.sound(level, c, SoundEvents.TNT_PRIMED, 2.0f, 0.4f);
        Fx.sound(level, c, SoundEvents.WARDEN_SONIC_BOOM, 1.5f, 0.4f);
        Fx.sound(level, c, SoundEvents.BEACON_ACTIVATE, 2.0f, 0.5f);
        Fx.burst(level, ParticleTypes.LARGE_SMOKE, c.add(0, 1, 0), 80, 2.0, 0.08);
        for (int r = 1; r <= 8; r++) Fx.ring(level, ParticleTypes.FLAME, c.add(0, 0.2, 0), r, 12 * r);
        tell(player, ("§c☢ " + String.format("%,d", total)
                + " TNT incoming! §7Right-click the mace to stop."));

        boolean[] stop = {false};
        ACTIVE.computeIfAbsent(player.getUUID(), k -> new ArrayList<>()).add(stop);
        double golden = Math.PI * (3 - Math.sqrt(5));            // golden-angle spiral
        double scale = maxRadius / Math.sqrt(total);
        int[] spawned = {0};
        Fx.schedule(() -> {
            if (stop[0]) return false;
            for (int k = 0; k < PER_TICK && spawned[0] < total; k++) {
                int n = spawned[0]++;
                double a = n * golden;
                double r = 1.5 + Math.sqrt(n) * scale;
                double x = c.x + Math.cos(a) * r, z = c.z + Math.sin(a) * r;
                PrimedTnt tnt = new PrimedTnt(level, x, c.y + 6 + level.random.nextInt(6), z, player);
                tnt.setDeltaMovement((level.random.nextDouble() - 0.5) * 0.2, -0.2, (level.random.nextDouble() - 0.5) * 0.2);
                tnt.setFuse(28 + level.random.nextInt(12));
                level.addFreshEntity(tnt);
            }
            if (spawned[0] % 400 == 0) Fx.sound(level, c, SoundEvents.TNT_PRIMED, 1.5f, 0.6f);
            boolean more = spawned[0] < total;
            if (!more) {
                List<boolean[]> list = ACTIVE.get(player.getUUID());
                if (list != null) list.remove(stop);
            }
            return more;
        });
    }
}
