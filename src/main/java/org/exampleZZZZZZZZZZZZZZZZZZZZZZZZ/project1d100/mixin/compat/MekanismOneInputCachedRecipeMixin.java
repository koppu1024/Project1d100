package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100.mixin.compat;

import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.api.recipes.outputs.IOutputHandler;
import org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100.MekanismRecipeScaling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Mekanismの大半の単入力加工機(粉砕・濃縮・精錬等、OneInputCachedRecipeを使う機種全般)が
 * 共通で通るコンストラクタ。生成直後にinputHandler/outputGetterフィールドをMekanismRecipeScalingで
 * 包み直すことで、「成果物生成量」「資源消費割合」を個別機種ごとのMixin無しで横断的に実現する。
 */
@Mixin(targets = "mekanism.api.recipes.cache.OneInputCachedRecipe")
public abstract class MekanismOneInputCachedRecipeMixin {

    @Inject(method = "<init>", at = @At("RETURN"), remap = false)
    private void project1d100$scale(MekanismRecipe recipe, BooleanSupplier canHolderFunction,
                                     IInputHandler inputHandler, IOutputHandler outputHandler,
                                     Supplier inputSupplier, Function outputGetter,
                                     Predicate inputEmptyCheck, Predicate outputEmptyCheck,
                                     CallbackInfo ci) {
        MekanismRecipeScaling.scaleOneInput(this);
    }
}
