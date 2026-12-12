package me.anticode.ascendant_arcana.client.render.anim;

import it.unimi.dsi.fastutil.Pair;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.enchantment.conditional.ReplaceUseActionConditionalEffect;
import me.anticode.ascendant_arcana.init.AArcanaEnchantmentEffects;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class AArcanaUseAnimations {
    private static final Map<ResourceLocation, CustomUseAnim> ANIMATIONS = new HashMap<>();

    public static void register(ResourceLocation id, CustomUseAnim animation) {
        ANIMATIONS.put(id, animation);
    }

    @Nullable
    public static CustomUseAnim get(ResourceLocation id) {
        return ANIMATIONS.get(id);
    }

    @Nullable
    public static CustomUseAnim get(ItemStack stack) {
        var ref = new Object() {
            Optional<CustomUseAnim> returnValue = Optional.empty();
        };
        Pair<ReplaceUseActionConditionalEffect<EnchantmentEntityEffect>, Integer> action = AArcanaEnchantmentHelper.getItemEffect(stack, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.REPLACE_USE.get());
        if (action == null) return null;
        ref.returnValue = action.left().useAnim().map(AArcanaUseAnimations::get);
        return ref.returnValue.orElse(null);
    }

    @Nullable
    public static CustomUseAnim get(LivingEntity entity) {
        if (!entity.isUsingItem()) return null;

        return get(entity.getUseItem());
    }

    public static void initialize() {
        register(ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "heavy_attack"), new HeavyAttackUseAnim());
    }
}
