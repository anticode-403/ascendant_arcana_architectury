package me.anticode.ascendant_arcana;

import dev.architectury.event.events.common.LootEvent;
import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import dev.architectury.utils.Env;
import me.anticode.ascendant_arcana.api.AArcanaPlayer;
import me.anticode.ascendant_arcana.config.ServerConfig;
import me.anticode.ascendant_arcana.config.ServerConfigWrapper;
import me.anticode.ascendant_arcana.init.*;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.loot.PopulateRelicLootFunction;
import me.anticode.ascendant_arcana.networking.*;
import me.anticode.ascendant_arcana.recipe.EnchantmentRecipe;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import me.anticode.ascendant_arcana.screenhandler.AArcanaEnchantingMenu;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.serializer.JanksonConfigSerializer;
import me.shedaniel.autoconfig.serializer.PartitioningSerializer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AscendantArcana {
    public static final String MOD_ID = "ascendant_arcana";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static ServerConfig config;

    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(MOD_ID, Registries.CREATIVE_MODE_TAB);
    public static final RegistrySupplier<CreativeModeTab> ASCENDANT_ARCANA_TAB = TABS.register("ascendant_arcana", () -> CreativeTabRegistry.create(
            Component.translatable("category.ascendant_arcana"),
            () -> new ItemStack(AArcanaBlocks.COPPER_ENCHANTING_TABLE.get())
    ));

    public static void initialize() {
        initializeConfigIfNull();

        AArcanaEvents.initialize();
        AArcanaBlocks.initialize();
        AArcanaItems.initialize();
        AArcanaTags.initialize();
        AArcanaRecipes.initialize();
        AArcanaDataComponents.initialize();
        AArcanaMobEffects.initialize();
        AArcanaEnchantmentEffects.initialize();
        AArcanaMenus.initialize();
        AArcanaLootFunctionTypes.initialize();
        AArcanaFeatures.initialize();
        AArcanaEntities.initialize();
        AArcanaSoundEvents.initialize();
        AArcanaParticles.initialize();
        TABS.register();

        if (Platform.getEnvironment() == Env.SERVER) {
            NetworkManager.registerS2CPayloadType(EnchantingScreenSync.TYPE, EnchantingScreenSync.CODEC);
            NetworkManager.registerS2CPayloadType(TridentSync.TYPE, TridentSync.CODEC);
            NetworkManager.registerS2CPayloadType(AddParticlesPacket.TYPE, AddParticlesPacket.CODEC);
            NetworkManager.registerS2CPayloadType(ClientboundShieldBashPacket.TYPE, ClientboundShieldBashPacket.CODEC);
            NetworkManager.registerS2CPayloadType(RelicRegistrySync.TYPE, RelicRegistrySync.CODEC);
            NetworkManager.registerS2CPayloadType(ChargingSync.TYPE, ChargingSync.CODEC);
            NetworkManager.registerS2CPayloadType(ClientboundWhirlwindSync.TYPE, ClientboundWhirlwindSync.CODEC);
        }

        NetworkManager.registerReceiver(NetworkManager.Side.C2S, EnchantingScreenRemoveRecipe.TYPE, EnchantingScreenRemoveRecipe.CODEC, (packet, packetContext) -> {
            Player player = packetContext.getPlayer();
            if (player.containerMenu.containerId != packet.syncId()) return;
            AArcanaEnchantingMenu menu = (AArcanaEnchantingMenu) player.containerMenu;
            menu.recipeHolder = null;
            menu.dumpContents(true);
        });

        NetworkManager.registerReceiver(NetworkManager.Side.C2S, EnchantingScreenSendRecipe.TYPE, EnchantingScreenSendRecipe.CODEC, (packet, packetContext) -> {
            Player player = packetContext.getPlayer();
            if (player.containerMenu.containerId != packet.syncId()) return;
            AArcanaEnchantingMenu screenHandler = (AArcanaEnchantingMenu) player.containerMenu;
            screenHandler.recipeHolder = (RecipeHolder<EnchantmentRecipe>) player.level().getRecipeManager().byKey(packet.recipe()).get();
        });

        NetworkManager.registerReceiver(NetworkManager.Side.C2S, ServerboundShieldBashPacket.TYPE, ServerboundShieldBashPacket.CODEC, (packet, packetContext) -> {
            Player player = packetContext.getPlayer();
            if (!player.isUsingItem()) return;
            AArcanaPlayer aPlayer = (AArcanaPlayer) player;
            aPlayer.ascendant_arcana$setShieldBashStatus(packet.status());
            ServerLevel serverLevel = (ServerLevel) packetContext.getPlayer().level();
            NetworkManager.sendToPlayers(serverLevel.players(), new ClientboundShieldBashPacket(player.getUUID(), packet.status()));
        });

        NetworkManager.registerReceiver(NetworkManager.Side.C2S, ServerboundWhirlwindSync.TYPE, ServerboundWhirlwindSync.CODEC, (packet, packetContext) -> {
            Player player = packetContext.getPlayer();
            if (player == null) return;
            ServerLevel serverLevel = (ServerLevel) player.level();
            NetworkManager.sendToPlayers(serverLevel.players(), new ClientboundWhirlwindSync(player.getUUID(), packet.charging(), packet.whirlwinding()));
        });

        NetworkManager.registerReceiver(NetworkManager.Side.C2S, JoltTargetsPacket.TYPE, JoltTargetsPacket.CODEC, (packet, packetContext) -> {
            ServerLevel serverLevel = (ServerLevel) packetContext.getPlayer().level();
            LivingEntity livingEntity = (LivingEntity) serverLevel.getEntity(packet.victim());
            Entity attacker = serverLevel.getEntity(packet.attacker());
            Entity indirectEntity = serverLevel.getEntity(packet.indirectEntity());
            AArcanaEnchantmentHelper.joltTargets(livingEntity, attacker, indirectEntity, packet.chainLength());
        });

//        LootEvent.MODIFY_LOOT_TABLE.register((dataManager, identifier, context, builtin) -> {
//            if (builtin && (config.add_boss_drops || config.add_relics_to_entities)) {
//                if (identifier.equals(ResourceLocation.tryBuild("minecraft", "entities/warden"))) {
//                    if (config.add_boss_drops) {
//                        LootPool.Builder heartPool = LootPool.lootPool().add(LootItem.lootTableItem(AArcanaItems.WARDEN_HEART.get()));
//                        context.addPool(heartPool.build());
//                    }
//                    if (config.add_relics_to_entities) {
//                        LootPool.Builder relicPool = LootPool.lootPool().add(LootItem.lootTableItem(AArcanaItems.RELIC.get()).apply(PopulateRelicLootFunction.builder(ConstantValue.exactly(5), new ResourceLocation[]{RelicTypes.DAMAGE,RelicTypes.PROTECTION,RelicTypes.ENCHANTMENT_CAPACITY})));
//                        context.addPool(relicPool.build());
//                    }
//                }
//                else if (config.add_relics_to_entities) {
//                    if (identifier.equals(ResourceLocation.tryBuild("minecraft", "entities/witch"))) {
//                        LootPool.Builder poolBuilder = LootPool.lootPool().add(LootItem.lootTableItem(AArcanaItems.RELIC.get()).apply(PopulateRelicLootFunction.builder(UniformGenerator.between(2, 4), new ResourceLocation[]{RelicTypes.ENCHANTMENT_CAPACITY})).setWeight(1)).add(EmptyLootItem.emptyItem().setWeight(19));
//                        context.addPool(poolBuilder.build());
//                    }
//                    else if (identifier.equals(ResourceLocation.tryBuild("minecraft", "entities/wither"))) {
//                        LootPool.Builder relicPool = LootPool.lootPool().add(LootItem.lootTableItem(AArcanaItems.RELIC.get()).apply(PopulateRelicLootFunction.builder(ConstantValue.exactly(5), new ResourceLocation[]{RelicTypes.DURABILITY,RelicTypes.PROTECTION,RelicTypes.HASTE})));
//                        context.addPool(relicPool.build());
//                    }
//                    else if (identifier.equals(ResourceLocation.tryBuild("minecraft", "entities/ender_dragon"))) {
//                        LootPool.Builder relicPool = LootPool.lootPool().add(LootItem.lootTableItem(AArcanaItems.RELIC.get()).apply(PopulateRelicLootFunction.builder(ConstantValue.exactly(5), new ResourceLocation[]{RelicTypes.PROTECTION,RelicTypes.HASTE})));
//                        context.addPool(relicPool.build());
//                    }
//                    else if (identifier.equals(ResourceLocation.tryBuild("minecraft", "entities/wither_skeleton"))) {
//                        LootPool.Builder poolBuilder = LootPool.lootPool().add(LootItem.lootTableItem(AArcanaItems.RELIC.get()).apply(PopulateRelicLootFunction.builder(UniformGenerator.between(2, 4), new ResourceLocation[]{RelicTypes.DAMAGE})).setWeight(1)).add(EmptyLootItem.emptyItem().setWeight(19));
//                        context.addPool(poolBuilder.build());
//                    }
//                    else if (identifier.equals(ResourceLocation.tryBuild("minecraft", "entities/evoker"))) {
//                        LootPool.Builder poolBuilder = LootPool.lootPool().add(LootItem.lootTableItem(AArcanaItems.RELIC.get()).apply(PopulateRelicLootFunction.builder(UniformGenerator.between(2, 4), new ResourceLocation[]{RelicTypes.ENCHANTMENT_CAPACITY})).setWeight(1)).add(EmptyLootItem.emptyItem().setWeight(19));
//                        context.addPool(poolBuilder.build());
//                    }
//                }
//            }
//        });
    }

    public static void initializeConfigIfNull() {
        if (config != null) return;
        AutoConfig.register(ServerConfigWrapper.class, PartitioningSerializer.wrap(JanksonConfigSerializer::new));
        config = AutoConfig.getConfigHolder(ServerConfigWrapper.class).getConfig().server;
    }
}
