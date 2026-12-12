package me.anticode.ascendant_arcana.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import it.unimi.dsi.fastutil.Pair;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.enchantment.conditional.ReplaceUseActionConditionalEffect;
import me.anticode.ascendant_arcana.init.AArcanaDataComponents;
import me.anticode.ascendant_arcana.init.AArcanaEnchantmentEffects;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.relics.RelicContents;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Shadow
    public abstract Item getItem();

    @Shadow
    public abstract boolean is(Item item);

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void replaceUseActions(Level level, Player player, InteractionHand interactionHand, CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        ItemStack stack = (ItemStack)(Object)this;
        Pair<ReplaceUseActionConditionalEffect<EnchantmentEntityEffect>, Integer> enchant = AArcanaEnchantmentHelper.getItemEffect(stack, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.REPLACE_USE.get());
        if (enchant == null) return;

        ReplaceUseActionConditionalEffect<EnchantmentEntityEffect> action = enchant.left();
        int enchantLevel = enchant.right();

        if (player.isUsingItem() || player.getCooldowns().isOnCooldown(getItem())) {
            cir.setReturnValue(InteractionResultHolder.fail(stack));
            return;
        }

        if (action.useDuration().calculate(enchantLevel) > 0) {
            player.startUsingItem(interactionHand);
            cir.setReturnValue(InteractionResultHolder.consume(stack));
        } else {
            cir.setReturnValue(InteractionResultHolder.sidedSuccess(stack, level.isClientSide()));
        }
        if (!level.isClientSide()) {
            for (EnchantmentEntityEffect effect : action.startUsing()) {
                effect.apply((ServerLevel) level, enchantLevel, new EnchantedItemInUse(stack, EquipmentSlot.MAINHAND, player), player, player.position());
            }
        }
    }

    @Inject(method = "getUseDuration", at = @At("HEAD"), cancellable = true)
    private void replaceUseDuration(LivingEntity livingEntity, CallbackInfoReturnable<Integer> cir) {
        ItemStack stack = (ItemStack)(Object)this;
        Pair<ReplaceUseActionConditionalEffect<EnchantmentEntityEffect>, Integer> enchant = AArcanaEnchantmentHelper.getItemEffect(stack, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.REPLACE_USE.get());
        if (enchant == null) return;
        cir.setReturnValue(Math.clamp(Mth.floor(enchant.left().useDuration().calculate(enchant.right())), 0, 72000));
    }

    @Inject(method = "onUseTick", at = @At("HEAD"), cancellable = true)
    private void replaceUseTick(Level level, LivingEntity livingEntity, int i, CallbackInfo ci) {
        ItemStack stack = (ItemStack)(Object)this;
        Pair<ReplaceUseActionConditionalEffect<EnchantmentEntityEffect>, Integer> enchant = AArcanaEnchantmentHelper.getItemEffect(stack, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.REPLACE_USE.get());
        if (enchant == null) return;
        if (!ci.isCancelled()) ci.cancel();
        if (!level.isClientSide()) {
            for (EnchantmentEntityEffect effect : enchant.left().useTick()) {
                effect.apply((ServerLevel) level, enchant.right(), new EnchantedItemInUse(stack, EquipmentSlot.MAINHAND, livingEntity), livingEntity, livingEntity.position());
            }
        }
    }

    @Inject(method = "releaseUsing", at = @At("HEAD"), cancellable = true)
    private void replaceReleaseUsing(Level level, LivingEntity livingEntity, int i, CallbackInfo ci) {
        ItemStack stack = (ItemStack)(Object)this;
        Pair<ReplaceUseActionConditionalEffect<EnchantmentEntityEffect>, Integer> enchant = AArcanaEnchantmentHelper.getItemEffect(stack, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.REPLACE_USE.get());
        if (enchant == null) return;
        if (!ci.isCancelled()) ci.cancel();
        if (!level.isClientSide()) {
            for (EnchantmentEntityEffect effect : enchant.left().releaseUsing()) {
                effect.apply((ServerLevel) level, enchant.right(), new EnchantedItemInUse(stack, EquipmentSlot.MAINHAND, livingEntity), livingEntity, livingEntity.position());
            }
        }
    }

    @Inject(method = "finishUsingItem", at = @At("HEAD"), cancellable = true)
    private void replaceFinishUsing(Level level, LivingEntity livingEntity, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack stack = (ItemStack)(Object)this;
        Pair<ReplaceUseActionConditionalEffect<EnchantmentEntityEffect>, Integer> enchant = AArcanaEnchantmentHelper.getItemEffect(stack, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.REPLACE_USE.get());
        if (enchant == null) return;
        if (!cir.isCancelled()) cir.setReturnValue(stack);
        if (!level.isClientSide()) {
            for (EnchantmentEntityEffect effect : enchant.left().finishUsing()) {
                effect.apply((ServerLevel) level, enchant.right(), new EnchantedItemInUse(stack, EquipmentSlot.MAINHAND, livingEntity), livingEntity, livingEntity.position());
            }
        }
    }

    @Inject(method = "useOnRelease", at = @At("HEAD"), cancellable = true)
    private void replaceUseOnRelease(CallbackInfoReturnable<Boolean> cir) {
        if (AArcanaEnchantmentHelper.getItemEffect((ItemStack)(Object)this, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.REPLACE_USE.get()) != null) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getUseAnimation", at = @At("HEAD"), cancellable = true)
    private void replaceUseAnimation(CallbackInfoReturnable<UseAnim> cir) {
        ItemStack stack = (ItemStack)(Object)this;
        Pair<ReplaceUseActionConditionalEffect<EnchantmentEntityEffect>, Integer> enchant = AArcanaEnchantmentHelper.getItemEffect(stack, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.REPLACE_USE.get());
        if (enchant == null) return;
        ReplaceUseActionConditionalEffect<EnchantmentEntityEffect> action = enchant.left();
        if (action.useAnim().isEmpty()) cir.setReturnValue(UseAnim.NONE);
        else if (action.useAnim().get().getNamespace().equals("minecraft")) {
            try {
                cir.setReturnValue(UseAnim.valueOf(action.useAnim().get().getPath().toUpperCase()));
            } catch (IllegalArgumentException e) {
                cir.setReturnValue(UseAnim.NONE);
            }
        } else cir.setReturnValue(UseAnim.NONE);
    }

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
        return Mth.floor(RelicHelper.applyAllRelicsOfType(RelicTypes.DURABILITY, maxDamage, (ItemStack)(Object)this));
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
