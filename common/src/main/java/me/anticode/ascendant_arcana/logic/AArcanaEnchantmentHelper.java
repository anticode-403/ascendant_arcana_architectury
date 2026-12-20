package me.anticode.ascendant_arcana.logic;

import dev.architectury.networking.NetworkManager;
import it.unimi.dsi.fastutil.Pair;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.api.EnchantedArrow;
import me.anticode.ascendant_arcana.init.*;
import me.anticode.ascendant_arcana.networking.JoltTargetsPacket;
import me.anticode.ascendant_arcana.particle.ChainingLightningParticleOption;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.phys.AABB;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

public class AArcanaEnchantmentHelper {
    public static final List<Holder<Enchantment>> ENCHANTMENTS = new ArrayList<>();
    public static final ResourceKey<Enchantment> EMPTY_ENCHANTMENT = ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "empty"));

    private static final Map<LivingEntity, Map<HolderSet<DamageType>, Pair<Integer, Float>>> heartAttackers = new WeakHashMap<>();
    private static final Map<LivingEntity, Map<ResourceLocation, Float>> chargedResources = new WeakHashMap<>();

    public static ItemEnchantments getEnchantments(ItemStack stack) {
        if (stack.is(Items.ENCHANTED_BOOK)) return stack.get(DataComponents.STORED_ENCHANTMENTS);
        else return stack.get(DataComponents.ENCHANTMENTS);
    }

    public static <T> Pair<T, Integer> getItemEffect(ItemStack stack, EquipmentSlot slot, DataComponentType<T> effectGroup) {
        ItemEnchantments enchantments = stack.getEnchantments();
        if (!enchantments.isEmpty()) {
            for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
                Enchantment enchantment = entry.getKey().value();
                T effect = enchantment.effects().get(effectGroup);
                if (effect != null && enchantment.matchingSlot(slot)) return Pair.of(effect, entry.getIntValue());
            }
        }
        return null;
    }

    public static <T> List<T> getItemEffects(ItemStack stack, EquipmentSlot slot, DataComponentType<List<T>> effectGroup) {
        ItemEnchantments enchantments = stack.getEnchantments();
        if (!enchantments.isEmpty()) {
            List<T> effects = new ArrayList<>();
            for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
                Enchantment enchantment = entry.getKey().value();
                if (enchantment.matchingSlot(slot)) effects.addAll(enchantment.getEffects(effectGroup));
            }
            return effects;
        }
        return new ArrayList<>();
    }

    public static <T> List<T> getEffects(LivingEntity livingEntity, DataComponentType<List<T>> effectGroup) {
        List<T> effects = new ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = livingEntity.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            List<T> itemEffects = getItemEffects(stack, slot, effectGroup);
            if (!itemEffects.isEmpty()) effects.addAll(itemEffects);
        }
        return effects;
    }

    public static <T> Pair<T, Integer> getEffect(LivingEntity livingEntity, DataComponentType<T> effectGroup) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = livingEntity.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            Pair<T, Integer> itemEffect = getItemEffect(stack, slot, effectGroup);
            if (itemEffect != null) return itemEffect;
        }
        return null;
    }

    public static float processEffect(ItemStack stack, EquipmentSlot slot, DataComponentType<LevelBasedValue> effectGroup) {
        float total = 0;
        ItemEnchantments enchantments = stack.getEnchantments();
        if (!enchantments.isEmpty()) {
            for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
                Enchantment enchantment = entry.getKey().value();
                LevelBasedValue effect = enchantment.effects().get(effectGroup);
                if (effect != null && enchantment.matchingSlot(slot)) {
                    total += effect.calculate(entry.getIntValue());
                }
            }
        }
        return total;
    }

    public static float processEffect(LivingEntity livingEntity, DataComponentType<LevelBasedValue> effectGroup) {
        float total = 0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = livingEntity.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            total += processEffect(stack, slot, effectGroup);
        }
        return total;
    }

    public static <T> void processEffectType(LivingEntity livingEntity, DataComponentType<List<T>> dataComponentType, ApplyEnchantmentEffect<T, Integer, ItemStack, EquipmentSlot> callback) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = livingEntity.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            processEffectType(stack, slot, dataComponentType, (effect, integer) -> callback.apply(effect, integer, stack, slot));
        }
    }

    public static <T> void processEffectType(ItemStack itemStack, EquipmentSlot slot, DataComponentType<List<T>> dataComponentType, BiConsumer<T, Integer> callback) {
        ItemEnchantments enchantments = itemStack.getEnchantments();
        if (!enchantments.isEmpty()) {
            for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
                Enchantment enchantment = entry.getKey().value();
                if (!enchantment.matchingSlot(slot)) continue;
                int enchantmentLevel = entry.getIntValue();
                for(T conditionalEffect : enchantment.getEffects(dataComponentType)) {
                    callback.accept(conditionalEffect, enchantmentLevel);
                }
            }
        }
    }

    public static boolean testAnvilItems(ItemStack leftStack, ItemStack rightStack) {
        ItemEnchantments rightEnchantments = rightStack.get(DataComponents.ENCHANTMENTS);
        int cost = 0;
        ItemEnchantments leftEnchantments = leftStack.get(DataComponents.ENCHANTMENTS);
        if (rightEnchantments == null) return testEnchantmentCost(leftStack, cost);
        if (leftEnchantments == null) return testEnchantmentCost(leftStack, getEnchantmentUsage(rightStack));
        for (Holder<Enchantment> enchantment : rightEnchantments.keySet()) {
            if (leftStack.getItem() instanceof EnchantedBookItem) {
                if (EnchantmentHelper.isEnchantmentCompatible(leftEnchantments.keySet(), enchantment)) {
                    if (leftEnchantments.keySet().contains(enchantment)) cost += Math.max(0, (leftEnchantments.getLevel(enchantment) * getEnchantmentCost(enchantment)) - (rightEnchantments.getLevel(enchantment) * getEnchantmentCost(enchantment)));
                    else cost += Math.max(0, rightEnchantments.getLevel(enchantment) * getEnchantmentCost(enchantment));
                }
            } else {
                if (enchantment.value().canEnchant(leftStack) && EnchantmentHelper.isEnchantmentCompatible(leftEnchantments.keySet(), enchantment)) {
                    if (leftEnchantments.keySet().contains(enchantment)) cost += Math.max(0, (leftEnchantments.getLevel(enchantment) * getEnchantmentCost(enchantment)) - (rightEnchantments.getLevel(enchantment) * getEnchantmentCost(enchantment)));
                    else cost += Math.max(0, rightEnchantments.getLevel(enchantment) * getEnchantmentCost(enchantment));
                }
            }
        }
        return testEnchantmentCost(leftStack, cost);
    }

    public static int getEnchantmentCost(Holder<Enchantment> enchantment) {
        int baseCost = Math.max(1, (int)Math.round(1 + 1.25 * Math.log(10F/(float)enchantment.value().getWeight()) / Math.log(2)));
        if (enchantment.is(EnchantmentTags.CURSE)) return Mth.ceil((float)baseCost/2F);
        else return baseCost;
    }

    public static int getEnchantmentCost(Holder<Enchantment> enchantment, int level) {
        return getEnchantmentCost(enchantment) * level;
    }

    public static int getEnchantmentUsage(ItemStack stack) {
        if (!stack.isEnchanted() && !(stack.getItem() instanceof EnchantedBookItem)) return 0;
        int cost = 0;
        ItemEnchantments enchantments = getEnchantments(stack);
        if (enchantments == null) return cost;
        for (Object2IntMap.Entry<Holder<Enchantment>> enchantInstance : enchantments.entrySet()) {
            cost += getEnchantmentCost(enchantInstance.getKey()) * enchantInstance.getIntValue();
        }
        return cost;
    }

    public static boolean testEnchantmentCost(ItemStack stack, int extra) {
        return getEnchantmentUsage(stack) + extra <= getEnchantmentCapacity(stack);
    }

    public static boolean testEnchantmentCost(ItemStack stack, Holder<Enchantment> enchantment, int level) {
        return testEnchantmentCost(stack, getEnchantmentCost(enchantment, level));
    }

    public static boolean testEnchantmentCost(ItemStack stack, EnchantmentInstance instance) {
        return testEnchantmentCost(stack, instance.enchantment, instance.level);
    }

    public static int getBaseEnchantmentCapacity(Item item) {
        int base_capacity = 10;
        if (item instanceof ArmorItem armorItem) {
            base_capacity = armorItem.getEnchantmentValue();
        } else if (item instanceof TieredItem toolItem) {
            base_capacity = toolItem.getEnchantmentValue();
        } else if (item.getEnchantmentValue() > base_capacity) {
            base_capacity = item.getEnchantmentValue();
        }
        if (AscendantArcana.config.base_enchantment_capacity_overrides.containsKey(BuiltInRegistries.ITEM.getKey(item).toString())) {
            base_capacity = AscendantArcana.config.base_enchantment_capacity_overrides.get(BuiltInRegistries.ITEM.getKey(item).toString());
        }
        return Mth.floor(base_capacity * AscendantArcana.config.capacity_multiplier);
    }

    public static int getEnchantmentCapacity(ItemStack stack) {
        int bonus_capacity = Mth.floor(RelicHelper.getAllRawBonusesOfType(RelicTypes.ENCHANTMENT_CAPACITY, stack));
        if (stack.has(AArcanaDataComponents.BONUS_ENCHANTMENT_CAPACITY.get())) {
            return stack.get(AArcanaDataComponents.BONUS_ENCHANTMENT_CAPACITY.get()) + bonus_capacity;
        }
        return getBaseEnchantmentCapacity(stack.getItem()) + bonus_capacity;
    }

    public static void setEnchantmentCapacity(ItemStack stack, int value) {
        stack.set(AArcanaDataComponents.BONUS_ENCHANTMENT_CAPACITY.get(), value);
    }

    public static boolean isEnchantmentEnabled(ResourceLocation identifier) {
        if (EMPTY_ENCHANTMENT.location().equals(identifier)) return false;
        AscendantArcana.initializeConfigIfNull();
        if (identifier == null) {
            return true;
        }
        return !AscendantArcana.config.disabled_enchantments.contains(identifier.toString());
    }

    public static boolean isEnchantmentEnabled(Holder<Enchantment> enchantment) {
        if (enchantment.unwrapKey().isPresent()) return isEnchantmentEnabled(enchantment.unwrapKey().get().location());
        else return false;
    }

    public static Holder<Enchantment> getReplacement(Holder<Enchantment> enchantment, ItemStack stack) {
        if (enchantment.unwrapKey().isEmpty()) {
            return null;
        }
        List<Holder<Enchantment>> enchantments = new ArrayList<>();
        for (Holder<Enchantment> entry : ENCHANTMENTS) {
            if (isEnchantmentEnabled(entry)) {
                if (stack.is(Items.BOOK) || stack.is(Items.ENCHANTED_BOOK) || entry.value().canEnchant(stack)) {
                    enchantments.add(entry);
                }
            }
        }
        if (enchantments.isEmpty()) {
            return null;
        }
        int index = (enchantment.unwrapKey().get().location().hashCode() + BuiltInRegistries.ITEM.getKey(stack.getItem()).hashCode()) % enchantments.size();
        if (index < 0) {
            index += enchantments.size();
        }
        return enchantments.get(index);
    }

    public static Holder<Enchantment> getRandomEnchantment(RandomSource random, ItemStack stack) {
        List<Holder<Enchantment>> enchantments = new ArrayList<>();
        for (Holder<Enchantment> enchantment : ENCHANTMENTS) {
            if (!isEnchantmentEnabled(enchantment)) continue;
            if (stack.is(Items.BOOK) || stack.is(Items.ENCHANTED_BOOK) || enchantment.value().canEnchant(stack)) {
                enchantments.add(enchantment);
            }
        }
        if (!enchantments.isEmpty()) {
            return enchantments.get(random.nextInt(enchantments.size()));
        }
        return null;
    }

    public static ItemStack convertEnchantmentsToScrap(ItemEnchantments appliedEnchants) {
        int runningTotal = 0;
        if (appliedEnchants == null || appliedEnchants.isEmpty()) return ItemStack.EMPTY;
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : appliedEnchants.entrySet()) {
            int baseCount = 3;
            if (entry.getKey() != null && !entry.getKey().is(EnchantmentTags.CURSE)) {
                baseCount = Math.max(1, 10 - entry.getKey().value().getWeight());
                if (entry.getKey().is(EnchantmentTags.TREASURE)) baseCount = Mth.ceil(baseCount * 1.5F);
            }
            if (entry.getKey() != null && entry.getKey().is(EnchantmentTags.CURSE)) baseCount = 1;
            runningTotal += baseCount * entry.getValue();
        }

        ItemStack itemStack;
        if (runningTotal > 9) {
            itemStack = new ItemStack(AArcanaItems.ENCHANTED_SCRAP.get());
            runningTotal /= 2;
        }
        else itemStack = new ItemStack(Items.LAPIS_LAZULI);

        itemStack.setCount(runningTotal);
        if (itemStack.getCount() > itemStack.getMaxStackSize()) itemStack.setCount(itemStack.getMaxStackSize());
        return itemStack;
    }

    public static int getCrossbowMaxArrows(ItemStack crossbowStack) {
        if (!(crossbowStack.getItem() instanceof CrossbowItem)) return 0;
        return Mth.floor(AArcanaEnchantmentHelper.processEffect(crossbowStack, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.MAX_PROJECTILE_COUNT.get()));
    }

    public static void applyPpeRelicsAndEnchantments(AbstractArrow abstractArrow, ItemStack itemStack) {
        double damageMultiplier = RelicHelper.applyAllRelicsOfType(RelicTypes.DAMAGE, 1, itemStack);

        damageMultiplier += AArcanaEnchantmentHelper.processEffect(itemStack, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.PROJECTILE_DAMAGE_MULTIPLIER.get());

        int rejuvenatingShotLevel = AArcanaEnchantmentHelper.getItemEffect(itemStack, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.REJUVENATING_SHOT.get()) != null ? 1 : 0;
        int ricochetLevel = Mth.floor(AArcanaEnchantmentHelper.processEffect(itemStack, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.RICOCHET.get()));
        int guidingLevel = AArcanaEnchantmentHelper.getItemEffect(itemStack, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.GUIDING.get()) != null ? 1 : 0;

        abstractArrow.setBaseDamage(abstractArrow.getBaseDamage() * damageMultiplier);

        EnchantedArrow enchantedArrow = (EnchantedArrow) abstractArrow;
        enchantedArrow.ascendant_arcana$setRejuvenatingShotLevel(rejuvenatingShotLevel);
        enchantedArrow.ascendant_arcana$setRicochetLevel(ricochetLevel);
        enchantedArrow.ascendant_arcana$setGuidingLevel(guidingLevel);
    }

    public static void joltTargets(LivingEntity victim, Entity attacker, int chainLength) {
        joltTargets(victim, attacker, null, chainLength);
    }

    public static void joltTargets(LivingEntity victim, Entity attacker, Entity indirectEntity, int chainLength) {
        if (victim.level().isClientSide()) {
            NetworkManager.sendToServer(new JoltTargetsPacket(victim.getId(), attacker.getId(), indirectEntity.getId(), chainLength));
            return;
        }
        ServerLevel serverLevel = (ServerLevel) victim.level();
        Entity lastLink = victim;
        List<Integer> chain = new LinkedList<>();
        List<Entity> chainEntity = new LinkedList<>();
        if (indirectEntity != null) {
            chain.add(indirectEntity.getId());
            chainEntity.add(indirectEntity);
        }
        serverLevel.playSound(null, victim.getX(), victim.getY(), victim.getZ(), AArcanaSoundEvents.LIGHTNING_ZAP.get(), SoundSource.PLAYERS, 0.5F, 1.0F);
        chain.add(victim.getId());
        chainEntity.add(victim);
        if (indirectEntity != null) victim.hurt(AArcanaDamage.source(serverLevel, AArcanaDamage.JOLTED, indirectEntity, attacker), 4);
        else victim.hurt(AArcanaDamage.source(serverLevel, AArcanaDamage.JOLTED, attacker), 4);
        for (int i = 0; i < chainLength; i++) {
            List<Entity> linkTargets = lastLink.level().getEntities(lastLink, AABB.unitCubeFromLowerCorner(lastLink.position().subtract(0.5, 0.5, 0.5)).inflate(3 + chainLength), EntitySelector.LIVING_ENTITY_STILL_ALIVE.and((entity) -> notAllyToEntity(attacker, entity)).and((entity) -> !chainEntity.contains(entity)));
            if (linkTargets.isEmpty()) break;
            Entity nextLink = linkTargets.get(serverLevel.getRandom().nextIntBetweenInclusive(0, linkTargets.size() - 1));
            if (indirectEntity != null) nextLink.hurt(AArcanaDamage.source(serverLevel, AArcanaDamage.JOLTED, indirectEntity, attacker), 4);
            else nextLink.hurt(AArcanaDamage.source(serverLevel, AArcanaDamage.JOLTED, attacker), 4);
            chain.add(nextLink.getId());
            chainEntity.add(nextLink);
            serverLevel.playSound(null, nextLink.getX(), nextLink.getY(), nextLink.getZ(), AArcanaSoundEvents.LIGHTNING_ZAP.get(), SoundSource.PLAYERS, 0.5F, 1.0F);
            lastLink = nextLink;
        }
        if (chain.size() <= 1) return;
        serverLevel.sendParticles(new ChainingLightningParticleOption(chain), victim.getX(), victim.getY(), victim.getZ(), 0, 0, 0, 0, 0);
    }

    public static boolean notAllyToEntity(Entity entity, Entity potentialAlly) {
        if (entity == null) return true;
        if (potentialAlly == entity) return false;
        else if (entity instanceof TraceableEntity traceableEntity && traceableEntity.getOwner() == potentialAlly) return false;
        else if (potentialAlly instanceof TraceableEntity traceableEntity && traceableEntity.getOwner() == entity) return false;
        else if (entity instanceof OwnableEntity ownableEntity && ownableEntity.getOwner() == potentialAlly) return false;
        else if (potentialAlly instanceof OwnableEntity ownableEntity && ownableEntity.getOwner() == entity) return false;
        else return entity.getTeam() == null || entity.getTeam().isAllowFriendlyFire() || entity.getTeam() != potentialAlly.getTeam();
    }

    public static Predicate<ItemStack> getAmmoItems(ItemStack weapon) {
        Pair<Ingredient, Integer> ammo = getItemEffect(weapon, EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.REPLACE_AMMO_TYPE.get());
        if (ammo == null) return ((ProjectileWeaponItem) weapon.getItem()).getAllSupportedProjectiles();
        return ammo.left();
    }

    public static float modifyDamageTaken(LivingEntity livingEntity, DamageSource source, float damage) {
        if (damage <= 0F || livingEntity.level().isClientSide()) return damage;

        if (source.getEntity() instanceof LivingEntity attacker) {
            processEffectType(attacker, AArcanaEnchantmentEffects.BUFF_INDIRECT_DAMAGE.get(), (indirectBuff, level, stack, equipmentSlot) -> {
                heartAttackers.computeIfAbsent(livingEntity, entity -> new HashMap<>()).put(indirectBuff.damageTypes(), Pair.of(livingEntity.tickCount + Mth.floor(indirectBuff.duration().calculate(level)), indirectBuff.amount().calculate(level)));
            });

            if (getEffect(attacker, AArcanaEnchantmentEffects.TURTLE_HEART.get()) != null)
                damage *= 0.75F;
            else if (getEffect(attacker, AArcanaEnchantmentEffects.WITCH_HEART.get()) != null && (source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC)))
                damage *= 1.2F;
            else if (getEffect(attacker, AArcanaEnchantmentEffects.BLADEHEART.get()) != null && (source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypes.PLAYER_ATTACK)))
                damage *= 1.2F;

            if (getEffect(attacker, AArcanaEnchantmentEffects.PINCUSHION.get()) != null) {
                damage *= 0.9F + (0.1F * livingEntity.getArrowCount());
            } else if (livingEntity.getHealth() / livingEntity.getMaxHealth() <= 0.3F) {
                damage *= 1F + processEffect(attacker, AArcanaEnchantmentEffects.STOPPING_POWER.get());
            }
        }

        if (!source.is(DamageTypeTags.BYPASSES_EFFECTS) && damage < 1.1342745E38F) {
            damage *= (float) livingEntity.getAttributeValue(AArcanaAttributes.DAMAGE_TAKEN);

            Map<HolderSet<DamageType>, Pair<Integer, Float>> vulnerabilities = heartAttackers.get(livingEntity);
            if (vulnerabilities != null) {
                vulnerabilities.entrySet().removeIf(entry -> entry.getValue().left() <= livingEntity.tickCount);
                for (Map.Entry<HolderSet<DamageType>, Pair<Integer, Float>> entry : vulnerabilities.entrySet()) {
                    if (entry.getKey().contains(source.typeHolder())) damage *= entry.getValue().right();
                }
                if (vulnerabilities.isEmpty()) heartAttackers.remove(livingEntity);
            }

            if (getEffect(livingEntity, AArcanaEnchantmentEffects.SURROUNDED.get()) != null) {
                if (livingEntity.level().getEntities(livingEntity, AABB.unitCubeFromLowerCorner(livingEntity.position().subtract(0.5, 0.5, 0.5)).inflate(5), EntitySelector.LIVING_ENTITY_STILL_ALIVE.and(EntitySelector.NO_CREATIVE_OR_SPECTATOR).and(entity -> !(entity instanceof OwnableEntity ownableEntity) || ownableEntity.getOwner() != livingEntity)).size() >= 3) {
                    damage *= 0.7F;
                }
            }
        }

        if (!source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS)) {
            double protectionStrength = 0;
            for (ItemStack stack : livingEntity.getArmorSlots()) {
                protectionStrength += RelicHelper.getAllRawBonusesOfType(RelicTypes.PROTECTION, stack);
            }
            damage *= Math.max(0F, 1F - (float) protectionStrength);
        }

        return Math.max(0F, damage);
    }

    public static float getChargedResource(LivingEntity entity, ResourceLocation id, float defaultValue) {
        if (chargedResources.containsKey(entity)) {
            return chargedResources.get(entity).getOrDefault(id, defaultValue);
        }
        return defaultValue;
    }

    public static void setChargedResource(LivingEntity entity, ResourceLocation id, float value) {
        chargedResources.computeIfAbsent(entity, k -> new HashMap<>()).put(id, value);
    }

    public static void clearChargedResource(LivingEntity entity, ResourceLocation id) {
        if (chargedResources.containsKey(entity)) {
            Map<ResourceLocation, Float> resources = chargedResources.get(entity);
            resources.remove(id);
            if (resources.isEmpty()) chargedResources.remove(entity);
        }
    }

    @FunctionalInterface
    public interface ApplyEnchantmentEffect<In1, In2, In3, In4> {
        void apply(In1 in1, In2 in2, In3 in3, In4 in4);
    }
}
