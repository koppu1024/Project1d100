package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.server.ServerLifecycleHooks;

/**
 * Mixinから倍率テーブルを安全に参照するための入口。
 * 稼働中のサーバー(シングルプレイの内蔵サーバーを含む)が存在しない場合は倍率1(無効)として扱う。
 */
public final class Project1d100RollAccess {
    private Project1d100RollAccess() {
    }

    public static int hardnessRoll(Block block) {
        RollTable table = resolveTable();
        return table == null ? 1 : table.getBlockHardnessRoll(block);
    }

    public static int resistanceRoll(Block block) {
        RollTable table = resolveTable();
        return table == null ? 1 : table.getBlockResistanceRoll(block);
    }

    /** Industrial ForegoingのInfinity Nuke起爆範囲に使う倍率。RollTableの「config」ロール枠を間借りする。 */
    public static int infinityNukeRadiusRoll() {
        RollTable table = resolveTable();
        return table == null ? 1 : table.getConfigRoll("industrialforegoing", "infinity_nuke_radius");
    }

    /** Infinity Nukeが起爆する瞬間に呼ばれ、起爆範囲の倍率をその場で振り直す。 */
    public static void rerollInfinityNukeRadius() {
        RollTable table = resolveTable();
        if (table != null) {
            table.rerollConfigStat("industrialforegoing", "infinity_nuke_radius");
        }
    }

    /**
     * Mekanismの加工機(OneInputCachedRecipe/TwoInputCachedRecipeベースの機種全般)の成果物生成量に
     * 掛ける倍率。個別レシピ単位ではなく、Mekanism全体で共通の倍率(「config」ロール枠を間借り)。
     */
    public static int mekanismOutputRoll() {
        RollTable table = resolveTable();
        return table == null ? 1 : table.getConfigRoll("mekanism", "processing_output");
    }

    /**
     * Mekanismの加工機が加工時に消費する資源の量を、このロール値(1〜100)を「%」として解釈し、
     * 元の消費量にこの割合を掛けて減らす(roll=100なら変化なし、roll=1ならほぼ消費しない)。
     */
    public static int mekanismInputReductionRoll() {
        RollTable table = resolveTable();
        return table == null ? 100 : table.getConfigRoll("mekanism", "processing_input_reduction");
    }

    /**
     * Createの加工レシピ(ProcessingRecipe全般: Crushing/Milling/Mixing/Pressing等)の所要tickを
     * この倍率で割る(rollが大きいほど速く終わる = 「加工速度」上昇)。
     */
    public static int createProcessingSpeedRoll() {
        RollTable table = resolveTable();
        return table == null ? 1 : table.getConfigRoll("create", "processing_speed");
    }

    private static RollTable resolveTable() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return null;
        }
        return RollTable.get(server.overworld());
    }
}
