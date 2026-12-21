package me.anticode.ascendant_arcana.client;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.networking.NetworkManager;
import dev.architectury.registry.client.level.entity.EntityModelLayerRegistry;
import dev.architectury.registry.client.level.entity.EntityRendererRegistry;
import dev.architectury.registry.item.ItemPropertiesRegistry;
import me.anticode.ascendant_arcana.api.AArcanaHorse;
import me.anticode.ascendant_arcana.api.AArcanaPlayer;
import me.anticode.ascendant_arcana.client.model.entity.GlacioclasmModel;
import me.anticode.ascendant_arcana.client.model.entity.LightningTurretModel;
import me.anticode.ascendant_arcana.client.model.entity.WhirlpoolModel;
import me.anticode.ascendant_arcana.client.render.anim.AArcanaUseAnimations;
import me.anticode.ascendant_arcana.client.render.entity.*;
import me.anticode.ascendant_arcana.client.sound.LensingSoundHandler;
import me.anticode.ascendant_arcana.entity.CoinEntity;
import me.anticode.ascendant_arcana.init.AArcanaEntities;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.api.EnchantedTrident;
import me.anticode.ascendant_arcana.init.AArcanaItems;
import me.anticode.ascendant_arcana.item.RelicItem;
import me.anticode.ascendant_arcana.networking.*;
import me.anticode.ascendant_arcana.relics.RelicRegistry;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import me.anticode.ascendant_arcana.screenhandler.AArcanaEnchantingMenu;
import me.anticode.ascendant_arcana.sound.CoinSoundInstance;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;

@Environment(EnvType.CLIENT)
public class AscendantArcanaClient {
    public static void initialize() {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, EnchantingScreenSync.TYPE, EnchantingScreenSync.CODEC, (packet, context) -> {
            Player player = context.getPlayer();
            if (player.containerMenu.containerId != packet.syncId()) return;
            AArcanaEnchantingMenu menu = (AArcanaEnchantingMenu) player.containerMenu;
            menu.unlockedTreasures.clear();
            menu.unlockedTreasures.addAll(packet.treasures());
        });
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, TridentSync.TYPE, TridentSync.CODEC, (packet, context) -> {
            ThrownTrident trident;
            try {
                trident = (ThrownTrident) context.getPlayer().level().getEntity(packet.tridentEntityId());
                EnchantedTrident enchantedTrident = (EnchantedTrident) trident;
                enchantedTrident.ascendant_arcana$setClientStuckEntity(packet.stuckEntityId());
            } catch (ClassCastException e) {
                AscendantArcana.LOGGER.warn("Thrown Trident ID not recognized!");
            } catch (NullPointerException e) {
                AscendantArcana.LOGGER.warn("We expected a trident or player to exist and it doesn't!");
            } catch (Exception e) {
                AscendantArcana.LOGGER.warn("Something went wrong while updating a trident!");
            }
        });
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, AddParticlesPacket.TYPE, AddParticlesPacket.CODEC, (packet, context) -> {
            RandomSource random = context.getPlayer().getRandom();
            for (int i = 0; i < packet.count(); i++) {
                double x = packet.pos().x + Mth.randomBetween(random, -packet.posVariance(), packet.posVariance());
                double y = packet.pos().y + Mth.randomBetween(random, -packet.posVariance(), packet.posVariance());
                double z = packet.pos().z + Mth.randomBetween(random, -packet.posVariance(), packet.posVariance());
                double velX = (packet.vel().x + Mth.randomBetween(random, -packet.velVariance(), packet.velVariance())) * packet.speed();
                double velY = (packet.vel().y + Mth.randomBetween(random, -packet.velVariance(), packet.velVariance())) * packet.speed();
                double velZ = (packet.vel().z + Mth.randomBetween(random, -packet.velVariance(), packet.velVariance())) * packet.speed();
                context.getPlayer().level().addParticle(packet.particleOptions(), x, y, z, velX, velY, velZ);
            }
        });
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, ClientboundShieldBashPacket.TYPE, ClientboundShieldBashPacket.CODEC, (packet, context) -> {
            Player player = context.getPlayer().level().getPlayerByUUID(packet.playerId());
            if (player == null) return;
            AArcanaPlayer aPlayer = (AArcanaPlayer) player;
            if (packet.status()) aPlayer.ascendant_arcana$startShieldBash();
            else aPlayer.ascendant_arcana$stopShieldBash();
        });
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, RelicRegistrySync.TYPE, RelicRegistrySync.CODEC, (packet, context) -> {
            RelicRegistry.fromNetwork(packet);
        });
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, ChargingSync.TYPE, ChargingSync.CODEC, (packet, context) -> {
            Entity entity = context.getPlayer().level().getEntity(packet.entityId());
            if (entity == null) return;
            if (entity instanceof AArcanaHorse horse) horse.ascendant_arcana$setCharging(packet.charging());
        });
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, ClientboundWhirlwindSync.TYPE, ClientboundWhirlwindSync.CODEC, (packet, context) -> {
            Player player = context.getPlayer().level().getPlayerByUUID(packet.playerId());
            if (player == null) return;
            AArcanaPlayer aPlayer = (AArcanaPlayer) player;
            aPlayer.ascendant_arcana$setWhirlwindCharge(packet.charging());
            aPlayer.ascendant_arcana$setWhirlwinding(packet.whirlwinding());
        });
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, ClientboundPlayAnimationPacket.TYPE, ClientboundPlayAnimationPacket.STREAM_CODEC, (packet, context) -> context.queue(() -> {
            if (Minecraft.getInstance().level == null) return;
            Entity entity = Minecraft.getInstance().level.getEntity(packet.entityId());
            if (entity instanceof LivingEntity livingEntity) {
                AArcanaUseAnimations.play(livingEntity, packet.animation(), packet.duration(), packet.offhand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
            }
        }));

        EntityEvent.ADD.register((entity, level) -> {
            if (level.isClientSide() && entity instanceof CoinEntity coin) {
                Minecraft.getInstance().getSoundManager().play(new CoinSoundInstance(coin));
            }

            return EventResult.pass();
        });

        EntityRendererRegistry.register(AArcanaEntities.BLAZEBOLT_ENTITY, BlazeboltEntityRenderer::new);
        EntityModelLayerRegistry.register(WhirlpoolModel.LAYER_LOCATION, WhirlpoolModel::createBodyLayer);
        EntityRendererRegistry.register(AArcanaEntities.WHIRLPOOL_ENTITY, WhirlpoolEntityRenderer::new);
        EntityModelLayerRegistry.register(LightningTurretModel.LAYER_LOCATION, LightningTurretModel::createBodyLayer);
        EntityRendererRegistry.register(AArcanaEntities.LIGHTNING_TURRET_ENTITY, LightningTurretEntityRenderer::new);
        EntityModelLayerRegistry.register(GlacioclasmModel.LAYER_LOCATION, GlacioclasmModel::createBodyLayer);
        EntityRendererRegistry.register(AArcanaEntities.GLACIOCLASM_ENTITY, GlacioclasmEntityRenderer::new);
        EntityRendererRegistry.register(AArcanaEntities.LENSING_ENTITY, LensingEntityRenderer::new);
        EntityRendererRegistry.register(AArcanaEntities.COIN_ENTITY, CoinEntityRenderer::new);
        EntityRendererRegistry.register(AArcanaEntities.WINDSHEAR_ENTITY, WindshearEntityRenderer::new);

        AArcanaUseAnimations.initialize();

        ClientTickEvent.CLIENT_POST.register(LensingSoundHandler::tick);

        ItemPropertiesRegistry.register(AArcanaItems.RELIC.get(), ResourceLocation.tryBuild("minecraft", "damage_relic"), ((itemStack, clientLevel, livingEntity, i) -> RelicItem.isRelicTypeItemProp(itemStack, RelicTypes.DAMAGE)));
        ItemPropertiesRegistry.register(AArcanaItems.RELIC.get(), ResourceLocation.tryBuild("minecraft", "durability_relic"), ((itemStack, clientLevel, livingEntity, i) -> RelicItem.isRelicTypeItemProp(itemStack, RelicTypes.DURABILITY)));
        ItemPropertiesRegistry.register(AArcanaItems.RELIC.get(), ResourceLocation.tryBuild("minecraft", "protection_relic"), ((itemStack, clientLevel, livingEntity, i) -> RelicItem.isRelicTypeItemProp(itemStack, RelicTypes.PROTECTION)));
        ItemPropertiesRegistry.register(AArcanaItems.RELIC.get(), ResourceLocation.tryBuild("minecraft", "haste_relic"), ((itemStack, clientLevel, livingEntity, i) -> RelicItem.isRelicTypeItemProp(itemStack, RelicTypes.HASTE)));
        ItemPropertiesRegistry.register(AArcanaItems.RELIC.get(), ResourceLocation.tryBuild("minecraft", "enchantment_capacity_relic"), ((itemStack, clientLevel, livingEntity, i) -> RelicItem.isRelicTypeItemProp(itemStack, RelicTypes.ENCHANTMENT_CAPACITY)));
        ItemPropertiesRegistry.register(AArcanaItems.RELIC.get(), ResourceLocation.tryBuild("minecraft", "relic_strength"), (itemStack, clientWorld, livingEntity, seed) -> RelicItem.getRelicStrength(itemStack) / 5F);
        ItemPropertiesRegistry.register(Items.CROSSBOW, ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "amethyst_shard"), (stack, level, livingEntity, seed) -> {
            ChargedProjectiles projectiles = stack.get(DataComponents.CHARGED_PROJECTILES);
            if (projectiles != null && !projectiles.isEmpty() && projectiles.getItems().get(0).is(Items.AMETHYST_SHARD)) return 1;
            return 0;
        });
        ItemPropertiesRegistry.register(Items.CROSSBOW, ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "blaze_rod"), (stack, level, livingEntity, seed) -> {
            ChargedProjectiles projectiles = stack.get(DataComponents.CHARGED_PROJECTILES);
            if (projectiles != null && !projectiles.isEmpty() && projectiles.getItems().get(0).is(Items.BLAZE_ROD)) return 1;
            return 0;
        });
        ItemPropertiesRegistry.register(Items.CROSSBOW, ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "breeze_rod"), (stack, level, livingEntity, seed) -> {
            ChargedProjectiles projectiles = stack.get(DataComponents.CHARGED_PROJECTILES);
            if (projectiles != null && !projectiles.isEmpty() && projectiles.getItems().get(0).is(Items.BREEZE_ROD)) return 1;
            return 0;
        });
    }
}
