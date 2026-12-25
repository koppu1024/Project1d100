package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d10000;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * mob個体(UUID)ごとの1d100倍率。
 * HP・攻撃力・移動速度・防御力・防具強度はVanillaのAttributeModifier(MULTIPLY_TOTAL)として
 * エンティティのAttributeInstanceに常駐させる(permanentModifierなのでNBTへ自動的に保存される)。
 * ドロップ量・経験値量に対応するAttributeは存在しないため、エンティティのPersistentDataに保存する。
 */
public final class EntityRolls {
    private EntityRolls() {
    }

    private static final UUID HP_ID = UUID.fromString("5c1b7b8a-1d10-0001-8000-000000000001");
    private static final UUID ATTACK_ID = UUID.fromString("5c1b7b8a-1d10-0002-8000-000000000002");
    private static final UUID SPEED_ID = UUID.fromString("5c1b7b8a-1d10-0003-8000-000000000003");
    private static final UUID ARMOR_ID = UUID.fromString("5c1b7b8a-1d10-0004-8000-000000000004");
    private static final UUID TOUGHNESS_ID = UUID.fromString("5c1b7b8a-1d10-0005-8000-000000000005");

    private static final String NBT_ROOT = "Project1d10000";
    private static final String NBT_DROP = "DropRoll";
    private static final String NBT_XP = "XpRoll";

    public record Result(int hp, Integer attack, int speed, int armor, int toughness, int drop, int xp) {
    }

    public static int roll() {
        return ThreadLocalRandom.current().nextInt(1, 101);
    }

    public static boolean isRolled(LivingEntity entity) {
        AttributeInstance hp = entity.getAttribute(Attributes.MAX_HEALTH);
        return hp != null && hp.getModifier(HP_ID) != null;
    }

    public static void ensureRolled(LivingEntity entity) {
        if (!isRolled(entity)) {
            reroll(entity);
        }
    }

    /** 対象の全ステータス(HP・攻撃力・移動速度・防御力・防具強度・ドロップ量・経験値量)を1d100で振り直す。 */
    public static Result reroll(LivingEntity entity) {
        int hp = applyAttribute(entity, Attributes.MAX_HEALTH, HP_ID, "project1d10000_hp");
        Integer attack = entity.getAttribute(Attributes.ATTACK_DAMAGE) != null
                ? applyAttribute(entity, Attributes.ATTACK_DAMAGE, ATTACK_ID, "project1d10000_attack")
                : null;
        int speed = applyAttribute(entity, Attributes.MOVEMENT_SPEED, SPEED_ID, "project1d10000_speed");
        int armor = applyAttribute(entity, Attributes.ARMOR, ARMOR_ID, "project1d10000_armor");
        int toughness = applyAttribute(entity, Attributes.ARMOR_TOUGHNESS, TOUGHNESS_ID, "project1d10000_toughness");
        entity.setHealth(entity.getMaxHealth());

        int drop = roll();
        int xp = roll();
        setRoll(entity, NBT_DROP, drop);
        setRoll(entity, NBT_XP, xp);

        return new Result(hp, attack, speed, armor, toughness, drop, xp);
    }

    /** 指定した1項目だけを振り直す。対応しない項目名や、対象が持たない属性(攻撃力が無いmob等)の場合はnull。 */
    public static Integer rerollStat(LivingEntity entity, String stat) {
        Integer result = switch (stat) {
            case "hp" -> applyAttribute(entity, Attributes.MAX_HEALTH, HP_ID, "project1d10000_hp");
            case "attack" -> entity.getAttribute(Attributes.ATTACK_DAMAGE) != null
                    ? applyAttribute(entity, Attributes.ATTACK_DAMAGE, ATTACK_ID, "project1d10000_attack")
                    : null;
            case "speed" -> applyAttribute(entity, Attributes.MOVEMENT_SPEED, SPEED_ID, "project1d10000_speed");
            case "armor" -> applyAttribute(entity, Attributes.ARMOR, ARMOR_ID, "project1d10000_armor");
            case "toughness" ->
                    applyAttribute(entity, Attributes.ARMOR_TOUGHNESS, TOUGHNESS_ID, "project1d10000_toughness");
            case "drop" -> {
                int r = roll();
                setRoll(entity, NBT_DROP, r);
                yield r;
            }
            case "xp" -> {
                int r = roll();
                setRoll(entity, NBT_XP, r);
                yield r;
            }
            default -> null;
        };
        if (stat.equals("hp") && result != null) {
            entity.setHealth(entity.getMaxHealth());
        }
        return result;
    }

    public static int getDropRoll(LivingEntity entity) {
        CompoundTag root = entity.getPersistentData().getCompound(NBT_ROOT);
        return root.contains(NBT_DROP) ? root.getInt(NBT_DROP) : 1;
    }

    public static int getXpRoll(LivingEntity entity) {
        CompoundTag root = entity.getPersistentData().getCompound(NBT_ROOT);
        return root.contains(NBT_XP) ? root.getInt(NBT_XP) : 1;
    }

    private static int applyAttribute(LivingEntity entity, Attribute attribute, UUID id, String name) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) {
            return 1;
        }
        instance.removePermanentModifier(id);
        int roll = roll();
        instance.addPermanentModifier(new AttributeModifier(id, name, roll - 1, AttributeModifier.Operation.MULTIPLY_TOTAL));
        return roll;
    }

    private static void setRoll(LivingEntity entity, String key, int value) {
        CompoundTag root = entity.getPersistentData().getCompound(NBT_ROOT);
        root.putInt(key, value);
        entity.getPersistentData().put(NBT_ROOT, root);
    }
}
