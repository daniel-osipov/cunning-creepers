package dev.danielosipov.cunningcreepers;

import dev.danielosipov.cunningcreepers.goal.CreeperChaseGoal;
import dev.danielosipov.cunningcreepers.goal.RunningSwellGoal;
import dev.danielosipov.cunningcreepers.goal.SeeThroughTargetGoal;
import dev.danielosipov.cunningcreepers.logic.ConfiguredValue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.SwellGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Swaps the goals of affected creepers when they join a server level (spawn or chunk load). Goals already exist at
 * this point: {@code registerGoals()} runs in the {@code Mob} constructor, and saved/summon NBT has already been read.
 * Structural toggles, fuse time and explosion radius are read here (on join).
 */
public final class CreeperHooks {
    public static final TagKey<EntityType<?>> AFFECTED = TagKey.create(Registries.ENTITY_TYPE, CunningCreepers.id("affected"));
    /** Persistent data: which values this mod set (spec 3.7), so they follow later config changes. */
    private static final String CONFIGURED = CunningCreepers.MODID + ":configured";
    private static final int VANILLA_FUSE = 30;
    private static final int VANILLA_RADIUS = 3;
    private static final Set<EntityType<?>> WARNED = ConcurrentHashMap.newKeySet();

    private CreeperHooks() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(CreeperHooks::onJoin);
    }

    private static void onJoin(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (event.getLevel().isClientSide() || !entity.getType().is(AFFECTED)) return;
        if (!(entity instanceof Creeper creeper)) {
            if (WARNED.add(entity.getType()))
                CunningCreepers.LOGGER.warn("{} is in #{} but is not a Creeper; skipped",
                        BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()), AFFECTED.location());
            return;
        }
        applyConfiguredValues(creeper);
        swapGoals(creeper);
    }

    /** Spec 3.7: config replaces vanilla values and values set by this mod; each value is flagged on its own. */
    private static void applyConfiguredValues(Creeper creeper) {
        CompoundTag data = creeper.getPersistentData();
        CompoundTag flags = data.getCompound(CONFIGURED);
        if (ConfiguredValue.applies(creeper.maxSwell, VANILLA_FUSE, flags.getBoolean("fuse_ticks"))) {
            creeper.maxSwell = CcConfig.FUSE_TICKS.get();
            flags.putBoolean("fuse_ticks", true);
        }
        if (ConfiguredValue.applies(creeper.explosionRadius, VANILLA_RADIUS, flags.getBoolean("explosion_radius"))) {
            creeper.explosionRadius = CcConfig.EXPLOSION_RADIUS.get();
            flags.putBoolean("explosion_radius", true);
        }
        if (!flags.isEmpty()) data.put(CONFIGURED, flags);
    }

    private static void swapGoals(Creeper creeper) {
        boolean alreadySwapped = creeper.goalSelector.getAvailableGoals().stream()
                .anyMatch(w -> w.getGoal() instanceof RunningSwellGoal);
        if (alreadySwapped) return;
        creeper.goalSelector.removeAllGoals(g -> g instanceof SwellGoal);
        creeper.goalSelector.addGoal(2, new RunningSwellGoal(creeper, CcConfig.RUNNING_FUSE.get()));
        boolean contact = CcConfig.CONTACT.get();
        boolean seeThrough = CcConfig.SEE_THROUGH_TARGETING.get();
        if (contact || seeThrough) {
            creeper.goalSelector.removeAllGoals(g -> g instanceof MeleeAttackGoal);
            creeper.goalSelector.addGoal(4, new CreeperChaseGoal(creeper, contact, seeThrough));
        }
        if (seeThrough) {
            // Exact class: the creeper's only one is <Player>, and its targetType is not visible from here.
            creeper.targetSelector.removeAllGoals(g -> g.getClass() == NearestAttackableTargetGoal.class);
            creeper.targetSelector.addGoal(1, new SeeThroughTargetGoal(creeper));
        }
    }
}
