package dev.lifesociety.world;

import dev.lifesociety.core.*;
import dev.lifesociety.net.Menu;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** NPC в мире. Его UUID совпадает с UUID персонажа в Society. */
public class Resident extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> FEMALE =
            SynchedEntityData.defineId(Resident.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> SKIN =
            SynchedEntityData.defineId(Resident.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CHILD =
            SynchedEntityData.defineId(Resident.class, EntityDataSerializers.BOOLEAN);
    private boolean guard;
    private String job = "";
    private int stock;
    private boolean child;
    private long homePos = Long.MIN_VALUE;
    private Player companion;
    private int walkTicks;

    public Resident(EntityType<? extends Resident> type, Level level) {
        super(type, level);
        if (getNavigation() instanceof GroundPathNavigation ground) ground.setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    public boolean child() { return entityData.get(CHILD); }
    public boolean female() { return entityData.get(FEMALE); }
    public int skin() { return entityData.get(SKIN); }

    public BlockPos home() { return homePos == Long.MIN_VALUE ? null : BlockPos.of(homePos); }

    /** Урожай, собранный фермером, достаётся следующему покупателю. */
    public int takeStock() {
        int n = stock;
        stock = 0;
        return n;
    }

    public void walkWith(Player player) {
        companion = player;
        walkTicks = 20 * 60;
    }

    public void apply(Person p, long day) {
        entityData.set(FEMALE, p.sex() == Sex.FEMALE);
        entityData.set(SKIN, p.skinTone());
        setCustomName(Component.literal(p.firstName() + " " + p.lastName()));
        job = p.profession();
        guard = job.equals("guard");
        setChild(!p.adult(day));
    }

    private void setChild(boolean value) {
        child = value;
        entityData.set(CHILD, value);
        var scale = getAttribute(Attributes.SCALE);
        if (scale != null) scale.setBaseValue(value ? 0.6 : 1.0);
    }

    @Override
    public void setHomeTo(BlockPos pos, int radius) {
        homePos = pos.asLong();
        super.setHomeTo(pos, radius);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FEMALE, false);
        builder.define(SKIN, 0);
        builder.define(CHILD, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Monster.class, 8.0F, 1.0, 1.2) {
            @Override public boolean canUse() { return (!guard || child) && super.canUse(); }
        });
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(4, new Daily());
        goalSelector.addGoal(5, new Farm());
        goalSelector.addGoal(5, new Meet());
        goalSelector.addGoal(6, new RandomStrollGoal(this, 0.7));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, true) {
            @Override public boolean canUse() { return guard && !child && super.canUse(); }
        });
    }

    private Routine routine() { return Routine.at(level().getOverworldClockTime(), !child); }

    /** Прогулка с игроком, а вечером, ночью и в грозу — дорога домой и сон в кровати. */
    private final class Daily extends Goal {
        Daily() { setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP, Goal.Flag.LOOK)); }

        private boolean walking() { return walkTicks > 0 && companion != null && companion.isAlive(); }

        private boolean atHomeTime() {
            Routine r = routine();
            return !guard && homePos != Long.MIN_VALUE
                    && (r == Routine.SLEEP || r == Routine.GO_HOME || level().isThundering());
        }

        @Override public boolean canUse() { return walking() || atHomeTime(); }

        @Override public void stop() {
            if (isSleeping()) stopSleeping();
        }

        @Override public void tick() {
            if (walking()) {
                if (isSleeping()) stopSleeping();
                if (distanceToSqr(companion) > 9) getNavigation().moveTo(companion, 1.0);
                else getNavigation().stop();
                return;
            }
            if (isSleeping()) {
                if (hurtTime > 0 || routine() != Routine.SLEEP) stopSleeping();
                return;
            }
            if (tickCount % 20 > 1) return;
            BlockPos bed = routine() == Routine.SLEEP ? findBed() : null;
            BlockPos target = bed != null ? bed : BlockPos.of(homePos);
            if (bed != null && blockPosition().distSqr(bed) <= 4) {
                getNavigation().stop();
                startSleeping(bed);
            } else if (blockPosition().distSqr(target) > 2) {
                getNavigation().moveTo(target.getX(), target.getY(), target.getZ(), 0.8);
            }
        }

        private BlockPos findBed() {
            BlockPos home = BlockPos.of(homePos);
            for (BlockPos pos : BlockPos.betweenClosed(home.offset(-4, -1, -4), home.offset(4, 1, 4))) {
                var state = level().getBlockState(pos);
                if (state.getBlock() instanceof BedBlock
                        && state.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD
                        && !state.getValue(BlockStateProperties.OCCUPIED)) return pos.immutable();
            }
            return null;
        }
    }

    /** Фермер в рабочее время убирает спелую пшеницу возле дома и сажает заново. */
    private final class Farm extends Goal {
        private BlockPos crop;
        private int cooldown;
        private int left;

        Farm() { setFlags(EnumSet.of(Goal.Flag.MOVE)); }

        @Override public boolean canUse() {
            if (!job.equals("farmer") || child || homePos == Long.MIN_VALUE || routine() != Routine.WORK) return false;
            if (cooldown-- > 0) return false;
            cooldown = 100;
            BlockPos home = BlockPos.of(homePos);
            for (BlockPos pos : BlockPos.betweenClosed(home.offset(-16, -2, -16), home.offset(16, 2, 16))) {
                if (ripe(pos)) {
                    crop = pos.immutable();
                    return true;
                }
            }
            return false;
        }

        private boolean ripe(BlockPos pos) {
            var state = level().getBlockState(pos);
            return state.getBlock() == Blocks.WHEAT && ((CropBlock) state.getBlock()).isMaxAge(state);
        }

        @Override public void start() { left = 200; }
        @Override public boolean canContinueToUse() { return crop != null && left > 0 && ripe(crop); }

        @Override public void tick() {
            left--;
            if (blockPosition().distSqr(crop) <= 4) {
                level().setBlockAndUpdate(crop, Blocks.WHEAT.defaultBlockState());
                stock = Math.min(8, stock + 1);
                crop = null;
            } else if (left % 20 == 0) {
                getNavigation().moveTo(crop.getX(), crop.getY(), crop.getZ(), 0.7);
            }
        }
    }

    /** Взрослые вечером беседуют, дети днём бегают друг за другом. Беседа меняет отношения. */
    private final class Meet extends Goal {
        private Resident other;
        private int left;

        Meet() { setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK)); }

        @Override public boolean canUse() {
            Routine r = routine();
            if (r != (child ? Routine.PLAY : Routine.SOCIALIZE) || getRandom().nextInt(100) != 0) return false;
            var near = level().getEntitiesOfClass(Resident.class, getBoundingBox().inflate(10),
                    x -> x != Resident.this && x.child == child && !x.isSleeping());
            if (near.isEmpty()) return false;
            other = near.get(getRandom().nextInt(near.size()));
            return true;
        }

        @Override public void start() { left = 120; }
        @Override public boolean canContinueToUse() { return left > 0 && other != null && other.isAlive(); }

        @Override public void tick() {
            left--;
            getLookControl().setLookAt(other);
            if (distanceToSqr(other) > 4) {
                if (left % 10 == 0) getNavigation().moveTo(other, child ? 1.1 : 0.7);
            } else {
                getNavigation().stop();
                Society s = World.society();
                if (s != null && s.find(getUUID()) != null && s.find(other.getUUID()) != null) {
                    s.interact(getUUID(), other.getUUID(), Action.TALK);
                }
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (walkTicks > 0) walkTicks--;
        if (!level().isClientSide() && tickCount % 100 == 1 && World.society() != null) {
            Person p = World.society().find(getUUID());
            if (p != null) setChild(!p.adult(World.society().day()));
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer serverPlayer) {
            Menu.open(serverPlayer, this, "");
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide() && World.society() != null && World.society().find(getUUID()) != null) {
            World.society().die(getUUID());
        }
        super.die(source);
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putBoolean("Female", female());
        out.putInt("Skin", skin());
        out.putBoolean("Guard", guard);
        out.putBoolean("Child", child);
        out.putString("Job", job);
        out.putInt("Stock", stock);
        out.putLong("Home", homePos);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        entityData.set(FEMALE, in.getBooleanOr("Female", false));
        entityData.set(SKIN, in.getIntOr("Skin", 0));
        guard = in.getBooleanOr("Guard", false);
        job = in.getStringOr("Job", "");
        stock = in.getIntOr("Stock", 0);
        setChild(in.getBooleanOr("Child", false));
        long home = in.getLongOr("Home", Long.MIN_VALUE);
        if (home != Long.MIN_VALUE) setHomeTo(BlockPos.of(home), 24);
    }
}
