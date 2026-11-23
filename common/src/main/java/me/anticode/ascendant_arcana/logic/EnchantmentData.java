package me.anticode.ascendant_arcana.logic;

import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;

public record EnchantmentData(Holder<Enchantment> enchantment, int capacityCost, int bookshelfCost) {
}