package me.anticode.ascendant_arcana.init;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.entity.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.function.Supplier;

public class AArcanaEntities {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(AscendantArcana.MOD_ID, Registries.ENTITY_TYPE);

    public static final RegistrySupplier<EntityType<BlazeboltEntity>> BLAZEBOLT_ENTITY = register("blazebolt", () -> EntityType.Builder.<BlazeboltEntity>of(BlazeboltEntity::new, MobCategory.MISC).sized(EntityType.ARROW.getWidth(), EntityType.ARROW.getHeight()).build("blazebolt"));
    public static final RegistrySupplier<EntityType<GlacioclasmEntity>> GLACIOCLASM_ENTITY = register("glacioclasm", () -> EntityType.Builder.<GlacioclasmEntity>of(GlacioclasmEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build("glacioclasm"));
    public static final RegistrySupplier<EntityType<LightningTurretEntity>> LIGHTNING_TURRET_ENTITY = register("lightning_turret", () -> EntityType.Builder.<LightningTurretEntity>of(LightningTurretEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build("lightning_turret"));
    public static final RegistrySupplier<EntityType<WhirlpoolEntity>> WHIRLPOOL_ENTITY = register("whirlpool", () -> EntityType.Builder.<WhirlpoolEntity>of(WhirlpoolEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build("whirlpool"));
    public static final RegistrySupplier<EntityType<LensingEntity>> LENSING_ENTITY = register("lensing", () -> EntityType.Builder.<LensingEntity>of(LensingEntity::new, MobCategory.MISC).sized(EntityType.ARROW.getWidth(), EntityType.ARROW.getHeight()).build("lensing"));
    public static final RegistrySupplier<EntityType<CoinEntity>> COIN_ENTITY = register("coin_entity", () -> EntityType.Builder.<CoinEntity>of(CoinEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).build("coin"));
    public static final RegistrySupplier<EntityType<WindshearEntity>> WINDSHEAR_ENTITY = register("windshear_entity", () -> EntityType.Builder.<WindshearEntity>of(WindshearEntity::new, MobCategory.MISC).build("windshear"));

    public static <T extends Entity> RegistrySupplier<EntityType<T>> register(String name, Supplier<EntityType<T>> entityType) {
        return ENTITIES.register(name, entityType);
    }

    public static void initialize() {
        ENTITIES.register();
    }
}
