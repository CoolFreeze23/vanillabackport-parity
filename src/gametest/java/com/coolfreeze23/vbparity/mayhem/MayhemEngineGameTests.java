package com.coolfreeze23.vbparity.mayhem;

import com.blackgear.vanillabackport.common.level.items.enchantment.effects.ApplyEntityImpulse;
import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Engine round: TPHYS-CE02 the lunge's post-impulse grace time on every living entity. */
@GameTestHolder(VBParity.MOD_ID)
@PrefixGameTestTemplate(false)
public class MayhemEngineGameTests {
    private static final String T = "mayhem_small";
    private static final String GRACE = "current_impulse_context_reset_grace_time";

    private static void lunge(GameTestHelper helper, Zombie zombie) {
        ApplyEntityImpulse effect = new ApplyEntityImpulse(new Vec3(0.0, 0.0, 1.0), new Vec3(1.0, 0.0, 1.0), LevelBasedValue.constant(0.458F));
        ItemStack spear = new ItemStack(Items.IRON_SWORD);
        effect.apply(helper.getLevel(), 1, new EnchantedItemInUse(spear, EquipmentSlot.MAINHAND, zombie), zombie, zombie.position());
    }

    private static CompoundTag save(Zombie zombie) {
        return zombie.saveWithoutId(new CompoundTag());
    }

    @GameTest(template = T, timeoutTicks = 40)
    public static void mayhem_e_lunge_grace_every_mob(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(3.5, 2.0, 3.5));
        lunge(helper, zombie);
        CompoundTag tag = save(zombie);
        helper.assertTrue(tag.contains(GRACE) && tag.getInt(GRACE) == 10, "zombie grace after a lunge: " + tag.get(GRACE));

        Zombie legacy = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(1.5, 2.0, 1.5));
        ParityConfig.NATIVE_LUNGE_GRACE.set(false);
        try {
            lunge(helper, legacy);
            helper.assertTrue(!save(legacy).contains(GRACE), "switch off: no impulse context on mobs (1.21.1)");
        } finally {
            ParityConfig.NATIVE_LUNGE_GRACE.set(true);
        }
        long start = helper.getTick();
        helper.runAfterDelay(3, () -> {
            int elapsed = (int) (helper.getTick() - start);
            int grace = save(zombie).getInt(GRACE);
            helper.assertTrue(grace < 10 && Math.abs(grace - (10 - elapsed)) <= 1, "grace counts down per tick: " + grace + " after " + elapsed + " ticks");
            zombie.discard();
            legacy.discard();
            helper.succeed();
        });
    }

    /** With an impulse impact position 1 block up, a 10-block fall counts as 1 block (native LivingEntity#causeFallDamage). */
    @GameTest(template = T)
    public static void mayhem_e_impulse_fall_for_mobs(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(3.5, 2.0, 3.5));
        CompoundTag tag = save(zombie);
        tag.putInt(GRACE, 0);
        tag.put("current_explosion_impact_pos", Vec3.CODEC.encodeStart(NbtOps.INSTANCE, zombie.position().add(0.0, 1.0, 0.0)).getOrThrow());
        zombie.load(tag);
        float health = zombie.getHealth();
        zombie.causeFallDamage(10.0F, 1.0F, helper.getLevel().damageSources().fall());
        helper.assertTrue(zombie.getHealth() == health, "zombie took fall damage below its impulse impact position: " + (health - zombie.getHealth()));
        helper.assertTrue(!save(zombie).contains("current_explosion_impact_pos"), "impulse context not reset after the fall");
        zombie.discard();
        helper.succeed();
    }
}
