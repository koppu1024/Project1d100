package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100;

import mekanism.api.recipes.inputs.IInputHandler;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import mekanism.api.chemical.ChemicalStack;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * mixin.compatのMekanism用Mixin(OneInputCachedRecipeMixin/TwoInputCachedRecipeMixin)から呼ばれる。
 * コンストラクタ実行直後にprivate finalフィールドをリフレクションで差し替えることで、
 * ・outputGetter(Function/BiFunction): 戻り値のスタック量を成果物生成量ロールで倍率化(MULTIPLY)
 * ・inputHandler/secondaryInputHandler: getRecipeInput()の戻り値のスタック量を資源消費割合ロールで
 *   減らす(パーセンテージ)
 * を行う。ConfigMultiplierと同じく、ForgeConfigSpecではなく通常のオブジェクトフィールドが対象。
 * ItemStack/FluidStack/ChemicalStack以外の出力型(ElectrolysisRecipeOutput等の複合型)は
 * 安全側に倒して倍率化をスキップする(クラッシュ・アイテム消失より「効果が及ばない」方を優先)。
 */
public final class MekanismRecipeScaling {
    private MekanismRecipeScaling() {
    }

    public static void scaleOneInput(Object cachedRecipe) {
        wrapOutputGetter(cachedRecipe, "outputGetter", false);
        wrapInputHandler(cachedRecipe, "inputHandler");
    }

    public static void scaleTwoInput(Object cachedRecipe) {
        wrapOutputGetter(cachedRecipe, "outputGetter", true);
        wrapInputHandler(cachedRecipe, "inputHandler");
        wrapInputHandler(cachedRecipe, "secondaryInputHandler");
    }

    @SuppressWarnings("unchecked")
    private static void wrapOutputGetter(Object instance, String fieldName, boolean biFunction) {
        Object original = getField(instance, fieldName);
        if (original == null) {
            return;
        }
        int roll = Project1d100RollAccess.mekanismOutputRoll();
        if (roll == 1) {
            return;
        }
        Object wrapped;
        if (biFunction) {
            BiFunction<Object, Object, Object> delegate = (BiFunction<Object, Object, Object>) original;
            wrapped = (BiFunction<Object, Object, Object>) (a, b) -> scale(delegate.apply(a, b), roll);
        } else {
            Function<Object, Object> delegate = (Function<Object, Object>) original;
            wrapped = (Function<Object, Object>) in -> scale(delegate.apply(in), roll);
        }
        setField(instance, fieldName, wrapped);
    }

    @SuppressWarnings("unchecked")
    private static void wrapInputHandler(Object instance, String fieldName) {
        Object original = getField(instance, fieldName);
        if (original == null || !(original instanceof IInputHandler)) {
            return;
        }
        int roll = Project1d100RollAccess.mekanismInputReductionRoll();
        if (roll == 100) {
            return;
        }
        double factor = roll / 100.0;
        IInputHandler<Object> delegate = (IInputHandler<Object>) original;
        Object proxy = Proxy.newProxyInstance(
                IInputHandler.class.getClassLoader(),
                new Class<?>[] {IInputHandler.class},
                (InvocationHandler) (proxyObj, method, args) -> {
                    if ("getRecipeInput".equals(method.getName())) {
                        Object result = method.invoke(delegate, args);
                        return scaleDown(result, factor);
                    }
                    return method.invoke(delegate, args);
                });
        setField(instance, fieldName, proxy);
    }

    private static Object scale(Object stack, int roll) {
        if (stack instanceof ItemStack item) {
            if (item.isEmpty()) {
                return item;
            }
            ItemStack copy = item.copy();
            copy.setCount(Math.max(1, item.getCount() * roll));
            return copy;
        }
        if (stack instanceof FluidStack fluid) {
            FluidStack copy = fluid.copy();
            copy.setAmount(Math.max(1, fluid.getAmount() * roll));
            return copy;
        }
        if (stack instanceof ChemicalStack<?> chemical) {
            ChemicalStack<?> copy = chemical.copy();
            copy.setAmount(Math.max(1L, chemical.getAmount() * (long) roll));
            return copy;
        }
        return stack;
    }

    private static Object scaleDown(Object stack, double factor) {
        if (stack instanceof ItemStack item) {
            if (item.isEmpty()) {
                return item;
            }
            ItemStack copy = item.copy();
            copy.setCount(Math.max(1, (int) Math.round(item.getCount() * factor)));
            return copy;
        }
        if (stack instanceof FluidStack fluid) {
            FluidStack copy = fluid.copy();
            copy.setAmount(Math.max(1, (int) Math.round(fluid.getAmount() * factor)));
            return copy;
        }
        if (stack instanceof ChemicalStack<?> chemical) {
            ChemicalStack<?> copy = chemical.copy();
            copy.setAmount(Math.max(1L, Math.round(chemical.getAmount() * factor)));
            return copy;
        }
        return stack;
    }

    private static Object getField(Object instance, String name) {
        try {
            Field field = instance.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(instance);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private static void setField(Object instance, String name, Object value) {
        try {
            Field field = instance.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(instance, value);
        } catch (ReflectiveOperationException e) {
            // フィールド名がMekanismの更新で変わった等、予期しない場合は何もせず据え置く。
        }
    }
}
