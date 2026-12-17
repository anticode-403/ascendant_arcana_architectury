package me.anticode.ascendant_arcana.item;

import me.anticode.ascendant_arcana.init.AArcanaDataComponents;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.relics.RelicContents;
import me.anticode.ascendant_arcana.relics.RelicEntry;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class RelicItem extends Item {
    public RelicItem(Properties settings) {
        super(settings.stacksTo(1).rarity(Rarity.UNCOMMON));
    }

    @Override
    public @NotNull Component getName(ItemStack stack) {
        if (getRelicStrength(stack) == 0 || getRelicType(stack) == null) return Component.translatable("item.relics.unknown");
        return Component.translatable(getDescriptionId(), RelicHelper.getRelicStrengthName(getRelicStrength(stack)), RelicHelper.getRelicTypeName(getRelicType(stack)));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flags) {
        super.appendHoverText(stack, context, tooltip, flags);
        if (getRelicStrength(stack) == 0 || getRelicType(stack) == null) return;
        RelicEntry relicEntry = getRelicType(stack);
        int visualStrength = RelicHelper.getTooltipStrength(relicEntry, getRelicStrength(stack));
        Component relicName = RelicHelper.getRelicTypeText(relicEntry);
        String hasPercent = (relicEntry.operation() == AttributeModifier.Operation.ADD_VALUE) ? "" : "%";
        Component line = Component.translatable("item.relics.tooltip", visualStrength, relicName, hasPercent).withStyle(ChatFormatting.BLUE);
        String appliedToTooltip = "item.relics.tooltip.applied_any";
        if (relicEntry.slots().contains(EquipmentSlotGroup.ARMOR) || relicEntry.slots().contains(EquipmentSlotGroup.HEAD) || relicEntry.slots().contains(EquipmentSlotGroup.CHEST) || relicEntry.slots().contains(EquipmentSlotGroup.LEGS) || relicEntry.slots().contains(EquipmentSlotGroup.FEET)) {
            appliedToTooltip = "item.relics.tooltip.applied_armor";
        }
        else if (relicEntry.slots().contains(EquipmentSlotGroup.HAND) || relicEntry.slots().contains(EquipmentSlotGroup.MAINHAND) || relicEntry.slots().contains(EquipmentSlotGroup.OFFHAND)) {
            appliedToTooltip = "item.relics.tooltip.applied_tool";
        }
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable(appliedToTooltip).withStyle(ChatFormatting.GRAY));
        tooltip.add(line);
    }

    @Nullable
    public static RelicEntry getRelicType(ItemStack stack) {
        if (stack.has(AArcanaDataComponents.STORED_RELICS.get())) return stack.get(AArcanaDataComponents.STORED_RELICS.get()).relics().get(0).relicType();
        else return null;
    }

    public static int isRelicTypeItemProp(ItemStack stack, ResourceLocation relicType) {
        if (getRelicType(stack) != null) {
            return getRelicType(stack).type().equals(relicType) ? 1 : 0;
        }
        else if (relicType.equals(RelicTypes.ENCHANTMENT_CAPACITY)) return 1;
        else return 0;
    }

    public static int getRelicStrength(ItemStack stack) {
        if (stack.has(AArcanaDataComponents.STORED_RELICS.get())) return stack.get(AArcanaDataComponents.STORED_RELICS.get()).relics().get(0).strength();
        else return 0;
    }

    public static void writeRelicData(ItemStack stack, RelicEntry relicEntry, int strength) {
        stack.set(AArcanaDataComponents.STORED_RELICS.get(), new RelicContents(List.of(new RelicContents.RelicInstance(relicEntry, strength))));
    }
}