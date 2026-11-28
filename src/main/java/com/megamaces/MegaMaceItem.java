package com.megamaces;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** A mace (keeps the vanilla smash attack) with an optional right-click ability and fancy tooltip. */
public abstract class MegaMaceItem extends MaceItem {

    private final int abilityCooldown;
    private final String[] lore;

    protected MegaMaceItem(Properties settings, int abilityCooldown, String... lore) {
        super(settings);
        this.abilityCooldown = abilityCooldown;
        this.lore = lore;
    }

    /** Attack damage / speed like vanilla weapons (damage is added to the base 1). */
    public static ItemAttributeModifiers attrs(double damage, double speed) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(BASE_ATTACK_DAMAGE_ID, damage, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(BASE_ATTACK_SPEED_ID, speed, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    /** Right-click ability. Return false if this mace has none. */
    protected boolean ability(ServerLevel level, Player player) {
        return false;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (abilityCooldown <= 0) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (ability((ServerLevel) level, player)) player.getCooldowns().addCooldown(stack, abilityCooldown);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay displayComponent,
                                Consumer<Component> textConsumer, TooltipFlag type) {
        for (String line : lore) textConsumer.accept(Component.literal(line));
        if (abilityCooldown > 0)
            textConsumer.accept(Component.literal("Ability cooldown: " + (abilityCooldown / 20) + "s").withStyle(ChatFormatting.DARK_GRAY));
    }

    // ------------------------------------------------------------------ the three maces

    public static class Titan extends MegaMaceItem {
        public Titan(Properties s) {
            super(s, 100,
                    "§e✦ Titan Strike §7- full hits send a shockwave,",
                    "§7  launch the target and splash nearby foes",
                    "§e✦ Earthquake §7- smash attacks shatter the ground",
                    "§e✦ Sky Leap §7(right-click) - launch into the sky,",
                    "§7  no fall damage for 8 seconds");
        }

        @Override
        protected boolean ability(ServerLevel level, Player player) {
            MaceEffects.skyLeap(level, player);
            return true;
        }
    }

    public static class Detonator extends MegaMaceItem {
        public Detonator(Properties s) {
            super(s, 300,
                    "§c✹ Detonate §7- every full hit explodes",
                    "§c✹ Chain Reaction §7- smash attacks set off",
                    "§7  a ring of explosions",
                    "§c✹ Orbital Strike §7(right-click) - mark a spot,",
                    "§7  then the sky falls on it");
        }

        @Override
        protected boolean ability(ServerLevel level, Player player) {
            MaceEffects.orbitalStrike(level, player);
            return true;
        }
    }

    public static class Tnt extends MegaMaceItem {
        public Tnt(Properties s) {
            super(s, 0,
                    "§4☢ Ka-BOOM §7- every full hit throws 10 lit TNT",
                    "§7  in a circle around the target (3s cooldown)",
                    "§8  Warning: breaks blocks and can hurt you too!");
        }
    }
}
