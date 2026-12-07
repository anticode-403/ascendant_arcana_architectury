package me.anticode.ascendant_arcana.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.init.AArcanaDataComponents;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.relics.RelicContents;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Shadow
    public abstract Item getItem();

    @Shadow
    public abstract boolean is(Item item);

    @ModifyReturnValue(method = "getDestroySpeed", at = @At("RETURN"))
    private float modifyBaseMiningSpeed(float original) {
        ItemStack itemStack = (ItemStack)(Object)this;
        if (original <= 1F || !itemStack.has(DataComponents.TOOL)) return original;
        if (itemStack.getItem() instanceof SwordItem || itemStack.getItem() instanceof ShearsItem) return original;

        float multiplier = Math.max(0F, AscendantArcana.config.mining_speed_multiplier - 1F);
        float scale = Mth.clamp((original - 2F) / 6F, 0F, 1F);
        scale = 0.05F + 0.95F * scale;

        return original + Mth.floor(original * multiplier * scale);
    }

    @ModifyReturnValue(method = "getMaxDamage", at = @At("RETURN"))
    private int implementDurabilityRelic(int maxDamage) {
        return Mth.floor(
                RelicHelper.applyAllRelicsOfType(RelicTypes.DURABILITY, maxDamage, (ItemStack)(Object)this)
        );
    }

    @Inject(method = "getTooltipLines", at = @At(value = "RETURN"))
    private void addRelicTooltipInfo(Item.TooltipContext tooltipContext, Player player, TooltipFlag tooltipFlag, CallbackInfoReturnable<List<Component>> cir) {
        List<Component> tooltip = cir.getReturnValue();
        ItemStack itemStack = (ItemStack)(Object)this;
        if (!itemStack.has(AArcanaDataComponents.RELICS.get())) return;
        RelicContents relics = itemStack.get(AArcanaDataComponents.RELICS.get());
        if (relics == null || relics.isEmpty()) return;
        int i = 1;
        tooltip.add(i++, Component.empty());
        tooltip.add(i++, Component.translatable("item.relics.tooltip.on_tool", relics.size(), RelicHelper.getRelicCapacity((ItemStack)(Object)this)).withStyle(ChatFormatting.GRAY));
        for (RelicContents.RelicInstance entry : relics.relics()) {
            int visualStrength = RelicHelper.getTooltipStrength(entry.relicType(), entry.strength());
            Component relicName = RelicHelper.getRelicTypeText(entry.relicType());
            String hasPercent = (entry.relicType().operation() == AttributeModifier.Operation.ADD_VALUE) ? "" : "%";
            Component line = Component.translatable("item.relics.tooltip", visualStrength, relicName, hasPercent).withStyle(ChatFormatting.BLUE);
            tooltip.add(i++, line);
        }
    }

    @Inject(method = "getTooltipLines", at = @At(value = "RETURN"))
    private void addEnchantmentCapacityTooltipWhileAdvanced(Item.TooltipContext tooltipContext, Player player, TooltipFlag tooltipFlag, CallbackInfoReturnable<List<Component>> cir) {
        List<Component> tooltip = cir.getReturnValue();
        ItemStack itemStack = (ItemStack)(Object)this;
        if (tooltipFlag.isAdvanced() && (itemStack.isEnchanted() || itemStack.isEnchantable() || itemStack.getItem() instanceof EnchantedBookItem)) {
            tooltip.add(Component.translatable("item.enchantment_capacity", AArcanaEnchantmentHelper.getEnchantmentUsage(itemStack), AArcanaEnchantmentHelper.getEnchantmentCapacity(itemStack)));
        }
    }

    @Inject(method = "getTooltipLines", at = @At(value = "RETURN"))
    private void addTreasureEnchantmentInfo(Item.TooltipContext tooltipContext, Player player, TooltipFlag tooltipFlag, CallbackInfoReturnable<List<Component>> cir) {
        if (is(Items.ENCHANTED_BOOK)) {
            List<Component> tooltip = cir.getReturnValue();
            ItemEnchantments enchantments = ((ItemStack)(Object) this).get(DataComponents.STORED_ENCHANTMENTS);
            if (enchantments == null || enchantments.isEmpty()) return;
            boolean hasTreasure = false;
            for (Holder<Enchantment> enchantment : enchantments.keySet()) {
                if (enchantment.is(EnchantmentTags.TREASURE) && !enchantment.is(EnchantmentTags.CURSE)) hasTreasure = true;
            }
            if (hasTreasure) {
                tooltip.add(Component.translatable("item.book_contains_treasure_title").withStyle(ChatFormatting.GOLD));
                tooltip.add(Component.translatable("item.book_contains_treasure_body").withStyle(ChatFormatting.GOLD));
            }
        }
    }
}
