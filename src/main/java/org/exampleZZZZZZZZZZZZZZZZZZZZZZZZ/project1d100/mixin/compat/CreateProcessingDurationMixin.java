package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100.mixin.compat;

import org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100.Project1d100RollAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * CreateのProcessingRecipe(Crushing/Milling/Mixing/Pressing/Cutting等、加工系レシピ全般の共通基底)
 * が持つ所要tick数(getProcessingDuration())を、Create全体共通の1d100倍率で割ることで
 * 「加工速度」をロールに応じて速くする(rollが大きいほど速く終わる)。
 */
@Mixin(targets = "com.simibubi.create.content.processing.recipe.ProcessingRecipe")
public abstract class CreateProcessingDurationMixin {

    @Inject(method = "getProcessingDuration", at = @At("RETURN"), cancellable = true, remap = false)
    private void project1d100$divideDuration(CallbackInfoReturnable<Integer> cir) {
        int roll = Project1d100RollAccess.createProcessingSpeedRoll();
        if (roll != 1) {
            int original = cir.getReturnValueI();
            cir.setReturnValue(Math.max(1, Math.round((float) original / roll)));
        }
    }
}
