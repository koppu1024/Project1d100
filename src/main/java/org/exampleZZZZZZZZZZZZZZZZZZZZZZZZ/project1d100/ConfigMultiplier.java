package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ConfigTracker;
import net.minecraftforge.fml.config.ModConfig;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * 現在ロードされている全MOD(自MOD含む)のForgeConfigSpec数値項目を横断的に見つけ、
 * RollTableの倍率で値を書き換える/元に戻す。
 * 書き換えはConfigValue内部のキャッシュフィールドをリフレクションで直接差し替えることで行い、
 * {@link ForgeConfigSpec.ConfigValue#set}は使わない。Forgeのconfigは内部的に
 * AutosaveCommentedFileConfigでラップされており、.set()を呼ぶと即座に設定ファイルへ書き込まれて
 * しまう(他MODのconfigファイルを書き換えてしまう上、Windowsでのファイルロック競合により
 * クラッシュすることがあるため)。
 * また、「無限」を表す意図で非常に大きい値がデフォルトになっているconfig項目(例:
 * MekanismのCREATIVEティアのタンク容量)を倍率化するとInteger/Longの桁あふれで負の値になり、
 * 他MOD側の検証処理がクラッシュする実例があったため、桁あふれが起きる項目は倍率を適用せず
 * 元の値のまま据え置く。
 */
public final class ConfigMultiplier {
    private ConfigMultiplier() {
    }

    private static final Field CACHED_VALUE_FIELD;

    static {
        try {
            CACHED_VALUE_FIELD = ForgeConfigSpec.ConfigValue.class.getDeclaredField("cachedValue");
            CACHED_VALUE_FIELD.setAccessible(true);
        } catch (NoSuchFieldException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /** key("modid|a.b.c") -> サーバー起動時に読み取った元の値。revert用。 */
    private static final Map<String, Number> ORIGINAL_VALUES = new LinkedHashMap<>();

    public static void forEachNumericLeaf(BiConsumer<String, ForgeConfigSpec.ConfigValue<?>> consumer) {
        for (Map.Entry<ModConfig.Type, java.util.Set<ModConfig>> entry : ConfigTracker.INSTANCE.configSets().entrySet()) {
            // CLIENT configはUIレイアウト(メニューのボタン行番号・ピクセルオフセット等)がほとんどで、
            // ゲームプレイ上の数値ではない。倍率化すると、例えばCreateの
            // 「メインメニューのConfigボタンを何行目に出すか」という小さなint設定が1d100倍されて
            // 固定長リストの範囲外を読みに行きIndexOutOfBoundsExceptionでクラッシュする実例があったため、
            // CLIENT configは対象から除外する(COMMON/SERVERのみ倍率化)。
            if (entry.getKey() == ModConfig.Type.CLIENT) {
                continue;
            }
            for (ModConfig modConfig : entry.getValue()) {
                if (!(modConfig.getSpec() instanceof ForgeConfigSpec spec) || !spec.isLoaded()) {
                    continue;
                }
                walk(modConfig.getModId(), spec.getValues(), List.of(), consumer);
            }
        }
    }

    private static void walk(String modId, UnmodifiableConfig values, List<String> path,
                              BiConsumer<String, ForgeConfigSpec.ConfigValue<?>> consumer) {
        values.valueMap().forEach((name, value) -> {
            List<String> childPath = new ArrayList<>(path);
            childPath.add(name);
            if (value instanceof ForgeConfigSpec.ConfigValue<?> configValue) {
                Object sample = safeGet(configValue);
                if (sample instanceof Integer || sample instanceof Long || sample instanceof Double) {
                    consumer.accept(modId + "|" + String.join(".", childPath), configValue);
                }
            } else if (value instanceof UnmodifiableConfig nested) {
                walk(modId, nested, childPath, consumer);
            }
        });
    }

    private static Object safeGet(ForgeConfigSpec.ConfigValue<?> value) {
        try {
            return value.get();
        } catch (Exception e) {
            return null;
        }
    }

    /** サーバー起動時などに、見つかった全ての数値configへRollTableの倍率を適用する。 */
    public static void applyAll(RollTable rollTable) {
        forEachNumericLeaf((key, value) -> applyOne(key, value, rollTable));
    }

    @SuppressWarnings("unchecked")
    private static void applyOne(String key, ForgeConfigSpec.ConfigValue<?> value, RollTable rollTable) {
        Number original = ORIGINAL_VALUES.computeIfAbsent(key, k -> (Number) value.get());
        String[] parts = key.split("\\|", 2);
        int roll = rollTable.getConfigRoll(parts[0], parts[1]);
        Direction direction = classifyDirection(parts[0], parts[1]);
        setMultiplied((ForgeConfigSpec.ConfigValue<Object>) value, original, roll, direction);
    }

    private enum Direction {
        /** 通常通りroll倍する(貯蔵量・生成量・運搬効率など)。 */
        MULTIPLY,
        /** roll分の1にする(エネルギー消費量。rollが大きいほど省エネになる)。 */
        DIVIDE
    }

    /**
     * MekanismのmachineエネルギーCost(usage.*)と、Industrial Foregoingの各機械の
     * エネルギー消費量(*.powerPerTick / *.powerPerOperation)だけは、ユーザー合意の通り
     * 「1d100分の1」(DIVIDE)にする。それ以外は通常通りMULTIPLY。
     */
    private static Direction classifyDirection(String modId, String path) {
        if ("mekanism".equals(modId) && (path.equals("usage") || path.startsWith("usage."))) {
            return Direction.DIVIDE;
        }
        if ("industrialforegoing".equals(modId)
                && (path.endsWith("powerPerTick") || path.endsWith("powerPerOperation"))) {
            return Direction.DIVIDE;
        }
        return Direction.MULTIPLY;
    }

    private static void setMultiplied(ForgeConfigSpec.ConfigValue<Object> value, Number original, int roll,
                                       Direction direction) {
        Object newValue;
        if (original instanceof Integer i) {
            if (direction == Direction.DIVIDE) {
                newValue = i / roll;
            } else {
                try {
                    newValue = Math.multiplyExact(i, roll);
                } catch (ArithmeticException overflow) {
                    return;
                }
            }
        } else if (original instanceof Long l) {
            if (direction == Direction.DIVIDE) {
                newValue = l / roll;
            } else {
                try {
                    newValue = Math.multiplyExact(l, (long) roll);
                } catch (ArithmeticException overflow) {
                    return;
                }
            }
        } else if (original instanceof Double d) {
            double result = direction == Direction.DIVIDE ? d / roll : d * roll;
            if (Double.isInfinite(result) || Double.isNaN(result)) {
                return;
            }
            newValue = result;
        } else {
            return;
        }
        setCachedValueOnly(value, newValue);
    }

    /** ファイルへは一切書き込まず、ConfigValueのキャッシュだけを差し替える。 */
    private static void setCachedValueOnly(ForgeConfigSpec.ConfigValue<?> value, Object newValue) {
        try {
            CACHED_VALUE_FIELD.set(value, newValue);
        } catch (IllegalAccessException e) {
            throw new RuntimeException("ConfigValueのcachedValueフィールドを書き換えられませんでした", e);
        }
    }

    /** 特定のconfig項目(modid + ドット区切りpath)だけを再ロールして適用する。見つかれば true。 */
    public static boolean rerollOne(String modId, String path, RollTable rollTable) {
        String targetKey = modId + "|" + path;
        boolean[] found = {false};
        forEachNumericLeaf((key, value) -> {
            if (key.equals(targetKey)) {
                found[0] = true;
                rollTable.rerollConfigStat(modId, path);
                applyOne(key, value, rollTable);
            }
        });
        return found[0];
    }

    /** サーバー停止時に、記録しておいた元の値へ全て戻す。 */
    public static void revertAll() {
        forEachNumericLeaf((key, value) -> {
            Number original = ORIGINAL_VALUES.get(key);
            if (original != null) {
                setCachedValueOnly(value, original);
            }
        });
        ORIGINAL_VALUES.clear();
    }
}
