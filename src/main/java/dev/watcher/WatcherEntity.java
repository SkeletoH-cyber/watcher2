package dev.watcher;

import java.util.UUID;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

public class WatcherEntity extends HostileEntity {
    public enum Plan { WATCH, AMBUSH, STALK, ATTACK }
    public static final int IDLE = 0, PEEK = 1, CREEP = 2, CHASE = 3, ROAR = 4;

    private static final TrackedData<Integer> POSE_ID = DataTracker.registerData(WatcherEntity.class, TrackedDataHandlerRegistry.INTEGER);

    // client side animation blending, one weight per pose
    public final float[] blend = new float[5];
    public final float[] lastBlend = new float[5];

    private Plan plan = Plan.WATCH;
    private UUID targetId;
    private int life, stared, chaseTime, attackDelay;

    public WatcherEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder attributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 200)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.28)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 8)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 64)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.1)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0);
    }

    public void begin(PlayerEntity player, Plan plan) {
        this.targetId = player.getUuid();
        this.plan = plan;
        if (plan == Plan.ATTACK || plan == Plan.AMBUSH) pose(ROAR);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(POSE_ID, IDLE);
    }

    public int poseId() { return dataTracker.get(POSE_ID); }
    private void pose(int p) { dataTracker.set(POSE_ID, p); }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient) {
            int p = poseId();
            for (int i = 0; i < blend.length; i++) {
                lastBlend[i] = blend[i];
                blend[i] += ((i == p ? 1f : 0f) - blend[i]) * (i == CHASE ? 0.25f : 0.12f);
            }
        }
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        ServerWorld world = (ServerWorld) getWorld();
        PlayerEntity p = targetId == null ? world.getClosestPlayer(this, 64) : world.getPlayerByUuid(targetId);
        if (p == null || !p.isAlive() || p.isSpectator()) { vanish(); return; }
        life++;
        if (attackDelay > 0) attackDelay--;
        double dist = distanceTo(p);
        boolean seen = dist < 48 && p.getRotationVec(1f).dotProduct(getEyePos().subtract(p.getEyePos()).normalize()) > 0.8 && p.canSee(this);
        getLookControl().lookAt(p, 30, 30);
        if (seen) {
            stared++;
            if (stared % 20 == 0) {
                State st = State.get(world.getServer());
                st.stare++;
                st.markDirty();
            }
        }
        if (life % 90 == 45) playSound(Watcher.BREATH, 0.7f, 0.8f + random.nextFloat() * 0.3f);

        switch (plan) {
            case WATCH -> {
                getNavigation().stop();
                pose((life / 100) % 2 == 1 ? PEEK : IDLE);
                if (stared > 50 || dist < 9 || life > 700) vanish();
            }
            case AMBUSH -> {
                if (seen && stared == 1) playSound(Watcher.GROWL, 1.6f, 1f);
                pose(stared > 0 ? ROAR : CREEP);
                if (stared > 30 || dist < 5 || life > 500) vanish();
            }
            case STALK -> {
                if (chaseTime > 0) chase(p, 0.5f, dist);
                else {
                    if (seen) { getNavigation().stop(); pose(IDLE); }
                    else { pose(CREEP); walk(p, 0.75); }
                    if (dist < 9) { chaseTime = 120; playSound(Watcher.SCREAM, 1.5f, 1f); }
                    if (life > 900 || stared > 160) vanish();
                }
            }
            case ATTACK -> {
                if (life < 40) {
                    getNavigation().stop();
                    pose(ROAR);
                    if (life == 5) playSound(Watcher.SCREAM, 2f, 0.85f);
                } else {
                    if (chaseTime == 0) chaseTime = 400;
                    chase(p, 1f, dist);
                }
            }
        }
    }

    private void walk(PlayerEntity p, double speed) {
        if (life % 10 == 0 || getNavigation().isIdle()) getNavigation().startMovingTo(p, speed);
    }

    private void chase(PlayerEntity p, float strength, double dist) {
        pose(CHASE);
        walk(p, 1.15);
        if (life % 20 == 0) {
            playSound(Watcher.HEART, 1f, 1f);
            breakDoorNear();
        }
        if (dist < 2.8 && attackDelay == 0 && canSee(p)) {
            attackDelay = 30;
            swingHand(Hand.MAIN_HAND);
            p.damage(getDamageSources().mobAttack(this), Config.damage * strength);
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 80));
            if (strength < 1f) { chaseTime = 15; }
        }
        if (--chaseTime <= 0) vanish();
    }

    private void breakDoorNear() {
        for (var pos : net.minecraft.util.math.BlockPos.iterateOutwards(getBlockPos(), 2, 2, 2)) {
            var state = getWorld().getBlockState(pos);
            if (state.getBlock() instanceof net.minecraft.block.DoorBlock door && !state.get(net.minecraft.block.DoorBlock.OPEN)) {
                door.setOpen(this, getWorld(), state, pos, true);
                playSound(Watcher.KNOCK, 1.5f, 0.8f);
                return;
            }
        }
    }

    private void vanish() {
        if (getWorld() instanceof ServerWorld w)
            w.spawnParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.5, getZ(), 60, 0.3, 1.1, 0.3, 0.01);
        discard();
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (source.isOf(DamageTypes.GENERIC_KILL)) return super.damage(source, amount);
        if (!getWorld().isClient && source.getAttacker() instanceof PlayerEntity) {
            State st = State.get(getWorld().getServer());
            st.hits++;
            st.markDirty();
            playSound(Watcher.GROWL, 1.4f, 1.2f);
            vanish();
        }
        return false;
    }

    @Override public boolean shouldSave() { return false; }
    @Override public boolean canImmediatelyDespawn(double distance) { return false; }
    @Override protected SoundEvent getAmbientSound() { return null; }
}
