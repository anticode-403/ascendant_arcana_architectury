package me.anticode.ascendant_arcana.entity;

import me.anticode.ascendant_arcana.init.AArcanaDamage;
import me.anticode.ascendant_arcana.init.AArcanaEnchantmentEffects;
import me.anticode.ascendant_arcana.init.AArcanaEntities;
import me.anticode.ascendant_arcana.init.AArcanaSoundEvents;
import me.anticode.ascendant_arcana.logic.AArcanaEnchantmentHelper;
import me.anticode.ascendant_arcana.logic.RelicHelper;
import me.anticode.ascendant_arcana.relics.RelicTypes;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.*;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.Set;

public class BlazeboltEntity extends AbstractArrow {
    public final int maxLife = 10;
    public int life;
    public Vec3 directionVec;
    public static EntityDataAccessor<Float> X = SynchedEntityData.defineId(BlazeboltEntity.class, EntityDataSerializers.FLOAT);
    public static EntityDataAccessor<Float> Y = SynchedEntityData.defineId(BlazeboltEntity.class, EntityDataSerializers.FLOAT);
    public static EntityDataAccessor<Integer> LENGTH = SynchedEntityData.defineId(BlazeboltEntity.class, EntityDataSerializers.INT);
    public static EntityDataAccessor<Integer> MAX_LENGTH = SynchedEntityData.defineId(BlazeboltEntity.class, EntityDataSerializers.INT);

    private final Set<Entity> hitEntities = new HashSet<>(), killedEntities = new HashSet<>();

    public BlazeboltEntity(EntityType<? extends AbstractArrow> entityType, Level level) {
        super(entityType, level);
        life = maxLife;
        noCulling = true;
    }

    public BlazeboltEntity(LivingEntity owner, Level level, ItemStack weaponStack) {
        super(AArcanaEntities.BLAZEBOLT_ENTITY.get(), owner, level, new ItemStack(Items.BLAZE_ROD), weaponStack);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(X, 0F);
        builder.define(Y, 0F);
        builder.define(LENGTH, 0);
        builder.define(MAX_LENGTH, 256);
    }

    @Override
    protected @NotNull ItemStack getDefaultPickupItem() {
        return ItemStack.EMPTY;
    }

    @Override
    protected boolean tryPickup(Player player) {
        return false;
    }

    @Override
    public void shoot(double d, double e, double f, float g, float h) {
        Vec3 direction = new Vec3(d, e, f);
        LivingEntity owner = (LivingEntity) getOwner();
        int maxLength = Mth.floor(AArcanaEnchantmentHelper.processEffect(getWeaponItem(), EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.BLAZEBOLT_LENGTH.get()));
        int damage = 8;

        float damageMultiplier = AArcanaEnchantmentHelper.processEffect(getWeaponItem(), EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.PROJECTILE_DAMAGE_MULTIPLIER.get());
        damageMultiplier += (float) RelicHelper.getAllRawBonusesOfType(RelicTypes.DAMAGE, getWeaponItem());
        if (AArcanaEnchantmentHelper.getCrossbowMaxArrows(getWeaponItem()) > 0 && AArcanaEnchantmentHelper.processEffect(getWeaponItem(), EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.PROJECTILES_PER_SHOT.get()) != 1) {
            maxLength /= 4;
        } else if (!AArcanaEnchantmentHelper.getItemEffects(getWeaponItem(), EquipmentSlot.MAINHAND, EnchantmentEffectComponents.PROJECTILE_SPREAD).isEmpty()) {
            maxLength /= 4;
        }

        float yaw = (float)(-Mth.atan2(direction.x, direction.z) * (180.0 / Math.PI));
        float pitch = (float)(-Mth.atan2(direction.y, Math.sqrt(direction.x * direction.x + direction.z * direction.z)) * (180F / Math.PI));

        life = maxLife;
        noCulling = true;
        setPos(owner.getX(), owner.getEyeY() - 0.3, owner.getZ());
        setBaseDamage(damage * (1 + damageMultiplier));
        entityData.set(X, pitch);
        entityData.set(Y, yaw);
        directionVec = direction.normalize();
        entityData.set(MAX_LENGTH, maxLength);

        level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                AArcanaSoundEvents.BLAZEBOLT_SHOT.get(), owner.getSoundSource(), 1.0F, random.nextFloat() * 0.2F + 0.9F);
    }

    @Override
    public void shootFromRotation(Entity entity, float x, float y, float z, float velocity, float inaccuracy) {
        LivingEntity owner = (LivingEntity) entity;
        setOwner(owner);
        RandomSource random = owner.getRandom();

        int maxLength = Mth.floor(AArcanaEnchantmentHelper.processEffect(getWeaponItem(), EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.BLAZEBOLT_LENGTH.get()));
        int damage = 8;
        float damageMultiplier = AArcanaEnchantmentHelper.processEffect(getWeaponItem(), EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.PROJECTILE_DAMAGE_MULTIPLIER.get());

        damageMultiplier += (float) RelicHelper.getAllRawBonusesOfType(RelicTypes.DAMAGE, getWeaponItem());

        if (AArcanaEnchantmentHelper.getCrossbowMaxArrows(getWeaponItem()) > 0 && AArcanaEnchantmentHelper.processEffect(getWeaponItem(), EquipmentSlot.MAINHAND, AArcanaEnchantmentEffects.PROJECTILES_PER_SHOT.get()) != 1) {
            maxLength /= 4;
        } else if (!AArcanaEnchantmentHelper.getItemEffects(getWeaponItem(), EquipmentSlot.MAINHAND, EnchantmentEffectComponents.PROJECTILE_SPREAD).isEmpty()) {
            maxLength /= 4;
        }

        directionVec = Vec3.directionFromRotation(x, y).normalize();

        life = maxLife;
        noCulling = true;

        setPos(owner.getX(), owner.getEyeY() - 0.3, owner.getZ());
        setBaseDamage(damage * (1 + damageMultiplier));

        entityData.set(X, x);
        entityData.set(Y, y);
        entityData.set(MAX_LENGTH, maxLength);

        level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                AArcanaSoundEvents.BLAZEBOLT_SHOT.get(), owner.getSoundSource(), 1.0F, random.nextFloat() * 0.2F + 0.9F);
    }

    @Override
    public void tick() {
        if (isCritArrow()) {
            setCritArrow(false);
        }
        setDeltaMovement(Vec3.ZERO);
        int step = 0;
        if (getOwner() == null) {
            discard();
            return;
        }
        if (directionVec == null && life == maxLife) {
            directionVec = Vec3.directionFromRotation(entityData.get(X), entityData.get(Y));
        }
        if (life == maxLife) {
            Vec3 start = position(), end = start.add(directionVec);
            while (step < entityData.get(MAX_LENGTH)) {
                step++;
                BlockHitResult hitResult = level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.WATER, this));
                Entity owner = getOwner();
                level().getEntities(owner, AABB.unitCubeFromLowerCorner(hitResult.getLocation()).inflate(0.5), EntitySelector.NO_SPECTATORS.and(entity -> canEntityBeHit(owner, entity))).forEach(entity -> {
                    double damage = getBaseDamage();
                    entity.hurt(AArcanaDamage.source(level(), AArcanaDamage.BLAZEBOLT, this, owner), (float) damage);
                    entity.setRemainingFireTicks(100);
                    hitEntities.add(entity);
                    if (entity instanceof LivingEntity living && living.isDeadOrDying()) {
                        killedEntities.add(living);
                    }
                });
                if (hitResult.getType() == HitResult.Type.BLOCK) {
                    BlockPos blockPos = hitResult.getBlockPos().relative(hitResult.getDirection());
                    if (BaseFireBlock.canBePlacedAt(level(), blockPos, hitResult.getDirection()) && level().isEmptyBlock(blockPos)) {
                        level().setBlock(blockPos, BaseFireBlock.getState(this.level(), blockPos), 11);
                    }
                    break;
                }
                start = end;
                end = start.add(directionVec);
            }
            entityData.set(LENGTH, step);
            if (!level().isClientSide) {
                level().gameEvent(GameEvent.PROJECTILE_LAND, end, GameEvent.Context.of(this));
            }
        }
        if (!level().isClientSide) {
            if (life <= 0) {
                if (getOwner() instanceof ServerPlayer player) {
                    CriteriaTriggers.KILLED_BY_CROSSBOW.trigger(player, killedEntities);
                }
                discard();
            }
        }
        life--;
    }

    @Override
    protected void onHitEntity(EntityHitResult entityHitResult) {
    }

    @Override
    protected void onHitBlock(BlockHitResult blockHitResult) {
    }

    @Override
    public void readAdditionalSaveData(CompoundTag nbt) {
        super.readAdditionalSaveData(nbt);
        life = nbt.getInt("Life");
        entityData.set(X, nbt.getFloat("X"));
        entityData.set(Y, nbt.getFloat("Y"));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag nbt) {
        super.addAdditionalSaveData(nbt);
        nbt.putInt("Life", life);
        nbt.putFloat("X", entityData.get(X));
        nbt.putFloat("Y", entityData.get(Y));
    }

    private boolean canEntityBeHit(Entity owner, Entity entity) {
        if (entity instanceof LivingEntity) {
            return !hitEntities.contains(entity) && entity.isAlive() && owner != entity;
        }
        return false;
    }
}
