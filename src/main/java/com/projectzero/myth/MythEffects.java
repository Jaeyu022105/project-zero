package com.projectzero.myth;

import com.projectzero.ProjectZero;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Custom mob effects for §33e mythic encounters:
 * <ul>
 *     <li>{@code projectzero:lumen_blessing} — Luck I + slow regeneration (1 in-game day).</li>
 *     <li>{@code projectzero:lumen_curse} — Unluck + no natural regeneration (3 in-game days).</li>
 * </ul>
 */
public final class MythEffects {
    private MythEffects() {}

    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ProjectZero.MOD_ID);

    public static final RegistryObject<MobEffect> LUMEN_BLESSING = EFFECTS.register("lumen_blessing",
            () -> new LumenBlessingEffect()
                    .addAttributeModifier(Attributes.LUCK, ProjectZero.id("lumen_blessing_luck"),
                            1.0, AttributeModifier.Operation.ADD_VALUE));

    public static final RegistryObject<MobEffect> LUMEN_CURSE = EFFECTS.register("lumen_curse",
            () -> new LumenCurseEffect()
                    .addAttributeModifier(Attributes.LUCK, ProjectZero.id("lumen_curse_luck"),
                            -2.0, AttributeModifier.Operation.ADD_VALUE));

    public static void register(IEventBus modBus) {
        EFFECTS.register(modBus);
    }

    private static final class LumenBlessingEffect extends MobEffect {
        LumenBlessingEffect() {
            super(MobEffectCategory.BENEFICIAL, 0x7CE6A8);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            int interval = 80 >> Math.min(amplifier, 2);
            return interval <= 0 || duration % interval == 0;
        }

        @Override
        public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity.getHealth() < entity.getMaxHealth()) {
                entity.heal(1.0F);
            }
            return true;
        }
    }

    private static final class LumenCurseEffect extends MobEffect {
        LumenCurseEffect() {
            super(MobEffectCategory.HARMFUL, 0x3E1C2A);
        }
    }
}
