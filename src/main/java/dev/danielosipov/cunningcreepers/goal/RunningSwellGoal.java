package dev.danielosipov.cunningcreepers.goal;

import dev.danielosipov.cunningcreepers.CcConfig;
import dev.danielosipov.cunningcreepers.CunningCreepers;
import dev.danielosipov.cunningcreepers.SeeThroughSight;
import dev.danielosipov.cunningcreepers.logic.SwellLogic;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Creeper;

/**
 * Replaces vanilla {@code SwellGoal} (spec 3.2). With {@code running} the goal claims no flags, so the creeper's chase
 * goal keeps moving it while fusing; without it, the vanilla {@code MOVE} flag and {@code navigation.stop()} remain.
 * Radii and {@code see_through.ignition} (extended sight for igniting and defusing, spec 3.4) are read live.
 */
public class RunningSwellGoal extends Goal {
    public static final ResourceLocation SPEED_ID = CunningCreepers.id("running_fuse_speed");

    private final Creeper creeper;
    private final boolean running;
    @Nullable
    private LivingEntity target;

    public RunningSwellGoal(Creeper creeper, boolean running) {
        this.creeper = creeper;
        this.running = running;
        if (!running) this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        LivingEntity t = creeper.getTarget();
        return SwellLogic.shouldRun(creeper.getSwellDir(), t != null, t == null ? 0.0 : creeper.distanceToSqr(t),
                CcConfig.IGNITE_RADIUS.get());
    }

    @Override
    public void start() {
        if (!running) creeper.getNavigation().stop();
        target = creeper.getTarget();
    }

    @Override
    public void stop() {
        target = null;
        updateSpeed(false);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        int dir = SwellLogic.swellDir(target != null, target != null ? creeper.distanceToSqr(target) : 0.0,
                CcConfig.DEFUSE_RADIUS.get(), () -> sees(target));
        creeper.setSwellDir(dir);
        updateSpeed(running && dir > 0);
    }

    /** Sight used for ignition and defusing. */
    private boolean sees(LivingEntity t) {
        return CcConfig.SEE_THROUGH_IGNITION.get() ? SeeThroughSight.sees(creeper, t) : creeper.getSensing().hasLineOfSight(t);
    }

    /** Runs every tick: only touches the attribute on change, since every update marks it dirty and syncs it. */
    private void updateSpeed(boolean fusing) {
        AttributeInstance speed = creeper.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        double amount = CcConfig.SPEED_MULTIPLIER.get() - 1.0;
        if (fusing && amount != 0.0) {
            AttributeModifier current = speed.getModifier(SPEED_ID);
            if (current == null || current.amount() != amount) {
                speed.addOrUpdateTransientModifier(
                        new AttributeModifier(SPEED_ID, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        } else {
            speed.removeModifier(SPEED_ID);
        }
    }
}
