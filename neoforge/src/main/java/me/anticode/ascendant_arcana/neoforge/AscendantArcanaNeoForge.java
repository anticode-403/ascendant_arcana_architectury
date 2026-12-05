package me.anticode.ascendant_arcana.neoforge;

import dev.architectury.networking.NetworkManager;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.client.AscendantArcanaClient;
import me.anticode.ascendant_arcana.client.model.entity.GlacioclasmModel;
import me.anticode.ascendant_arcana.client.model.entity.LightningTurretModel;
import me.anticode.ascendant_arcana.client.model.entity.WhirlpoolModel;
import me.anticode.ascendant_arcana.client.particle.AnimatedEntityParticle;
import me.anticode.ascendant_arcana.client.particle.ChainingLightningParticle;
import me.anticode.ascendant_arcana.client.particle.JoltedParticle;
import me.anticode.ascendant_arcana.client.render.entity.BlazeboltEntityRenderer;
import me.anticode.ascendant_arcana.client.render.entity.GlacioclasmEntityRenderer;
import me.anticode.ascendant_arcana.client.render.entity.LightningTurretEntityRenderer;
import me.anticode.ascendant_arcana.client.render.entity.WhirlpoolEntityRenderer;
import me.anticode.ascendant_arcana.client.screen.AArcanaEnchantingScreen;
import me.anticode.ascendant_arcana.init.*;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.relics.RelicRegistry;
import me.anticode.ascendant_arcana.relics.RelicTypes;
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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

@Mod(AscendantArcana.MOD_ID)
public final class AscendantArcanaNeoForge {
    public AscendantArcanaNeoForge() {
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
            if (event.getSource().is(DamageTypeTags.BYPASSES_ENCHANTMENTS)) return;
            double protectionStrength = 0F;
            LivingEntity livingEntity = event.getEntity();
            for (ItemStack stack : livingEntity.getArmorSlots()) {
                protectionStrength += RelicHelper.getAllRawBonusesOfType(RelicTypes.PROTECTION, stack);
            }
            float multiplier = 1F - (float) protectionStrength;
            event.setNewDamage(event.getOriginalDamage() * multiplier);
        }
    }

    @EventBusSubscriber(modid = AscendantArcana.MOD_ID)
    public static class AscendantArcanaForgeEvents {
//        @SubscribeEvent
//        public static void lootLoad(LootTableLoadEvent event) {
//            ResourceLocation identifier = event.getName();
//            LootTable lootTable = event.getTable();
//            List<LootPool> lootPoolList = new ArrayList<>(((LootTableAccess)lootTable).ascendant_arcana$getLootPools());
//            if (identifier.getPath().contains("chests") && (AscendantArcana.config.add_relics_to_chests || AscendantArcana.config.add_restorine_to_chests)) {
//                for (LootPool lootPool : lootPoolList) {
//                    LootPool.Builder poolBuilder = LootPool.lootPool();
//                    LootPoolEntryContainer[] entries = ((LootPoolAccess)lootPool).getEntries();
//                    int totalWeight = 0;
//                    int addedWeights = 0;
//                    for (LootPoolEntryContainer entry : entries) {
//                        if (entry instanceof LootItem lootItem) {
//                            Item item = ((ItemEntryAccess)lootItem).ascendantArcana$getItem();
//                            if (item == Items.BOOK && AscendantArcana.config.add_relics_to_chests) {
//                                boolean enchanted = false;
//                                boolean bonus = false;
//                                for (LootItemFunction function : ((LeafEntryAccess) entry).ascendantArcana$getFunctions()) {
//                                    if (function instanceof EnchantRandomlyFunction || function instanceof EnchantWithLevelsFunction) {
//                                        enchanted = true;
//                                        if (function instanceof EnchantRandomlyFunction) bonus = true;
//                                        break;
//                                    }
//                                }
//                                if (!enchanted) continue;
//                                LootPoolSingletonContainer.Builder<?> entryBuilder = LootItem.lootTableItem(AArcanaItems.RELIC.get());
//                                entryBuilder.setWeight(((LeafEntryAccess) entry).ascendantArcana$getWeight());
//                                addedWeights += ((LeafEntryAccess) entry).ascendantArcana$getWeight();
//                                entryBuilder.setQuality(((LeafEntryAccess) entry).ascendantArcana$getQuality());
//                                entryBuilder.apply(PopulateRelicLootFunction.builder(UniformGenerator.between(1, !bonus ? 3 : 4), new ResourceLocation[]{RelicTypes.DAMAGE, RelicTypes.DURABILITY, RelicTypes.PROTECTION, RelicTypes.HASTE, RelicTypes.ENCHANTMENT_CAPACITY}));
//                                // I can't figure out how to replicate conditions, so in the off chance the enchanted book has a conditional drop, we will unfortunately ignore it
//                                poolBuilder.add(entryBuilder);
//                            } else if ((((ItemEntryAccess)entry).ascendantArcana$getItem() == Items.AMETHYST_SHARD || ((ItemEntryAccess)entry).ascendantArcana$getItem() == Items.DIAMOND) && AscendantArcana.config.add_restorine_to_chests) {
//                                LootPoolSingletonContainer.Builder<?> entryBuilder = LootItem.lootTableItem(AArcanaItems.RESTORINE.get()).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 15)));
//                                int targetWeight;
//                                if (((ItemEntryAccess)entry).ascendantArcana$getItem() == Items.DIAMOND) {
//                                    targetWeight = ((LeafEntryAccess) entry).ascendantArcana$getWeight() / 4;
//                                } else {
//                                    targetWeight = ((LeafEntryAccess) entry).ascendantArcana$getWeight() / 2;
//                                }
//                                entryBuilder.setWeight(targetWeight);
//                                addedWeights += targetWeight;
//                                entryBuilder.setQuality(((LeafEntryAccess) entry).ascendantArcana$getQuality());
//                                poolBuilder.add(entryBuilder);
//                            }
//                            totalWeight += ((LeafEntryAccess)entry).ascendantArcana$getWeight();
//                        }
//                    }
//                    if (addedWeights != 0) {
//                        poolBuilder.add(EmptyLootItem.emptyItem().setWeight(totalWeight - addedWeights));
//                        poolBuilder.setRolls(lootPool.getRolls());
//                        poolBuilder.setBonusRolls(lootPool.getBonusRolls());
//                        lootTable.addPool(poolBuilder.build());
//                    }
//                }
//            }
//        }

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
    public static class AscendantArcanaForgeClient {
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
                if (AscendantArcana.config.disable_xp || !AscendantArcana.config.hide_xp_bar || (Minecraft.getInstance().player != null && Minecraft.getInstance().player.jumpableVehicle() != null)) {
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
}
