package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100.mixin.compat;

import net.minecraft.world.entity.LivingEntity;
import org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100.EntityRolls;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iron's Spells 'n Spellbooksがロードされている場合にのみ適用される互換Mixin
 * (project1d100-compat.mixins.json、required=falseで登録)。
 * COOLDOWN_REDUCTION属性を通常通りMULTIPLY_TOTALでロールすると、同MOD内蔵のsoft-cap計算式
 * (Utils.softCapFormula)と絡んで「1d100分の1」から大きくズレてしまうため、EntityRollsでは
 * この属性を汎用ロール対象から除外し(EntityRolls.EXCLUDED_IRONS_SPELLBOOKS_COOLDOWN)、
 * 代わりにUtils.applyCooldownReductionの戻り値(最終的なクールダウンtick数)を、個体別の
 * 専用ロール(EntityRolls.getCooldownRoll)でそのまま割ることで「1d100分の1」を直接実現する。
 */
@Mixin(targets = "io.redspace.ironsspellbooks.api.util.Utils")
public abstract class IronsSpellsCooldownMixin {

    @Inject(method = "applyCooldownReduction", at = @At("RETURN"), cancellable = true, remap = false)
    private static void project1d100$divideCooldown(int baseCooldown, LivingEntity entity,
                                                      CallbackInfoReturnable<Integer> cir) {
        if (entity == null) {
            return;
        }
        int roll = EntityRolls.getCooldownRoll(entity);
        if (roll != 1) {
            cir.setReturnValue(cir.getReturnValueI() / roll);
        }
    }
}
