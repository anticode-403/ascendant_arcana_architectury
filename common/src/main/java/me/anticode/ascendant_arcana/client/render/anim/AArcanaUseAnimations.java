package me.anticode.ascendant_arcana.client.render.anim;

import it.unimi.dsi.fastutil.Pair;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.enchantment.conditional.ReplaceUseActionConditionalEffect;
import me.anticode.ascendant_arcana.init.AArcanaEnchantmentEffects;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

public class AArcanaUseAnimations {
    private static final Map<ResourceLocation, CustomUseAnim> ANIMATIONS = new HashMap<>();
    private static final Map<LivingEntity, AnimationPlayback> PLAYING = new WeakHashMap<>();
    private static final Map<LivingEntity, HeldAnimationFrame> LAST_HELD = new WeakHashMap<>();
    private static final int TRANSITION_GRACE_PERIOD = 5;

    public static void register(ResourceLocation id, CustomUseAnim animation) {
        ANIMATIONS.put(id, animation);
    }

    @Nullable
    public static AnimationFrame getFrame(LivingEntity entity, float partialTick) {
        AnimationPlayback playback = PLAYING.get(entity);

        if (playback != null) {
            float elapsed = entity.tickCount - playback.startTick() + partialTick;

            if (elapsed < playback.duration() && entity.isAlive()) {
                LAST_HELD.remove(entity);

                return new AnimationFrame(playback.animation(), playback.hand(), Math.max(0.0F, elapsed), playback.duration(), true);
            }

            PLAYING.remove(entity);
        }

        if (entity.isUsingItem()) {
            CustomUseAnim animation = get(entity.getUseItem());

            if (animation == null) {
                LAST_HELD.remove(entity);
                return null;
            }

            AnimationFrame frame = new AnimationFrame(animation, entity.getUsedItemHand(), entity.getTicksUsingItem() + partialTick, Math.max(1, entity.getUseItem().getUseDuration(entity)), false);

            if (animation.holdForTransition()) {
                LAST_HELD.put(entity, new HeldAnimationFrame(frame, entity.getUseItem().copy(), entity.tickCount));
            } else {
                LAST_HELD.remove(entity);
            }

            return frame;
        }

        HeldAnimationFrame previous = LAST_HELD.get(entity);

        if (previous != null) {
            if (entity.isAlive() && entity.tickCount - previous.tick() < TRANSITION_GRACE_PERIOD && ItemStack.isSameItem(previous.stack(), entity.getItemInHand(previous.frame().hand()))) {
                return previous.frame();
            }

            LAST_HELD.remove(entity);
        }

        return null;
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

    public static void play(LivingEntity entity, ResourceLocation id, int duration, InteractionHand hand) {
        CustomUseAnim animation = get(id);

        if (animation == null || duration <= 0) return;

        PLAYING.put(entity, new AnimationPlayback(animation, hand, entity.tickCount, duration));
    }

    public static void stop(LivingEntity entity) {
        PLAYING.remove(entity);
    }

    public static void initialize() {
        register(ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "heavy_attack"), new HeavyAttackUseAnim());
        register(ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "heavy_swing"), new HeavySwingAnim());
    }

    private record HeldAnimationFrame(AnimationFrame frame, ItemStack stack, int tick) {}

    private record AnimationPlayback(CustomUseAnim animation, InteractionHand hand, int startTick, int duration) {}

    public record AnimationFrame(CustomUseAnim animation, InteractionHand hand, float elapsedTicks, float duration, boolean timed) {
        public HumanoidArm arm(LivingEntity entity) {
            return hand == InteractionHand.MAIN_HAND ? entity.getMainArm() : entity.getMainArm().getOpposite();
        }

        public float progress() {
            return Mth.clamp(elapsedTicks / duration, 0.0F, 1.0F);
        }
    }
}
