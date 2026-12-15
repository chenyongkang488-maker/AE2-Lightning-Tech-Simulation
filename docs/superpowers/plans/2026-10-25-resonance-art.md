# Resonance seamless artwork implementation plan

> **For agentic workers:** Use superpowers:executing-plans, native implementation with one final independent review.

**Goal:** Deliver the approved continuous resonance chamber, dedicated port and three crystal assets, integrated into the existing client.

**Architecture:** A reproducible art generator creates a formed shell geometry resource and editable Blockbench source from identical cuboids. Client rendering replaces only a formed chamber's owned parts, using the existing visual registry pattern; actual blocks and all gameplay rules remain authoritative.

**Tech Stack:** NeoForge 1.21.1, Java 21, Python/Pillow asset generator, Blockbench 5.2.2 with local MCP.

**Spec:** `docs/superpowers/specs/2026-10-25-resonance-art-design.md`, approved by the user on 2026-10-25.

## Global constraints

- Scope is full resonance chamber, dedicated port and T1/T2/T3 crystals only; preserve powder-white/pink style and balance appearance/performance.
- Keep 7×7×7 template, actual six openings, interactions, inventories, recipes, IDs and public signatures.
- Preserve all delivered alpha.8 and older archives and checksum records. Do not install or publish.
- User authorized Blockbench; Minecraft window acceptance needs separate permission.
- Existing dirty worktree is the approved baseline. Snapshot before changes; no mass staging or commits of earlier work.

## Review focus

- Partial chunk availability must not hide baked parts without a visible shell.
- Old shared optical ports must hide correctly only inside the owned formed shell.
- JEI/construction views must retain physical parts and never inherit world-only suppression.
- Six opening normals and UV orientation must work for vertical ports and all controller facings.
- Generation must not overwrite recipes or regress alpha.8 physical enclosure count.

## Task 1: Art source, geometry, textures, editable projects

Files: create `scripts/generate-resonance-art.py`, `scripts/verify-resonance-art.py`, `art/resonance-art/`; adapt `scripts/generate-resonance-resources.py` only to preserve new artwork during regeneration.

- [x] Add independent assertions for shell bounds, six actual holes, continuous beam coverage, UV proportions, budgets and generated/runtime/editable parity; observe pre-implementation failure.
- [x] Create named cuboids in local centre-relative model units, with separate opaque shell and glass panes; export shared JSON geometry, textures, editable complete shell, standalone controller/port and three crystals.
- [x] Open/import the actual projects in Blockbench through its advertised MCP tools; inspect geometry and textures and export multiple real preview angles.
- [x] Run art checks and existing resonance resource checks, preserving physical assembly preview at 218 cells.

## Task 2: Client shell rendering and lifecycle

Files: create `core/ResonanceArtMesh.java`, `resonance/ResonanceShellVisuals.java`; modify `client/ResonanceRenderer.java`, `client/ReceiverShellModel.java`, `client/ClientRegistration.java`, existing client lifecycle listeners and resonance visual publication hooks. Add focused geometry/registry tests.

- [x] Write geometry tests proving six holes, bounds, winding, budget; observe failure then implement resource-backed mesh loading using the immutable existing mesh types.
- [x] Integrate client ownership publishing, matching both dedicated/old ports, token-safe removal and chunk invalidation. Keep controller physical face in its fitted bay.
- [x] Draw cached solid and glass geometry once per visible formed host, preserving crystal/material/beam effects and natural lighting. Render all controller facings consistently.
- [x] Run focused tests, compile and existing JUnit suite. Exercise lifecycle through existing receiver registry tests and inspect event routing.

## Task 3: Verification, independent review and deliverables

- [x] Run relevant resource checks, JUnit, compilation and affected GameTests where available; keep actual command output.
- [x] Package the actual dirty-baseline-relative code/resource changes for one independent final review; fix material findings and rerun affected checks.
- [x] Deliver resources, editable projects, real Blockbench previews, usage/validation notes and SHA-256 in a separate art ZIP. Verify old release files unchanged.
- [x] Ask for fresh Minecraft acceptance permission only after the implementation and preview package are concrete and reviewable.

## Ledger

- User approved the design and native implementation on2026-10-25; Blockbench and later Minecraft window use were separately authorized.
- Preserve approved dirty alpha.8 baseline and all29 historical archives; no staging, commit, merge, instance replacement or publication.
- Task1 complete: generated authority/editor geometry parity, six open tunnels, texture/UV/budget checks; native Blockbench exports6 and editor previews9.
- Task2 complete: common/server formation and optical semantics preserved; shared client ownership, air aliases, unload/reload and UV orientation integrated.
- Task3 complete:151 JUnit and current/legacy598 GameTests each passed;8 resource checks, one independent review, accepted window checks and final archive integrity passed.
- Ruling: all4 Important and1 Minor review findings fixed in one pass;24 NO_CULL panes with alpha32/255, Minecraft FaceInfo UV mapping, same air predicate and world-frustum rendering.
- Ruling: native editor export canvas re-encoded transparent RGB; restore only embedded PNG source bytes from canonical textures, leaving exported geometry unchanged.
- Window acceptance:18 accepted screenshots; four facings, six100k powers/working state, UP/DOWN materials, break/reform/legacy port, real cave_air,>135-block shell, client chunk return, JEI and same-process save/reentry passed.
- Cleanup: saved to title twice, quit via title button, client launcher exited0, no Minecraft windows remained. Original options restored byte-for-byte; temporary JEI search cleared and native IME shift reversed.
- Two lock-screen pauses required human unlocking. No app input was sent while locked. No FPS/third-party shader compatibility or second JVM launch is claimed.
