package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100.mixin.compat;

import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.api.recipes.outputs.IOutputHandler;
import org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100.MekanismRecipeScaling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Mekanismの二入力加工機(コンバイナ・化学注入室・PRC等、TwoInputCachedRecipeを使う機種全般)用。
 * MekanismOneInputCachedRecipeMixinと同じ要領で、両方のinputHandlerとoutputGetter(BiFunction)を
 * 包み直す。
 */
@Mixin(targets = "mekanism.api.recipes.cache.TwoInputCachedRecipe")
public abstract class MekanismTwoInputCachedRecipeMixin {

    @Inject(method = "<init>", at = @At("RETURN"), remap = false)
    private void project1d100$scale(MekanismRecipe recipe, BooleanSupplier canHolderFunction,
                                      IInputHandler inputHandler, IInputHandler secondaryInputHandler,
                                      IOutputHandler outputHandler, Supplier inputSupplier,
                                      Supplier secondaryInputSupplier, BiFunction outputGetter,
                                      Predicate inputEmptyCheck, Predicate secondaryInputEmptyCheck,
                                      Predicate outputEmptyCheck, CallbackInfo ci) {
        MekanismRecipeScaling.scaleTwoInput(this);
    }
}
