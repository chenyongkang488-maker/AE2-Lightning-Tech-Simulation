---
navigation:
  title: Laser Resonance Chamber
  icon: overload_sim:laser_resonance_chamber
  parent: overload_sim:overload-simulation.md
item_ids:
  - overload_sim:laser_resonance_frame
  - overload_sim:laser_resonance_glass
  - overload_sim:laser_resonance_port
  - overload_sim:laser_resonance_chamber
  - overload_sim:resonance_crystal_t1
  - overload_sim:resonance_crystal_t2
  - overload_sim:resonance_crystal_t3
---

# Laser Resonance Chamber

Pair 2, 4 or 6 lasers from opposing sides to make Resonance Crystals. A split beam from one emitter is allowed. Each physical port uses its strongest valid source; separate beams at one port do not add together. The chamber itself charges no FE or lightning. Emitters and matrices keep their normal costs, including when a chamber port is closed.

Build a hollow 7×7×7 shell: **1 controller, 67 Resonance Frames, 144 Resonance Optical Glass and 6 Resonance Input Ports**. With x=right, y=up, z=inward (0–6), put the outward-facing controller at (3,0,0). Use frames on edges, glass on faces and a port at each face center. Leave the entire 5×5×5 interior empty. The central crystal and converging rays are render effects. The controller supports four horizontal facings. Construction reserves the complete shell and interior; overlapping machines and unloaded chunks prevent formation. Automatic build, projection and the controller's JEI structure entry use this same template. Right-click a frame for the controller; empty-hand right-click a port for its single-slot menu.

Manufacture the controller in the Lightning Assembly Chamber: **1 High Energy Workstation +8 Deflector Matrices +4 Focus Matrices +16 Transcendent Crystals; 4,000,000 FE and 512 EHV**.

## Beam requirements

Each axis needs two opposing beams. The listed ratio can be assigned to any participating axis in any order. Divide each beam's power by its axis ratio: the minimum must meet base power, and the maximum must be within 5% of that minimum. Extra beams interfere. Scaling the whole group raises speed linearly up to 8×; it only shortens time. Power units below are FE per beam per 20 ticks.

| Result | Materials per batch | Axis ratios / base power | Base time |
|---|---|---|---|
| Crystal I ×1 | Transcendent Crystal ×8, Diamond ×16, Nether Star ×4 | [1] / 1G (two beams of 1G) | 400 ticks |
| Crystal II ×1 | Crystal I ×4, Netherite Ingot ×16, Singularity ×4 | [1,2] / 4G (pairs of 4G and 8G) | 600 ticks |
| Crystal III ×1 | Crystal II ×4, Overload Singularity ×16, Nether Star ×8 | [1,2,4] / 16G (pairs of 16G, 32G and 64G) | 1200 ticks |

The **Process** tab shows inventory, progress and speed; hover the status for the pinned recipe. The **Optics** tab shows six independent port powers and receive/closed controls, required ratios and pause reason. New chambers receive on all six ports. Hover a port for exact FE. Run/Stop pauses processing; **Cancel** clears progress, unlocks materials and stops the machine so materials can be removed before another batch starts.

Each of the six **Resonance Input Ports** holds one independent material type, default 1,000,000 items. All six slots contribute, including unlit ports. The controller provides a read-only port overview and nine product slots; it accepts no regular inputs. Materials float just inside the ports without affecting light or collision.

Craft a port shapelessly from **1 Laser Optical Port + 1 Hopper**. Right-click with materials to insert the held stack; empty-hand right-click opens the port slot. Shift transfers items, including unreserved excess. Item and fluid components remain distinct. Front/back/left/right are local to the controller facing.

Fluid containers operate before item insertion. All six ports and their menus access one shared input tank. Both tanks hold 1,024,000,000 mB. Pipes, hoppers and ME buses insert into the selected port only and cannot extract raw materials; fluid automation only fills the input tank. Collect item/fluid products at the controller. Adjacent and AE automatic output start disabled. Manual operation needs no active ME network.

## Upgrading an existing chamber

Surround one amethyst shard with eight Laser Frames or eight Laser Glass to craft eight matching dedicated blocks. This one-way recipe takes nine frame batches and eighteen glass batches, using 27 shards with five frames left over. Combine a laser optical port and a hopper to craft each input port.

Keep the controller and any dedicated input ports. Generic frames, glass and ports pause processing. Replace them manually and restore the beams to resume. The controller's withdraw-only Legacy stock view retains all nine old input slots. A running old batch completes against its old snapshot; new batches use only the six port slots. Broken ports pause processing and leave materials in the controller; packing the controller retains all inventories and the batch.

Starting a batch pins its recipe, products, required material quantities/components and progress. Reserved materials stay visible but cannot be withdrawn; excess can be withdrawn. Completion atomically consumes the pinned items/fluids and inserts products. Light loss, imbalance, stop, structural damage, full output or unloading pauses the batch. Restart and controller removal/replacement preserve the batch and inventory; a loaded machine needs fresh incoming beams. Datapack reload affects future batches. Missing target items/fluids pause and allow cancellation. No imbalance explosion is added.

## Particle consumables

Each crystal pays for **100 effective working ticks** of a Particle Constrainer. Pauses and full FE output do not spend this window.

| Consumable | Input capacity per 20 ticks | FE per particle | Efficiency |
|---|---:|---:|---:|
| Crystal I | 0.25P | 3072G | 6× |
| Crystal II | 0.5P | 4096G | 8× |
| Crystal III | 1P | 6144G | 12× |

All ingredients belong to Minecraft or required dependencies. No optional mod, wavelength, phase or pulse-timing system is required.

## Reading the lights

Idle strips glow faintly. During processing, lit segments move inward on powered faces. Pausing stops the motion and closing a port turns off that face. A pink diamond marks idle and custom non-crystal recipes. A pinned crystal remains visible through pauses until completion or cancellation.
