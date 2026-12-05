package dev.danielosipov.cunningcreepers.goal;

import dev.danielosipov.cunningcreepers.CcConfig;
import dev.danielosipov.cunningcreepers.SeeThroughSight;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Creeper;

/**
 * Replaces the creeper's vanilla {@code MeleeAttackGoal} (spec 3.3, 3.4). With {@code contact}, the point where vanilla
 * would land a melee hit explodes the creeper instead, but only on real contact: the hitboxes touch, widened on all
 * axes by {@code extra_reach} (read live). Vanilla sight still applies, so there is no contact explosion through glass.
 * Without {@code contact} it attacks like vanilla. With {@code followGlass} it also keeps chasing and re-pathing to a
 * target it sees only through see-through blocks (acquired by {@link SeeThroughTargetGoal}); vanilla's
 * {@code followingTargetEvenIfNotSeen} is not used, because it would also re-path to targets hidden behind solid walls.
 */
public class CreeperChaseGoal extends MeleeAttackGoal {
    private final Creeper creeper;
    private final boolean contact;
    private final boolean followGlass;
    private int ticksUntilGlassRepath;

    public CreeperChaseGoal(Creeper creeper, boolean contact, boolean followGlass) {
        super(creeper, 1.0, false);
        this.creeper = creeper;
        this.contact = contact;
        this.followGlass = followGlass;
    }

    /** Vanilla fallback only checks melee range (~0.83); wider extra_reach must still start on contact without a path. */
    @Override
    public boolean canUse() {
        if (super.canUse()) return true;
        LivingEntity t = creeper.getTarget();
        return contact && t != null && t.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(t)
                && touches(t) && creeper.getSensing().hasLineOfSight(t);
    }

    /** Vanilla stops once the path is done; a target still visible through glass keeps the chase running. */
    @Override
    public boolean canContinueToUse() {
        if (super.canContinueToUse()) return true;
        LivingEntity t = creeper.getTarget();
        return followGlass && t != null && t.isAlive() && creeper.isWithinRestriction(t.blockPosition())
                && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(t) && seenOnlyThroughGlass(t);
    }

    @Override
    public void start() {
        super.start();
        ticksUntilGlassRepath = 0;
    }

    /** Vanilla re-paths only with vanilla sight; this adds the same cadence (4–10 ticks) for targets behind glass. */
    @Override
    public void tick() {
        super.tick();
        LivingEntity t = creeper.getTarget();
        if (!followGlass || t == null || --ticksUntilGlassRepath > 0) return;
        ticksUntilGlassRepath = 4 + creeper.getRandom().nextInt(7);
        if (seenOnlyThroughGlass(t)) creeper.getNavigation().moveTo(t, 1.0);
    }

    private boolean seenOnlyThroughGlass(LivingEntity t) {
        return !creeper.getSensing().hasLineOfSight(t) && SeeThroughSight.sees(creeper, t);
    }

    @Override
    protected void checkAndPerformAttack(LivingEntity target) {
        if (!contact) {
            super.checkAndPerformAttack(target);
            return;
        }
        if (EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(target) && touches(target)
                && creeper.getSensing().hasLineOfSight(target)) {
            creeper.explodeCreeper();
        }
    }

    /** Not vanilla melee range: that reaches ~0.83 blocks past the hitbox, and farther diagonally. */
    private boolean touches(LivingEntity target) {
        return creeper.getBoundingBox().inflate(CcConfig.EXTRA_REACH.get()).intersects(target.getHitbox());
    }
}
