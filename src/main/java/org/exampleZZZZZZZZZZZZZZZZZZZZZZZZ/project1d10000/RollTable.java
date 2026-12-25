package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d10000;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * ワールドごとに保持される1d100倍率テーブル。
 * ブロックの種類(硬度・爆発耐性・ドロップ量)と、全MODのconfig数値項目について、
 * それぞれ個別に1〜100の倍率をロールして記憶する。
 */
public class RollTable extends SavedData {
    private static final String DATA_NAME = Project1d10000.MODID + "_rolls";

    private final Map<String, Integer> blockHardnessRolls = new HashMap<>();
    private final Map<String, Integer> blockResistanceRolls = new HashMap<>();
    private final Map<String, Integer> blockDropRolls = new HashMap<>();
    private final Map<String, Integer> configRolls = new HashMap<>();

    public static RollTable get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(RollTable::load, RollTable::new, DATA_NAME);
    }

    public static int roll() {
        return ThreadLocalRandom.current().nextInt(1, 101);
    }

    public int getBlockHardnessRoll(Block block) {
        return getOrRoll(blockHardnessRolls, key(block));
    }

    public int getBlockResistanceRoll(Block block) {
        return getOrRoll(blockResistanceRolls, key(block));
    }

    public int getBlockDropRoll(Block block) {
        return getOrRoll(blockDropRolls, key(block));
    }

    public int getConfigRoll(String modId, String path) {
        return getOrRoll(configRolls, configKey(modId, path));
    }

    public int rerollBlockStat(Block block, String stat) {
        Map<String, Integer> map = blockMap(stat);
        if (map == null) {
            return 1;
        }
        int r = roll();
        map.put(key(block), r);
        setDirty();
        return r;
    }

    public int rerollConfigStat(String modId, String path) {
        int r = roll();
        configRolls.put(configKey(modId, path), r);
        setDirty();
        return r;
    }

    public void rerollAll() {
        blockHardnessRolls.replaceAll((k, v) -> roll());
        blockResistanceRolls.replaceAll((k, v) -> roll());
        blockDropRolls.replaceAll((k, v) -> roll());
        configRolls.replaceAll((k, v) -> roll());
        setDirty();
    }

    private Map<String, Integer> blockMap(String stat) {
        return switch (stat) {
            case "hardness" -> blockHardnessRolls;
            case "resistance" -> blockResistanceRolls;
            case "drop" -> blockDropRolls;
            default -> null;
        };
    }

    private int getOrRoll(Map<String, Integer> map, String key) {
        Integer existing = map.get(key);
        if (existing != null) {
            return existing;
        }
        int r = roll();
        map.put(key, r);
        setDirty();
        return r;
    }

    private static String key(Block block) {
        return String.valueOf(ForgeRegistries.BLOCKS.getKey(block));
    }

    private static String configKey(String modId, String path) {
        return modId + "|" + path;
    }

    public static RollTable load(CompoundTag tag) {
        RollTable table = new RollTable();
        loadMap(tag.getCompound("BlockHardness"), table.blockHardnessRolls);
        loadMap(tag.getCompound("BlockResistance"), table.blockResistanceRolls);
        loadMap(tag.getCompound("BlockDrop"), table.blockDropRolls);
        loadMap(tag.getCompound("Config"), table.configRolls);
        return table;
    }

    private static void loadMap(CompoundTag tag, Map<String, Integer> map) {
        for (String k : tag.getAllKeys()) {
            map.put(k, tag.getInt(k));
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.put("BlockHardness", saveMap(blockHardnessRolls));
        tag.put("BlockResistance", saveMap(blockResistanceRolls));
        tag.put("BlockDrop", saveMap(blockDropRolls));
        tag.put("Config", saveMap(configRolls));
        return tag;
    }

    private static CompoundTag saveMap(Map<String, Integer> map) {
        CompoundTag tag = new CompoundTag();
        map.forEach(tag::putInt);
        return tag;
    }
}
