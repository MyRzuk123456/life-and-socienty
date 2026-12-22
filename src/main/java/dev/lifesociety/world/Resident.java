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
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** NPC в мире. Его UUID совпадает с UUID персонажа в Society. */
public class Resident extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> FEMALE =
            SynchedEntityData.defineId(Resident.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> SKIN =
            SynchedEntityData.defineId(Resident.class, EntityDataSerializers.INT);
    private boolean guard;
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

    public boolean female() { return entityData.get(FEMALE); }
    public int skin() { return entityData.get(SKIN); }

    public void walkWith(Player player) {
        companion = player;
        walkTicks = 20 * 60;
    }

    public void apply(Person p, long day) {
        entityData.set(FEMALE, p.sex() == Sex.FEMALE);
        entityData.set(SKIN, p.skinTone());
        setCustomName(Component.literal(p.firstName() + " " + p.lastName()));
        guard = p.profession().equals("guard");
        setChild(!p.adult(day));
    }

    private void setChild(boolean value) {
        child = value;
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
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, true) {
            @Override public boolean canUse() { return guard && !child && super.canUse(); }
        });
    }

    /** Прогулка с игроком, а вечером и ночью — дорога домой и отдых там. */
    private final class Daily extends Goal {
        Daily() { setFlags(EnumSet.of(Goal.Flag.MOVE)); }

        private boolean walking() { return walkTicks > 0 && companion != null && companion.isAlive(); }

        private boolean night() {
            Routine r = Routine.at(level().getOverworldClockTime(), !child);
            return !guard && homePos != Long.MIN_VALUE && (r == Routine.SLEEP || r == Routine.GO_HOME);
        }

        @Override public boolean canUse() { return walking() || night(); }

        @Override public void tick() {
            if (walking()) {
                if (distanceToSqr(companion) > 9) getNavigation().moveTo(companion, 1.0);
                else getNavigation().stop();
            } else if (tickCount % 20 == 0) {
                BlockPos home = BlockPos.of(homePos);
                if (blockPosition().distSqr(home) > 4) getNavigation().moveTo(home.getX(), home.getY(), home.getZ(), 0.8);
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
        out.putLong("Home", homePos);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        entityData.set(FEMALE, in.getBooleanOr("Female", false));
        entityData.set(SKIN, in.getIntOr("Skin", 0));
        guard = in.getBooleanOr("Guard", false);
        setChild(in.getBooleanOr("Child", false));
        long home = in.getLongOr("Home", Long.MIN_VALUE);
        if (home != Long.MIN_VALUE) setHomeTo(BlockPos.of(home), 24);
    }
}
