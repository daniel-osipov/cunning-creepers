package dev.danielosipov.cunningcreepers.goal;

import dev.danielosipov.cunningcreepers.SeeThroughSight;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;

/**
 * Replaces the creeper's {@code NearestAttackableTargetGoal<Player>} (spec 3.4): same follow range, but targets with
 * extended sight. Vanilla checks sight in both {@code canUse} (targeting conditions) and {@code canContinueToUse}
 * ({@code mustSee}); both are replaced here, keeping vanilla's forgetting after 60 ticks out of sight.
 */
public class SeeThroughTargetGoal extends NearestAttackableTargetGoal<Player> {
    private int unseenTicks;

    public SeeThroughTargetGoal(Mob mob) {
        super(mob, Player.class, false);
        double range = getFollowDistance();
        // Range first: the selector runs before the conditions' own range check, and the ray is the costly part.
        this.targetConditions = TargetingConditions.forCombat().range(range).ignoreLineOfSight()
                .selector(t -> mob.distanceToSqr(t) <= range * range && SeeThroughSight.sees(mob, t));
    }

    @Override
    public void start() {
        super.start();
        unseenTicks = 0;
    }

    @Override
    public boolean canContinueToUse() {
        if (!super.canContinueToUse()) return false;
        LivingEntity t = mob.getTarget();
        if (t != null && SeeThroughSight.sees(mob, t)) {
            unseenTicks = 0;
        } else if (++unseenTicks > reducedTickDelay(unseenMemoryTicks)) {
            return false;
        }
        return true;
    }
}
