package me.anticode.ascendant_arcana;

import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import dev.architectury.utils.Env;
import me.anticode.ascendant_arcana.config.*;
import me.anticode.ascendant_arcana.init.*;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.networking.*;
import me.anticode.ascendant_arcana.recipe.EnchantmentRecipe;
import me.anticode.ascendant_arcana.relics.RelicRegistry;
import me.anticode.ascendant_arcana.screenhandler.AArcanaEnchantingMenu;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.serializer.JanksonConfigSerializer;
import me.shedaniel.autoconfig.serializer.PartitioningSerializer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AscendantArcana {
    public static final String MOD_ID = "ascendant_arcana";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static ServerConfig config;
    public static ClientConfig clientConfig;

    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(MOD_ID, Registries.CREATIVE_MODE_TAB);
    public static final RegistrySupplier<CreativeModeTab> ASCENDANT_ARCANA_TAB = TABS.register("ascendant_arcana", () -> CreativeTabRegistry.create(builder -> builder
            .title(Component.translatable("category.ascendant_arcana"))
            .icon(() -> new ItemStack(AArcanaBlocks.COPPER_ENCHANTING_TABLE.get()))
            .displayItems((parameters, output) -> RelicRegistry.createCreativeTab(output))
    ));

    public static void initialize() {
        initializeConfigIfNull();
        AutoConfig.register(ClientConfigWrapper.class, PartitioningSerializer.wrap(JanksonConfigSerializer::new));
        clientConfig = AutoConfig.getConfigHolder(ClientConfigWrapper.class).getConfig().clientConfig;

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
        ServerConfigFingerprint.initialize();
        TABS.register();

        if (Platform.getEnvironment() == Env.SERVER) {
            NetworkManager.registerS2CPayloadType(EnchantingScreenSync.TYPE, EnchantingScreenSync.CODEC);
            NetworkManager.registerS2CPayloadType(TridentSync.TYPE, TridentSync.CODEC);
            NetworkManager.registerS2CPayloadType(AddParticlesPacket.TYPE, AddParticlesPacket.CODEC);
            NetworkManager.registerS2CPayloadType(ClientboundShieldBashPacket.TYPE, ClientboundShieldBashPacket.CODEC);
            NetworkManager.registerS2CPayloadType(RelicRegistrySync.TYPE, RelicRegistrySync.CODEC);
            NetworkManager.registerS2CPayloadType(ChargingSync.TYPE, ChargingSync.CODEC);
            NetworkManager.registerS2CPayloadType(ClientboundWhirlwindSync.TYPE, ClientboundWhirlwindSync.CODEC);
            NetworkManager.registerS2CPayloadType(ClientboundPlayAnimationPacket.TYPE, ClientboundPlayAnimationPacket.STREAM_CODEC);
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

        NetworkManager.registerReceiver(NetworkManager.Side.C2S, ServerboundAttackReplacementPacket.TYPE, ServerboundAttackReplacementPacket.CODEC, (packet, packetContext) -> {
            ServerPlayer player = (ServerPlayer) packetContext.getPlayer();
            AArcanaEnchantmentHelper.processEffectType(player, AArcanaEnchantmentEffects.REPLACE_ATTACK.get(), (conditional, level, itemStack, slot) -> {
                if (((!player.isUsingItem() && !conditional.whileUsingOnly()) || (conditional.whileUsingOnly() && player.isUsingItem())) && (player.getAttackStrengthScale(0.5F) >= 0.9F || !conditional.requireAttackCooldown())) {
                    conditional.effect().apply((ServerLevel) player.level(), level, new EnchantedItemInUse(itemStack, slot, player), player, player.position());
                    if (conditional.resetAttackCooldown()) player.resetAttackStrengthTicker();
                }
            });
        });
    }

    public static void initializeConfigIfNull() {
        if (config != null) return;
        AutoConfig.register(ServerConfigWrapper.class, PartitioningSerializer.wrap(JanksonConfigSerializer::new));
        config = AutoConfig.getConfigHolder(ServerConfigWrapper.class).getConfig().server;
    }
}
