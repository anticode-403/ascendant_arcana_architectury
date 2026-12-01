package me.anticode.ascendant_arcana.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.init.AArcanaAttributes;
import me.anticode.ascendant_arcana.init.AArcanaDataComponents;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.relics.RelicContents;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import net.minecraft.core.component.DataComponentHolder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DataComponentHolder.class)
public interface DataComponentHolderMixin {
    @Shadow
    @Nullable
    <T> T get(DataComponentType<? extends T> arg);

    @ModifyReturnValue(method = {"get", "getOrDefault"}, at = @At("RETURN"))
    private <T> T implementAttributeRelics(T original) {
        if (!(original instanceof ItemAttributeModifiers itemAttributeModifiers)) return original;
        RelicContents relics = get(AArcanaDataComponents.RELICS.get());
        if (relics == null || relics.isEmpty()) return original;
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        EquipmentSlotGroup slot = EquipmentSlotGroup.ANY;
        for (ItemAttributeModifiers.Entry entry : itemAttributeModifiers.modifiers()) {
            slot = entry.slot();
            builder.add(entry.attribute(), entry.modifier(), entry.slot());
        }
        for (RelicContents.RelicInstance relic : relics.relics()) {
            if (relic.relicType().type().equals(RelicTypes.DAMAGE)) {
                builder.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "damage_relic"), RelicHelper.getRawBonus(relic.relicType(), relic.strength()), relic.relicType().operation()), slot);
            } else if (relic.relicType().type().equals(RelicTypes.HASTE)) {
                builder.add(AArcanaAttributes.DRAW_SPEED,  new AttributeModifier(ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "haste_relic"), RelicHelper.getRawBonus(relic.relicType(), relic.strength()) / 2, relic.relicType().operation()), slot);
            } else if (relic.relicType().type().equals(RelicTypes.PROTECTION)) {
                builder.add(AArcanaAttributes.PROTECTION,  new AttributeModifier(ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "protection_relic"), RelicHelper.getRawBonus(relic.relicType(), relic.strength()), relic.relicType().operation()), slot);
            }
        }
        return (T) builder.build();
    }
}
