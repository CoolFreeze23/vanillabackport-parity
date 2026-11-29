package com.coolfreeze23.vbparity.systems.component;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.systems.component.type.BlocksAttacks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Native 26.2 {@code blocks_attacks} for items that carry it (the 1.21.1 shield keeps its own code): blocking starts after
 * {@code block_delay_seconds}, the blocked amount comes from {@code damage_reductions} (angle and type), the item takes
 * {@code item_damage}, {@code bypassed_by} gets through, and {@code block_sound} plays.
 */
@EventBusSubscriber(modid = VBParity.MOD_ID)
public final class NativeBlocking {
    private NativeBlocking() {
    }

    @Nullable
    public static BlocksAttacks of(ItemStack stack) {
        return NativeUse.blocksAttacks(stack);
    }

    /** Native {@code getItemBlockingWith} for a native blocking item, or null. */
    @Nullable
    public static ItemStack blockingWith(LivingEntity entity) {
        if (!entity.isUsingItem()) {
            return null;
        }
        ItemStack use = entity.getUseItem();
        BlocksAttacks blocks = of(use);
        if (blocks == null) {
            return null;
        }
        int elapsed = use.getUseDuration(entity) - entity.getUseItemRemainingTicks();
        return elapsed >= blocks.blockDelayTicks() ? use : null;
    }

    /** Native {@code applyItemBlocking}'s blocked amount, without side effects. */
    public static float blockedAmount(LivingEntity entity, BlocksAttacks blocks, DamageSource source, float damage) {
        if (damage <= 0.0F || blocks.bypassedBy().map(t -> t.contains(source.typeHolder())).orElse(false)) {
            return 0.0F;
        }
        if (source.getDirectEntity() instanceof AbstractArrow arrow && arrow.getPierceLevel() > 0) {
            return 0.0F;
        }
        Vec3 sourcePos = source.getSourcePosition();
        double angle;
        if (sourcePos != null) {
            Vec3 view = entity.calculateViewVector(0.0F, entity.getYHeadRot());
            Vec3 to = sourcePos.subtract(entity.position());
            to = new Vec3(to.x, 0.0, to.z).normalize();
            angle = Math.acos(to.dot(view));
        } else {
            angle = (float) Math.PI;
        }
        return blocks.resolveBlockedDamage(source, damage, angle);
    }

    @SubscribeEvent
    static void onShieldBlock(LivingShieldBlockEvent event) {
        LivingEntity entity = event.getEntity();
        ItemStack with = blockingWith(entity);
        BlocksAttacks blocks = with != null ? of(with) : null;
        if (blocks == null) {
            return;
        }
        float damage = event.getOriginalBlockedDamage();
        float blocked = blockedAmount(entity, blocks, event.getDamageSource(), damage);
        event.setBlockedDamage(blocked);
        event.setShieldDamage(0.0F);
        if (blocked <= 0.0F) {
            event.setBlocked(false);
            return;
        }
        blocks.hurtBlockingItem(entity.level(), with, entity, entity.getUsedItemHand(), blocked);
        if (entity.level() instanceof ServerLevel level) {
            blocks.onBlocked(level, entity);
        }
    }
}
