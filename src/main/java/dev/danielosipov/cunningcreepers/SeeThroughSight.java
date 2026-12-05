package dev.danielosipov.cunningcreepers;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Extended sight (spec 3.4): vanilla sight, or an eye-to-eye ray that ignores blocks in
 * {@code #cunningcreepers:see_through}. Tinted glass is excluded when {@code see_through.tinted_glass} is off.
 */
public final class SeeThroughSight {
    public static final TagKey<Block> SEE_THROUGH = TagKey.create(Registries.BLOCK, CunningCreepers.id("see_through"));
    private static final TagKey<Block> TINTED_GLASS =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", "glass_blocks/tinted"));
    /** Same cut-off as {@code LivingEntity#hasLineOfSight}. */
    private static final double MAX_DISTANCE = 128.0;

    private SeeThroughSight() {}

    /** Vanilla sight (cached per tick by {@code Sensing}) or the see-through ray; tinted glass toggle read live. */
    public static boolean sees(Mob looker, Entity target) {
        if (looker.getSensing().hasLineOfSight(target)) return true;
        if (target.level() != looker.level()) return false;
        Vec3 from = new Vec3(looker.getX(), looker.getEyeY(), looker.getZ());
        Vec3 to = new Vec3(target.getX(), target.getEyeY(), target.getZ());
        return to.distanceTo(from) <= MAX_DISTANCE
                && clearRay(looker.level(), from, to, CollisionContext.of(looker), CcConfig.SEE_THROUGH_TINTED.get());
    }

    /** True if no block outside the see-through tag lies between {@code from} and {@code to} (no fluids, like vanilla). */
    public static boolean clearRay(Level level, Vec3 from, Vec3 to, boolean tintedSeeThrough) {
        return clearRay(level, from, to, CollisionContext.empty(), tintedSeeThrough);
    }

    private static boolean clearRay(Level level, Vec3 from, Vec3 to, CollisionContext ctx, boolean tintedSeeThrough) {
        return level.clip(new SeeThroughClip(from, to, ctx, tintedSeeThrough)).getType() == HitResult.Type.MISS;
    }

    private static boolean isSeeThrough(BlockState state, boolean tintedSeeThrough) {
        return state.is(SEE_THROUGH)
                && (tintedSeeThrough || !(state.is(TINTED_GLASS) || state.is(Blocks.TINTED_GLASS)));
    }

    /** Vanilla's collider clip, but see-through blocks have no shape. */
    private static final class SeeThroughClip extends ClipContext {
        private final boolean tintedSeeThrough;

        SeeThroughClip(Vec3 from, Vec3 to, CollisionContext ctx, boolean tintedSeeThrough) {
            super(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, ctx);
            this.tintedSeeThrough = tintedSeeThrough;
        }

        @Override
        public VoxelShape getBlockShape(BlockState state, BlockGetter level, BlockPos pos) {
            return isSeeThrough(state, tintedSeeThrough) ? Shapes.empty() : super.getBlockShape(state, level, pos);
        }
    }
}
