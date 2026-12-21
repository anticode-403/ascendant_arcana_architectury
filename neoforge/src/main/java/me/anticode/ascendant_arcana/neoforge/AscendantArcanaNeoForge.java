package me.anticode.ascendant_arcana.neoforge;

import dev.architectury.networking.NetworkManager;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.client.AscendantArcanaClient;
import me.anticode.ascendant_arcana.client.config.AArcanaConfigScreen;
import me.anticode.ascendant_arcana.client.model.entity.GlacioclasmModel;
import me.anticode.ascendant_arcana.client.model.entity.LightningTurretModel;
import me.anticode.ascendant_arcana.client.model.entity.WhirlpoolModel;
import me.anticode.ascendant_arcana.client.particle.AnimatedEntityParticle;
import me.anticode.ascendant_arcana.client.particle.ChainingLightningParticle;
import me.anticode.ascendant_arcana.client.particle.JoltedParticle;
import me.anticode.ascendant_arcana.client.render.entity.*;
import me.anticode.ascendant_arcana.client.screen.AArcanaEnchantingScreen;
import me.anticode.ascendant_arcana.init.*;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.relics.RelicRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.blockentity.EnchantTableRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

@Mod(AscendantArcana.MOD_ID)
public final class AscendantArcanaNeoForge {
    public AscendantArcanaNeoForge(ModContainer modContainer) {
        // Run our common setup.
        AArcanaAttributes.initialize();

        AscendantArcana.initialize();
    }

    @EventBusSubscriber(modid = AscendantArcana.MOD_ID)
    public static class AscendantArcanaModEvents {
        @SubscribeEvent
        public static void existingEntityAttributes(EntityAttributeModificationEvent event) {
            for (EntityType<? extends LivingEntity> entityType : event.getTypes()) {
                event.add(entityType, AArcanaAttributes.DRAW_SPEED);
                event.add(entityType, AArcanaAttributes.DAMAGE_TAKEN);
            }
        }

        @SubscribeEvent
        public static void addPackFinders(AddPackFindersEvent event) {
            if (event.getPackType() != PackType.CLIENT_RESOURCES) return;
            Path packPath = ModList.get().getModFileById(AscendantArcana.MOD_ID).getFile().findResource("resourcepacks", "ascendant_arcana_classic");
            event.addRepositorySource(consumer -> consumer.accept(Pack.readMetaAndCreate(
                    new PackLocationInfo("builtin/ascendant_arcana_classic", Component.translatable("pack.ascendant_arcana.ascendant_arcana_classic"), PackSource.FEATURE, Optional.empty()),
                    new PathPackResources.PathResourcesSupplier(packPath),
                    PackType.CLIENT_RESOURCES,
                    new PackSelectionConfig(false, Pack.Position.BOTTOM, false)
            )));
        }

        @SubscribeEvent
        public static void replaceAmmo(LivingGetProjectileEvent event) {
            ItemStack weaponStack = event.getProjectileWeaponItemStack();
            Predicate<ItemStack> predicate = AArcanaEnchantmentHelper.getAmmoItems(weaponStack);
            if (predicate == ((ProjectileWeaponItem)weaponStack.getItem()).getAllSupportedProjectiles(weaponStack)) return;
            else if (predicate instanceof Ingredient ingredient) {
                ItemStack replacement = ItemStack.EMPTY;
                if (event.getEntity() instanceof Player player) {
                    ItemStack itemstack = ProjectileWeaponItem.getHeldProjectile(player, predicate);
                    if (!itemstack.isEmpty()) {
                        replacement = itemstack;
                    } else {
                        for(int i = 0; i < player.getInventory().getContainerSize(); ++i) {
                            ItemStack itemStack2 = player.getInventory().getItem(i);
                            if (predicate.test(itemStack2)) {
                                replacement = itemStack2;
                            }
                        }

                        if (replacement == ItemStack.EMPTY) replacement = player.getAbilities().instabuild ? ingredient.getItems()[0] : ItemStack.EMPTY;
                    }
                } else {
                    ItemStack itemstack = ProjectileWeaponItem.getHeldProjectile(event.getEntity(), predicate);
                    if (itemstack != ItemStack.EMPTY) replacement = itemstack;
                    else {
                        replacement = ingredient.getItems()[0];
                    }
                }
                event.setProjectileItemStack(replacement);
            }
        }

        @SubscribeEvent
        public static void modifyDamageTaken(LivingDamageEvent.Pre event) {
            event.setNewDamage(AArcanaEnchantmentHelper.modifyDamageTaken(event.getEntity(), event.getSource(), event.getNewDamage()));
        }

        @SubscribeEvent
        public static void modifyMiningSpeed(PlayerEvent.BreakSpeed event) {
            event.setNewSpeed(RelicHelper.modifyMiningSpeed(event.getEntity().getMainHandItem(), event.getNewSpeed()));
        }
    }

    @EventBusSubscriber(modid = AscendantArcana.MOD_ID)
    public static class AscendantArcanaForgeEvents {
        @SubscribeEvent
        public static void lootLoad(LootTableLoadEvent event) {
            ResourceLocation resourceLocation = event.getName();
            LootTable lootTable = event.getTable();

            LootPoolSingletonContainer.Builder<?> entry = AArcanaLootInjector.createSpecialRelicEntry(resourceLocation);

            if (entry != null) {
                AArcanaLootInjector.injectSpecialRelic(lootTable, entry);
            }

            if (AArcanaLootInjector.shouldModify(resourceLocation)) {
                for (LootPool.Builder pool : AArcanaLootInjector.buildInjectedPools(resourceLocation, lootTable)) {
                    lootTable.addPool(pool.build());
                }
            }
        }

        @SubscribeEvent
        public static void serverStarting(ServerStartingEvent event) {
            RelicRegistry.loadRelics(event.getServer().getResourceManager());
        }

        @SubscribeEvent
        public static void datapackSync(OnDatapackSyncEvent event) {
            if (event.getPlayer() == null) return;
            NetworkManager.sendToPlayer(event.getPlayer(), RelicRegistry.toNetwork());
        }
    }

    @EventBusSubscriber(modid = AscendantArcana.MOD_ID, value = Dist.CLIENT)
    @Mod(value = AscendantArcana.MOD_ID, dist = Dist.CLIENT)
    public static class AscendantArcanaNeoForgeClient {
        public AscendantArcanaNeoForgeClient(ModContainer modContainer) {
            modContainer.registerExtensionPoint(IConfigScreenFactory.class, (container, parent) -> AArcanaConfigScreen.create(parent));
        }

        @SubscribeEvent
        public static void onClientSetup(final FMLClientSetupEvent event) {
            AscendantArcanaClient.initialize();

            if (ModList.get().isLoaded("appleskin")) {
                NeoForge.EVENT_BUS.register(new AArcanaAppleskinHandler());
            }
        }

        @SubscribeEvent
        public static void registerScreens(RegisterMenuScreensEvent event) {
            event.register(AArcanaMenus.ENCHANTING.get(), AArcanaEnchantingScreen::new);
        }

        @SubscribeEvent
        public static void registerParticles(RegisterParticleProvidersEvent event) {
            event.registerSpecial(AArcanaParticles.CHAINING_LIGHTNING.get(), new ChainingLightningParticle.Provider());
            event.registerSpriteSet(AArcanaParticles.JOLTED.get(), JoltedParticle.Provider::new);
            event.registerSpriteSet(AArcanaParticles.SHATTER.get(), sprite -> new AnimatedEntityParticle.Provider(sprite, 0.1, 0.9, 6, 3));
            event.registerSpriteSet(AArcanaParticles.BONDS.get(), sprite -> new AnimatedEntityParticle.Provider(sprite, 0, 0.4, 10, 2));
            event.registerSpecial(AArcanaParticles.SUNDERED.get(), ((particleOptions, clientLevel, d, e, f, g, h, i) -> null));
            event.registerSpecial(AArcanaParticles.MEGANEURA.get(), ((particleOptions, clientLevel, d, e, f, g, h, i) -> null));
        }

        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(AArcanaBlocks.COPPER_ENCHANTING_TABLE_BLOCK_ENTITY.get(), EnchantTableRenderer::new);
            event.registerEntityRenderer(AArcanaEntities.BLAZEBOLT_ENTITY.get(), BlazeboltEntityRenderer::new);
            event.registerEntityRenderer(AArcanaEntities.WHIRLPOOL_ENTITY.get(), WhirlpoolEntityRenderer::new);
            event.registerEntityRenderer(AArcanaEntities.LIGHTNING_TURRET_ENTITY.get(), LightningTurretEntityRenderer::new);
            event.registerEntityRenderer(AArcanaEntities.GLACIOCLASM_ENTITY.get(), GlacioclasmEntityRenderer::new);
            event.registerEntityRenderer(AArcanaEntities.LENSING_ENTITY.get(), LensingEntityRenderer::new);
            event.registerEntityRenderer(AArcanaEntities.COIN_ENTITY.get(), CoinEntityRenderer::new);
            event.registerEntityRenderer(AArcanaEntities.WINDSHEAR_ENTITY.get(), WindshearEntityRenderer::new);
        }

        @SubscribeEvent
        public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(WhirlpoolModel.LAYER_LOCATION, WhirlpoolModel::createBodyLayer);
            event.registerLayerDefinition(LightningTurretModel.LAYER_LOCATION, LightningTurretModel::createBodyLayer);
            event.registerLayerDefinition(GlacioclasmModel.LAYER_LOCATION, GlacioclasmModel::createBodyLayer);
        }

        @SubscribeEvent
        public static void lowerHealthBar(RenderGuiLayerEvent.Pre event) {
            List<ResourceLocation> layersToMove = List.of(
                    VanillaGuiLayers.PLAYER_HEALTH,
                    VanillaGuiLayers.AIR_LEVEL,
                    VanillaGuiLayers.FOOD_LEVEL,
                    VanillaGuiLayers.ARMOR_LEVEL
            );
            if (layersToMove.contains(event.getName())) {
                if (!AscendantArcana.config.disable_xp || !AscendantArcana.clientConfig.hide_xp_bar || (Minecraft.getInstance().player != null && Minecraft.getInstance().player.jumpableVehicle() != null)) return;
                GuiGraphics graphics = event.getGuiGraphics();
                event.setCanceled(true);
                graphics.pose().pushPose();
                graphics.pose().translate(0, 6, 0);
                event.getLayer().render(graphics, event.getPartialTick());
                graphics.pose().popPose();
            }
        }
    }
}
