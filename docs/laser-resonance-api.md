# Laser resonance API / 激光共振数据接口（0.2.3-alpha.2）

The internal namespace remains `overload_sim`, Java package `dev.overloadsim`. Existing `LaserExtensions.TargetContext` constructors and workstation APIs are unchanged. The workstation uses `laser_optical_port` and the chamber uses `laser_resonance_port`. Each target validates its own structure ownership. No extra FE/HV/EHV debit occurs in the chamber.

## Recipe schema

Place JSON in `data/<namespace>/recipe/<id>.json`. Counted ingredients, item components and fluid components use the established MC/NeoForge ingredient/stack codecs. There may be up to nine input ingredients and one item result; item and fluid output can be combined. At least one input (item/fluid) and one output is required. Invalid JSON/registry components do not create a fallback recipe.

```json
{
  "type": "overload_sim:laser_resonance",
  "inputs": [{"ingredient": {"item": "minecraft:iron_ingot"}, "count": 2}],
  "results": [{"id": "minecraft:gold_ingot", "count": 1}],
  "inputFluid": {"id": "minecraft:water", "amount": 1000},
  "resultFluid": {"id": "minecraft:lava", "amount": 500},
  "axis_ratios": [1, 2],
  "base_power": "4GFE",
  "duration_ticks": 600,
  "tolerance_percent": 5,
  "max_speed": 8,
  "priority": 0
}
```

- `inputs`, `results`, `inputFluid`, `resultFluid` are optional subject to the nonempty input/output rules above. `results` holds at most one stack, using the existing counted processing schema.
- `axis_ratios`: 1–3 positive integers. All axis combinations and permutations are tried; two ends of an axis share its assigned ratio.
- `base_power`: positive exact energy string (`FE`, `kFE`, `GFE`, `PFE`). Every `base_power × ratio` must be ≤1P FE, the existing single-beam ceiling.
- `duration_ticks`: integer 1–1,000,000. `tolerance_percent`: integer 0–25, default 5. `max_speed`: integer 1–8, default 8. `priority`: integer, default 0.
- Compare all active `power / ratio` values using integer cross products. Minimum ≥ base; maximum×100 ≤minimum×(100+tolerance). Fixed progress scale 1000; floor(minimum/base×1000), capped at max_speed×1000. Completion discards surplus work. No parallel execution.
- Candidate order: priority descending, number of axes descending, recipe ID ascending. A candidate must fit available materials, fluids, outputs and live optics. A pinned batch ignores subsequent recipe/datapack changes.

## Ownership and receipts

`ResonanceStructure.template(controller,facing)` is the authoritative 343-cell map for formation, construction, projection and JEI. Four horizontal facings only. `ResonanceStructureIndex` owns air cells as well as shell cells; all existing multi-block validators and automatic construction reject another chamber's claims.

`ResonanceChamberBlockEntity.port(Direction)` returns an exact world-normal face center. `receiveLaserAt` only accepts that real port, exterior-to-interior normal and enabled receive bit. Each machine belongs to one Level, so receipts are isolated by world, port, root position and UUID. A port uses MAX across valid sources. `refresh=true` replaces a same-source lease downward as well as upward; `releaseLaserAt` clears only the corresponding source and port. Existing 22-tick expiry applies. Stop, closure, invalidation and any member chunk unloading clear the affected receipts. Receipts never enter persistent or packed machine NBT; visual packets are transient.

## Fixed transaction and storage

Six local-face inputs and nine outputs carry count-one prototypes plus separate integer quantities, default 1,000,000 per cell. Each tank holds 1,024,000,000 mB. Controller automation exposes only nine output slots and one extraction-only product tank. Each real owned port exposes one insertion-only item slot and the shared fill-only input fluid tank. Manual single-port menus can recover unreserved excess items/fluids. Component-bearing stacks remain distinct. Exports use the workstation's established adjacent/AE transaction pattern, with independent toggles defaulting to false. ME availability is not a processing precondition.

Machine NBT `Resonance` includes `Enabled`, `InputMask` (Direction ordinal bits, default 63), buffers, tanks and optional `Batch`. Batch stores fixed recipe ID, slot `Debit`, exact prototype components, results, fluids, ratios, base power, duration, tolerance, maximum speed and `Work` (scale 1000). Reserved quantities cannot be removed through menu/container access; excess remains accessible. No material is consumed until all final material/space/optical/structure checks pass and both cloned buffers and tanks can be committed together. Single server game-time guard prevents duplicate advancement. Structure failure pauses without resetting the batch.

Cancellation removes the snapshot/reservations, clears progress and disables processing to prevent immediate relocking. It does not refund upstream lasers. Controller drops use packed machine data, preserving inventory and batch. Missing or malformed saved results/parameters preserve raw NBT as an inert, cancellable snapshot; they never settle an empty-output transaction or prevent the controller from loading. Normal save/restart is supported; this does not claim database-level cross-chunk crash atomicity.

## Resources and fuel

Controller: `overload_sim:laser_resonance_chamber`. Crystals: `resonance_crystal_t1`, `resonance_crystal_t2`, `resonance_crystal_t3`. Particle conversion JSON uses the existing `particle_conversion` listener, 100 effective ticks, input capacity .25/.5/1P and FE per particle 3072/4096/6144G. No optional mod is needed.

Run `scripts/generate-resonance-resources.py` for processing, fuels, construction parts and art. Use `scripts/generate-resonance-art.py` to rebuild just the models and textures. Controller assembly is in `scripts/manufacturing_recipes.py`. Editable Blockbench projects embed matching textures under `art/blockbench/`. Runtime shape, quantities and assets are checked by `scripts/verify-resonance-resources.py`, JUnit and GameTests. Windowed visual acceptance is recorded separately and requires permission.

## Port input and migration from earlier chambers

Use 67 `laser_resonance_frame`, 144 `laser_resonance_glass` and 6 `laser_resonance_port` around one controller. Only these dedicated parts form the chamber. The generic port target serves the workstation exclusively. Replace legacy parts by hand. Old machines retain both input buffers, outputs, tanks, locked amounts and work. Restoration requires new beam receipts.

The client receives `TargetTier` from the pinned result (0 for idle, missing or custom non-crystal output). Strip motion is client-side only, with local faces mapped to the world input mask. No dynamic light blocks are created.

`portFace(int)` maps local indexes 0..5 to world DOWN/UP/FRONT/BACK/LEFT/RIGHT; `portSlot(BlockPos)` is its inverse for real port positions. `port(Direction)` still consumes world normals. `ResonanceBuffer` retains its default nine-slot constructors and adds `(int slots,Runnable changed)` plus `size()`. Six- and nine-slot batches round-trip through the same recipe and snapshot interfaces; recipe JSON remains unchanged, including up to nine ingredient predicates if they can share six stack types. Impossible seven-kind recipes report input capacity rather than silently idling.

Machine NBT `InputLayoutVersion=2`, `Inputs` (six local slots), `LegacyInputs` (old nine slots), `LegacyBatch` (which buffer the pinned snapshot reserves). Missing version migrates all `Inputs` to LegacyInputs exactly once. Old pinned transactions continue with nine debit/prototype entries; new transactions use six. The compatibility view only withdraws unlocked old goods; it never feeds a new recipe or accepts new insertion. Input fluids retain the old shared tank. Packed controllers carry both buffers and the flag, without light receipts.

Port capabilities capture controller object/UUID and position; every operation revalidates world ownership, loaded chunks and the real port. Formation/release invalidate capability caches. Single-port menu sessions capture an immutable allowed slot and clicked distance anchor; controller clients cannot write previews or input fluids, and port clients cannot select another slot or extract products.
