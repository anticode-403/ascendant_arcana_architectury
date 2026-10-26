package me.anticode.ascendant_arcana.logic;

import me.anticode.ascendant_arcana.api.EnchantedArrow;
import me.anticode.ascendant_arcana.init.AArcanaEnchantmentEffects;
import me.anticode.ascendant_arcana.init.AArcanaEnchantments;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class ItemHelper {
    public static void forEachEnchantment(Consumer consumer, ItemStack stack, boolean allowEmpty)
    {
        if(!stack.isEmpty() || allowEmpty)
        {
            ListTag listTag = stack.getEnchantmentTags();

            for(int i = 0; i < listTag.size(); ++i)
            {
                String string = listTag.getCompound(i).getString("id");
                int j = listTag.getCompound(i).getInt("lvl");
                BuiltInRegistries.ENCHANTMENT.getOptional(ResourceLocation.tryParse(string)).ifPresent((enchantment)->
                        consumer.accept(enchantment, stack, j));
            }
        }
    }

    public static int getCrossbowMaxArrows(ItemStack crossbowStack) {
        if (!(crossbowStack.getItem() instanceof CrossbowItem)) return 0;
        return Mth.floor(AArcanaEnchantmentHelper.processEffect(crossbowStack, AArcanaEnchantmentEffects.MAX_PROJECTILE_COUNT.get()));
    }

    public static void applyPpeRelicsAndEnchantments(AbstractArrow abstractArrow, ItemStack itemStack) {
        double damageMultiplier = RelicHelper.applyAllRelicsOfType(RelicTypes.DAMAGE, 1, itemStack.getTag());

        damageMultiplier += AArcanaEnchantmentHelper.processEffect(itemStack, AArcanaEnchantmentEffects.PROJECTILE_DAMAGE_MULTIPLIER.get());

        int rejuvenatingShotLevel = AArcanaEnchantmentHelper.getItemEffect(itemStack, AArcanaEnchantmentEffects.REJUVENATING_SHOT.get()) != null ? 1 : 0;
        int ricochetLevel = Mth.floor(AArcanaEnchantmentHelper.processEffect(itemStack, AArcanaEnchantmentEffects.RICOCHET.get()));
        int miasmaLevel = enchantments.getOrDefault(AArcanaEnchantments.MIASMA.get(), 0);
        int guidingLevel = AArcanaEnchantmentHelper.getItemEffect(itemStack, AArcanaEnchantmentEffects.GUIDING.get()) != null ? 1 : 0;

        abstractArrow.setBaseDamage(abstractArrow.getBaseDamage() * damageMultiplier);

        EnchantedArrow enchantedArrow = (EnchantedArrow) abstractArrow;
        enchantedArrow.ascendant_arcana$setRejuvenatingShotLevel(rejuvenatingShotLevel);
        enchantedArrow.ascendant_arcana$setRicochetLevel(ricochetLevel);
        enchantedArrow.ascendant_arcana$setMiasmaLevel(miasmaLevel);
        enchantedArrow.ascendant_arcana$setGuidingLevel(guidingLevel);
    }

    public static List<AttributeModifier> multiplyAttributeList(List<AttributeModifier> attributes, double multiplier) {
        List<AttributeModifier> newModifiers = new LinkedList<>();
        for (AttributeModifier mod : attributes) {
            double newValue = mod.amount() * (1 + multiplier);
            AttributeModifier newMod = new AttributeModifier(mod.id(), newValue, mod.operation());
            newModifiers.add(newMod);
        }
        return newModifiers;
    }

    @FunctionalInterface
    public interface Consumer
    {
        void accept(Enchantment enchantment, ItemStack stack, int level);
    }
}