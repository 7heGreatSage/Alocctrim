# AllocTrim (Fabric 1.21.11)

A mixin-heavy Minecraft Fabric performance mod targeting **1.21.11** (Java 21, official Mojang mappings) that replaces temporary object allocations inside entity AI, block collision checks, and redstone/physics loops with thread-local reusable mutable objects and primitive math, while culling unnecessary entity ticks for distant mobs.

## Subsystems & Mixins

| Subsystem | Mixin Classes | What It Optimizes |
| :--- | :--- | :--- |
| **Entity AI** | `GoalSelectorMixin`, `LookControlMixin`, `PathNavigationMixin`, `NearestAttackableTargetGoalMixin` | Eliminates temporary `Vec3` math in look angles, avoids extra collection iterations in running goals, staggers target AABB scans by entity ID, and throttles distant path recomputations. |
| **Block Collisions** | `BlockCollisionsMixin`, `EntityCollisionMixin`, `ShapesMixin` | Uses thread-local `BlockPos.MutableBlockPos` and primitive integer bounds to fast-path all-air inside-block checks and short-circuit near-zero collision deltas. |
| **Redstone & Physics** | `DefaultRedstoneWireEvaluatorMixin`, `CollectingNeighborUpdaterMixin`, `RedStoneWireBlockMixin`, `EntityPushMixin`, `LivingEntityPhysicsMixin` | Tracks visited/neighbor positions via packed `long` coordinates in a reusable open-addressing `LongHashSet`, caches `Direction[]` arrays, uses `MutableBlockPos`, and rejects non-overlapping entity pushes with primitive distance-squared math. |
| **Distant Tick Culling** | `ServerLevelEntityTickMixin`, `MobTickMixin` | Culls non-essential mob ticks and `serverAiStep()` beyond configurable player distance tiers (`near=32`, `mid=64`, `far=112`) while preserving bosses, named/tamed/leashed mobs, raiders, vehicles, and mobs targeting players. |

## Build Instructions

Requires **JDK 21** and internet access for Gradle to resolve Fabric dependencies.

```bash
./gradlew build
```

The compiled JAR will be output to `build/libs/alloctrim-1.0.0.jar`.

## Runtime Commands

Requires operator permission level 2:
- `/alloctrim stats` — displays lock-free counters for avoided allocations, fast-path hits, redstone dedups, skipped AI checks, and culled distant ticks.
- `/alloctrim reset` — resets all counters.
- `/alloctrim reload` — reloads distance tiers and tick intervals from `config/alloctrim.json` (mixin module enable/disable toggles apply on restart).

## Configuration (`config/alloctrim.json`)

Generated automatically on first launch. Includes per-subsystem mixin toggles (`enableAiOptimizations`, `enableCollisionOptimizations`, `enableRedstoneOptimizations`, `enablePhysicsOptimizations`, `enableDistantTickCulling`), distance thresholds (`nearDistance`, `midDistance`, `farDistance`), tick intervals (`midTickInterval`, `farTickInterval`, `veryFarTickInterval`), and entity exemption rules.

## Notes on Mappings & Compatibility

- Uses **official Mojang mappings** (`loom.officialMojangMappings()`) as recommended by Fabric for Minecraft 1.21.11.
- Compatible with Fabric Loader `>=0.18.1` and Fabric API `0.141.7+1.21.11`.
- Optional `@Redirect` injectors in `RedStoneWireBlockMixin` and `LivingEntityPhysicsMixin` set `require = 0` to remain graceful alongside mods such as Lithium or Alternate Current.
- You can disable individual modules in `config/alloctrim.json` if a conflict occurs with another optimization mod.
