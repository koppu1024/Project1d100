package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.project1d100;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * mob・プレイヤー個体(UUID)ごとの1d100倍率。
 * ForgeRegistries.ATTRIBUTESに登録されている全Attribute(Vanilla・Forge・他MOD問わず、その個体が
 * 実際に持っているものだけ)をAttributeModifier(MULTIPLY_TOTAL)として常駐させる(permanentModifierな
 * のでNBTへ自動的に保存される)。「サイズ(scale)」系のAttributeだけは、1d100の生の値だとサイズが
 * 最大100倍になり破綻するため、roll/10(0.1倍〜10倍)に抑える。
 * ドロップ量・経験値量に対応するAttributeは存在しないため、エンティティのPersistentDataに保存する。
 */
public final class EntityRolls {
    private EntityRolls() {
    }

    // 旧実装(固定5項目)で使っていたUUID。既存ワールドに残る可能性のある古いmodifierを
    // 確実に掃除するためだけに保持する(新規ロールは下のidFor()で算出した決定的UUIDを使う)。
    private static final UUID LEGACY_HP_ID = UUID.fromString("5c1b7b8a-1d10-0001-8000-000000000001");
    private static final UUID LEGACY_ATTACK_ID = UUID.fromString("5c1b7b8a-1d10-0002-8000-000000000002");
    private static final UUID LEGACY_SPEED_ID = UUID.fromString("5c1b7b8a-1d10-0003-8000-000000000003");
    private static final UUID LEGACY_ARMOR_ID = UUID.fromString("5c1b7b8a-1d10-0004-8000-000000000004");
    private static final UUID LEGACY_TOUGHNESS_ID = UUID.fromString("5c1b7b8a-1d10-0005-8000-000000000005");

    private static final String NBT_ROOT = "Project1d100";
    private static final String NBT_DROP = "DropRoll";
    private static final String NBT_XP = "XpRoll";
    private static final String NBT_COOLDOWN = "CooldownRoll";

    /**
     * Iron's Spells 'n SpellbooksのCOOLDOWN_REDUCTION属性は、通常のMULTIPLY_TOTALロールを
     * 適用すると同MOD内蔵のsoft-cap計算式と絡んで「1d100分の1」という単純な効果から大きく
     * ズレてしまう(詳細はWORKLOG参照)。そのため汎用ロール対象からは除外し、専用の
     * cooldownRoll(下記)とcompat Mixinで直接「1d100分の1」を実現する。
     */
    private static final ResourceLocation EXCLUDED_IRONS_SPELLBOOKS_COOLDOWN =
            new ResourceLocation("irons_spellbooks", "cooldown_reduction");

    public record Result(Map<Attribute, Integer> attributeRolls, int drop, int xp, int cooldown, Integer l2Level) {
        public Integer get(Attribute attribute) {
            return attributeRolls.get(attribute);
        }
    }

    public static int roll() {
        return ThreadLocalRandom.current().nextInt(1, 101);
    }

    public static boolean isRolled(LivingEntity entity) {
        AttributeInstance hp = entity.getAttribute(Attributes.MAX_HEALTH);
        return hp != null && hp.getModifier(idFor(Attributes.MAX_HEALTH)) != null;
    }

    public static void ensureRolled(LivingEntity entity) {
        if (!isRolled(entity)) {
            reroll(entity);
        }
    }

    /** 対象が持つ全Attribute・ドロップ量・経験値量を1d100で振り直し、HPを全快させる(百面ダイス・初回スポーン用)。 */
    public static Result reroll(LivingEntity entity) {
        return rerollInternal(entity, true);
    }

    /**
     * ダメージを与えた/受けた際の自動リロール用。全Attribute・ドロップ量・経験値量を振り直すが、
     * HPの全快はしない(毎ヒットで全快すると実質無敵になってしまうため)。
     */
    public static Result rerollOnDamage(LivingEntity entity) {
        return rerollInternal(entity, false);
    }

    private static Result rerollInternal(LivingEntity entity, boolean healToFull) {
        Map<Attribute, Integer> rolls = new LinkedHashMap<>();
        for (Attribute attribute : ForgeRegistries.ATTRIBUTES.getValues()) {
            if (isExcludedFromGenericRoll(attribute)) {
                continue;
            }
            AttributeInstance instance = entity.getAttribute(attribute);
            if (instance == null) {
                continue;
            }
            rolls.put(attribute, applyAttribute(entity, attribute));
        }
        if (healToFull) {
            entity.setHealth(entity.getMaxHealth());
        }

        int drop = roll();
        int xp = roll();
        int cooldown = roll();
        setRoll(entity, NBT_DROP, drop);
        setRoll(entity, NBT_XP, xp);
        setRoll(entity, NBT_COOLDOWN, cooldown);

        Integer l2Level = L2HostilityIntegration.isLoaded()
                ? L2HostilityIntegration.multiplyLevel(entity, roll())
                : null;

        return new Result(rolls, drop, xp, cooldown, l2Level);
    }

    private static boolean isExcludedFromGenericRoll(Attribute attribute) {
        ResourceLocation id = ForgeRegistries.ATTRIBUTES.getKey(attribute);
        return EXCLUDED_IRONS_SPELLBOOKS_COOLDOWN.equals(id);
    }

    /**
     * 指定した1項目だけを振り直す。statは"drop"/"xp"、またはAttributeの登録名(例: "minecraft:generic.max_health")。
     * 対応しない項目名や、対象が持たない属性の場合はnull。
     */
    public static Integer rerollStat(LivingEntity entity, String stat) {
        if (stat.equals("drop")) {
            int r = roll();
            setRoll(entity, NBT_DROP, r);
            return r;
        }
        if (stat.equals("xp")) {
            int r = roll();
            setRoll(entity, NBT_XP, r);
            return r;
        }
        if (stat.equals("cooldown")) {
            int r = roll();
            setRoll(entity, NBT_COOLDOWN, r);
            return r;
        }
        if (stat.equals("l2level")) {
            return L2HostilityIntegration.isLoaded() ? L2HostilityIntegration.multiplyLevel(entity, roll()) : null;
        }
        ResourceLocation id = ResourceLocation.tryParse(stat);
        Attribute attribute = id == null ? null : ForgeRegistries.ATTRIBUTES.getValue(id);
        if (attribute == null) {
            return null;
        }
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) {
            return null;
        }
        int roll = applyAttribute(entity, attribute);
        if (attribute == Attributes.MAX_HEALTH) {
            entity.setHealth(entity.getMaxHealth());
        }
        return roll;
    }

    public static int getDropRoll(LivingEntity entity) {
        CompoundTag root = entity.getPersistentData().getCompound(NBT_ROOT);
        return root.contains(NBT_DROP) ? root.getInt(NBT_DROP) : 1;
    }

    public static int getXpRoll(LivingEntity entity) {
        CompoundTag root = entity.getPersistentData().getCompound(NBT_ROOT);
        return root.contains(NBT_XP) ? root.getInt(NBT_XP) : 1;
    }

    /** Iron's Spells 'n Spellbooks等、クールダウンを「1d100分の1」にする互換Mixinが参照する。 */
    public static int getCooldownRoll(LivingEntity entity) {
        CompoundTag root = entity.getPersistentData().getCompound(NBT_ROOT);
        return root.contains(NBT_COOLDOWN) ? root.getInt(NBT_COOLDOWN) : 1;
    }

    private static int applyAttribute(LivingEntity entity, Attribute attribute) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) {
            return 1;
        }
        instance.removePermanentModifier(idFor(attribute));
        removeLegacyModifier(instance, attribute);
        int roll = roll();
        double amount = isScaleAttribute(attribute) ? (roll / 10.0) - 1.0 : (double) (roll - 1);
        instance.addPermanentModifier(new AttributeModifier(idFor(attribute), nameFor(attribute), amount,
                AttributeModifier.Operation.MULTIPLY_TOTAL));
        return roll;
    }

    /** 旧実装(固定5項目のみ対応していた頃)の固定UUIDが残っていれば掃除する。 */
    private static void removeLegacyModifier(AttributeInstance instance, Attribute attribute) {
        if (attribute == Attributes.MAX_HEALTH) {
            instance.removePermanentModifier(LEGACY_HP_ID);
        } else if (attribute == Attributes.ATTACK_DAMAGE) {
            instance.removePermanentModifier(LEGACY_ATTACK_ID);
        } else if (attribute == Attributes.MOVEMENT_SPEED) {
            instance.removePermanentModifier(LEGACY_SPEED_ID);
        } else if (attribute == Attributes.ARMOR) {
            instance.removePermanentModifier(LEGACY_ARMOR_ID);
        } else if (attribute == Attributes.ARMOR_TOUGHNESS) {
            instance.removePermanentModifier(LEGACY_TOUGHNESS_ID);
        }
    }

    /** "サイズ・スケール"系のAttributeかどうかを登録名で判定する(Vanilla 1.20.1には存在しないが、
     * AttributeFix等のMODが追加する場合に備えた汎用判定。見つからなければ何もしないだけで安全)。 */
    private static boolean isScaleAttribute(Attribute attribute) {
        ResourceLocation id = ForgeRegistries.ATTRIBUTES.getKey(attribute);
        return id != null && id.getPath().toLowerCase(Locale.ROOT).contains("scale");
    }

    private static UUID idFor(Attribute attribute) {
        ResourceLocation id = ForgeRegistries.ATTRIBUTES.getKey(attribute);
        String key = "project1d100:" + (id == null ? attribute.getDescriptionId() : id.toString());
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
    }

    private static String nameFor(Attribute attribute) {
        ResourceLocation id = ForgeRegistries.ATTRIBUTES.getKey(attribute);
        return "project1d100_" + (id == null ? attribute.getDescriptionId() : id.toString());
    }

    private static void setRoll(LivingEntity entity, String key, int value) {
        CompoundTag root = entity.getPersistentData().getCompound(NBT_ROOT);
        root.putInt(key, value);
        entity.getPersistentData().put(NBT_ROOT, root);
    }
}
