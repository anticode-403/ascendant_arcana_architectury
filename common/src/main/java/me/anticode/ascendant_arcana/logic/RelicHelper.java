package me.anticode.ascendant_arcana.logic;

import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.init.AArcanaDataComponents;
import me.anticode.ascendant_arcana.init.AArcanaTags;
import me.anticode.ascendant_arcana.item.RelicItem;
import me.anticode.ascendant_arcana.relics.RelicContents;
import me.anticode.ascendant_arcana.relics.RelicEntry;
import me.anticode.ascendant_arcana.relics.RelicRegistry;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.*;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedList;
import java.util.List;

public class RelicHelper {
    public static int getRelicCapacity(ItemStack stack) {
        int base_capacity = AscendantArcana.config.base_relic_capacity;
        if (AscendantArcana.config.base_relic_capacity_overrides.containsKey(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())) {
            base_capacity = AscendantArcana.config.base_relic_capacity_overrides.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        }
        if (stack.has(AArcanaDataComponents.BONUS_RELIC_CAPACITY.get())) {
            return base_capacity + stack.get(AArcanaDataComponents.BONUS_RELIC_CAPACITY.get());
        }
        return base_capacity;
    }

    public static @Nullable RelicContents fromStack(ItemStack stack) {
        return stack.get(AArcanaDataComponents.RELICS.get());
    }

    public static float modifyMiningSpeed(ItemStack stack, float speed) {
        if (speed <= 0F) return speed;
        return (float) RelicHelper.applyAllRelicsOfType(RelicTypes.HASTE, speed, stack);
    }

    public static double applyAllRelicsOfType(ResourceLocation relicType, double base, ItemStack stack) {
        RelicContents relicContents = fromStack(stack);
        if (relicContents == null || relicContents.isEmpty()) return base;
        double returnValue = base;
        for (RelicContents.RelicInstance entry : relicContents.relics()) {
            if (!entry.relicType().type().equals(relicType)) continue;
            returnValue = entry.relicType().applyOperation(returnValue, entry.strength());
        }
        return returnValue;
    }

    public static boolean containsAnyOfType(ResourceLocation relicType, ItemStack stack) {
        RelicContents relicContents = fromStack(stack);
        if (relicContents == null || relicContents.isEmpty()) return false;
        for (RelicContents.RelicInstance entry : relicContents.relics()) {
            if (entry.relicType().type().equals(relicType)) return true;
        }
        return false;
    }

    public static boolean canApplyRelic(ItemStack baseStack, ItemStack relicStack) {
        if (baseStack.is(AArcanaTags.Items.INFUSION_BLACKLIST)) return false;
        RelicContents baseRelicContents = fromStack(baseStack);

        RelicEntry relicType = RelicItem.getRelicType(relicStack);
        EquipmentSlot slot = EquipmentSlot.MAINHAND;
        if (baseStack.getItem() instanceof Equipable equipable) slot = equipable.getEquipmentSlot();
        if ((baseRelicContents == null && getRelicCapacity(baseStack) > 0) || (baseRelicContents != null && baseRelicContents.size() < getRelicCapacity(baseStack))) {
            boolean slotTest = false;
            for (EquipmentSlotGroup group : relicType.slots()) {
                slotTest = group.test(slot);
                if (slotTest) break;
            }
            if (!slotTest) return false;
            if (relicType.type().equals(RelicTypes.DURABILITY) && baseStack.isDamageableItem()) return true;
            else if (relicType.type().equals(RelicTypes.ENCHANTMENT_CAPACITY) && (baseStack.isEnchantable() || baseStack.isEnchanted())) return true;
            else return true;
        }
        else if (relicStack.getItem() instanceof RelicItem) {
            if (baseRelicContents != null && baseRelicContents.getStrength(relicType) != 0) {
                return RelicItem.getRelicStrength(relicStack) > baseRelicContents.getStrength(relicType);
            }
        }
        return false;
    }

    public static boolean canApplyRelic (ItemStack stack, RelicEntry relic, int strength) {
        if (!stack.has(AArcanaDataComponents.RELICS.get()) && getRelicCapacity(stack) > 0) return true;
        RelicContents relicContents = fromStack(stack);
        if (relicContents == null) return false;
        if (relicContents.getStrength(relic) != 0 && strength > relicContents.getStrength(relic)) return true;
        else return getRelicCapacity(stack) > relicContents.size();
    }

    public static void infuseRelic(ItemStack stack, RelicEntry relicType, int strength) {
        RelicContents relicContents = fromStack(stack);
        List<RelicContents.RelicInstance> relics = new LinkedList<>();
        if (relicContents != null) {
            for (RelicContents.RelicInstance entry : relicContents.relics()) {
                if (entry.relicType().equals(relicType)) continue;
                relics.add(entry);
            }
        }
        relics.add(new RelicContents.RelicInstance(relicType, strength));
        stack.set(AArcanaDataComponents.RELICS.get(), RelicContents.of(relics));
    }

    public static double getRawBonus(RelicEntry relicEntry, int strength) {
        return relicEntry.getStrength(strength);
    }

    public static double getAllRawBonusesOfType(ResourceLocation relicType, ItemStack stack) {
        RelicContents relicContents = fromStack(stack);
        if (relicContents == null || relicContents.isEmpty()) return 0;
        double returnValue = 0;
        for (RelicContents.RelicInstance entry : relicContents.relics()) {
            if (entry.relicType() == null) {
                // SOMETHING HAS GONE VERY WRONG!!
                continue;
            }
            if (!entry.relicType().type().equals(relicType)) continue;
            returnValue += entry.relicType().getStrength(entry.strength());
        }
        return returnValue;
    }

    public static int getTooltipStrength(RelicEntry relicEntry, int strength) {
        if (strength == 0) return 0;
        double base = getRawBonus(relicEntry, strength);
        return switch (relicEntry.operation()) {
            case ADD_MULTIPLIED_BASE, ADD_MULTIPLIED_TOTAL -> (int) Math.round(base * 100);
            case ADD_VALUE -> (int) base;
        };
    }

    public static Component getRelicTypeText(RelicEntry relicType) {
        ResourceLocation resourceLocation = relicType.type();
        return Component.translatable("item." + resourceLocation.getNamespace() + ".relics.type." + resourceLocation.getPath());
    }

    public static Component getRelicStrengthName(int strength) {
        return Component.translatable("item.relics.strength." + strength);
    }

    public static Component getRelicTypeName(RelicEntry relicType) {
        ResourceLocation resourceLocation = RelicRegistry.getId(relicType);
        return Component.translatable("item." + resourceLocation.getNamespace() + ".relics.name." + resourceLocation.getPath());
    }
}
