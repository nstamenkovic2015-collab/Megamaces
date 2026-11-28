package com.megamaces;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;

/**
 * Mega Maces:
 *   Titan Mace      - stronger than a mace, quake smashes, right-click Sky Leap
 *   Detonator Mace  - explosive hits, chain-reaction smashes, right-click Orbital Strike
 *   TNT Mace        - every full hit throws 10 lit TNT outward in a circle
 */
public class MegaMaces implements ModInitializer {

    public static final String MOD_ID = "megamaces";

    @Override
    public void onInitialize() {
        ModItems.initialize();
        Fx.init();
        AttackEntityCallback.EVENT.register(MaceEffects::onAttack);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(MaceEffects::allowDamage);
    }
}
