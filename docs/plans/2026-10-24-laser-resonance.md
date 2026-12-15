# Laser resonance alpha.7 — approved brief and execution ledger

Authority: user-approved plan in this chat, 2026-10-24. Independent 7x7x7 chamber, six shared ports, controller at local (3,0,0); 67 frames / 144 glass / 6 ports / 1 controller. Paired 2/4/6 beams; axis ratios may permute. 5% normalized spread, base threshold, 1–8x fixed-point progress. Extra beams interfere; six input/closed controls default open. Same-source splitting allowed. Paused batches retain recipe/output/input reservations and progress across restart, reload and packed controller drops. No extra FE/HV charge and no instability explosion.

Recipes: T1 = 8 transcendent +16 diamond +4 nether star, [1], 1G, 400t. T2 =4 T1 +16 netherite ingot +4 AE singularity, [1,2], 4G, 600t. T3 =4 T2 +16 overload singularity +8 nether star, [1,2,4],16G,1200t. Each yields one. Particle fuels: duration100, input .25/.5/1P per20t; output per particle3072/4096/6144G. Controller: workstation1+deflector8+focus4+transcendent16,4MFE+512EHV.

## Baseline and constraints

- Reuse codex/matrix-six-ports, existing alpha.6 working changes are the approved baseline; do not reset or include unrelated changes in a feature-only review.
- Preserve prior build/libs artifacts by hash. No instance installation, push/tag/publish. Fresh permission required before any client/desktop use.
- DeepSeek switch checked: manual; no Harness delegation requested or dispatched.
- Pre-flight: target hook is shared with workstation; registration must become a single owner-aware dispatcher without API signature changes. Structure ownership and menu anchors must recognize the new owner before forming shared shells.
- Pre-flight: robust bulk inventory/export/packed-drop behavior already exists in workstation. Reuse its proven mechanics while keeping resonance batch state independent.

## Tasks

1. Pure math, leases, geometry: RED unit tests then GREEN.
2. Chamber registration, structure, recipe and persistent transactional batch: RED GameTests then GREEN.
3. Menu, projection, JEI, render/assets, recipes and bilingual docs.
4. Current/legacy suites, release integrity, one fresh whole-feature review, local artifacts. Window acceptance remains separately permission gated.

## Progress

- Started: inspecting baseline, no feature implementation yet.

- Task 1: math/lease RED observed in build/resonance-math-red.log and resonance-core-red.log; implemented exact BigInteger comparison and transient per-port/source MAX lease. Geometry BOM unit test added.
- Task 2: registration RED observed in build/resonance-registration-red.log, then GREEN; first full current stack passed559 tests. Specialized current suite passed572 required tests in build/resonance-specialized-third.log (still alpha.6 metadata before version bump).
- Ruling: independent copies of established workstation bulk/container/export/packed-drop mechanics keep old workstation tuning and APIs unchanged. Shared port has one owner-aware dispatcher.
- Ruling: cancel also stops the machine, preventing immediate relocking while a player withdraws material. Run resumes normal recipe selection.
- Test-fixture correction: synchronous fake unload must recreate a block entity, as a real reload does; reusing clearRemoved before AE first-ready queued an artificial duplicate node initialization.
- Task 3: two tabs, six powers, ratios and diagnostics; construction/projection/catalog, three recipes/fuels, four editable projects and bilingual guides/API implemented. Static layout 200x238 fits scale2 at854x480; window acceptance pending fresh permission.
- New regression found by inspection: inherited fluid-only selection rejects unrelated item inventory. Added dedicated RED test before removing that inherited restriction.

- Task2 final current GREEN: 575 required GameTests pass in build/resonance-current-green.log; fluid-only RED observed then restriction removed. Version verify alpha.7 passed.
- Final review Ruling: no commits were requested and the checkout includes approved uncommitted alpha4-6 baseline. Review package compares current files to the hash-verified delivered alpha6 full source ZIP instead of a misleading HEAD diff. One fresh read-only whole-feature reviewer only.

- Task4 pre-review validation: 148 JUnit tests, zero failures/errors/skips; current575 and legacy575 required GameTests passed. All six preexisting resource/manufacturing checkers and new resonance checker passed. Legacy build and sourcesJar succeeded; later resource fixes require final rebuild.
- Final reviewer: /root/review_resonance_alpha7, read-only fresh context, found two Important and zero Critical; no extra reviewer spawned. Accepted Important findings for the single TDD fix pass: cancel must clear light leases; malformed saved batch must never debit without a result or crash loading.
- Final: Ruling: window behavior was declined by reviewer because no fresh computer-use permission exists. Automated and static results will remain distinct from actual window acceptance; request permission only after artifacts are reviewable. Cost if wrong: an unverified layout/render could be misrepresented.
- Final: Ruling: cross-chunk crash database atomicity remains outside the promised normal save/restart behavior. Cost if wrong: hard-crash storage ordering cannot be guaranteed.
- Final: Ruling: older alpha6 implementations are preserved as baseline, with existing full regression suites covering compatibility. Cost if wrong: an unrelated historical bug may remain outside this feature.
- Final: Ruling: integer codec review was left to the executor; RED confirmed fractional duration truncation in build/resonance-integer-red.log. Exact 32-bit integer decoding now replaces coercing Codec.INT for resonance optical/timing fields; final GREEN still pending.

- Review fix pass RED observed: build/resonance-review-red.log,579 tests complete, four failures only: malformed snapshot, coercing integer fields, missing/wrong-typed result list, cancel stale lease. Changes: cancel clears lease; full persisted schema/transaction validation plus opaque inert raw-data fallback; exact integer codec. GREEN suite running in build/resonance-final-current.log.
- No deferred minor findings were returned. No second reviewer/re-review will be dispatched; fixes are verified by their failing regressions and full suites.

- Final: fixed cancel stale light — cancellationClearsOldLightBeforeNextRun RED→GREEN; final-current579/579, final-legacy579/579.
- Final: fixed malformed saved transactions — damagedResultListNeverConsumesInputsWithoutProduct and malformedSnapshotParametersStayCancellableAndPreserved RED→GREEN; both full stacks579/579.
- Final: fixed fractional/overflow integer coercion — recipeIntegerFieldsCannotTruncateFractionsOrOverflow RED→GREEN; both full stacks579/579. Exact integer encoding retains established JSON field names and public recipe signatures.
- Coverage completion: added explicit real FakePlayer far-frame and shared-port menu test (frame anchor distance, correct controller type, immediate invalidation), since this exact new routing was previously only covered indirectly. Final packaging suite in build/resonance-release-current.log; legacy follow-up pending.
- Integration decision follows the user's local-delivery-only scope: preserve existing codex/matrix-six-ports checkout and approved dirty baseline; do not merge, push, install, archive or discard it. No extra integration approval menu is needed for an already specified local artifact delivery.

- Release gate: final current580/580 and legacy580/580; JUnit148/148; native manufacturing/resource/version/integrity checks passed. Historical15 artifact hashes matched. Read-only review findings fixed by demonstrated RED→GREEN; no deferred minors. Window acceptance pending permission, no UI launched.

- User explicitly granted computer-use permission for alpha7. Computer-use skill used with @oai/sky, selected exact Minecraft window only. Independent clone run-client/saves/alpha27-resonance-review, original alpha24 untouched. Native client area854x480/guiScale2.
- Window findings: projection and creative auto-build217 extra blocks passed; manual64-item inserts show million-capacity tooltips; pair100k+100k works1.000x and produced exact batches; closure pauses, reopening resumes. Six actual finite-energy emitters all show100k with ratios[1,1,1] on world-only visual recipe. Default source recipes unchanged; JEI builtin T1 shows1G/400t/5%/8x, controller manufacturing4MFE/512EHV, structure1/67/144/6 total218; layer1/7 and drag rotation work. Right-click owned frame opens correct menu.
- Window RED: numeric progress147/600 was clipped to147/6 in the narrow center gap. Fixed client display to percent beside speed, exact tick count in status/bar tooltip, limited JEI arrow click region to avoid covering the progress bar. No common/server Java changed. Restart re-test pending; frozen batch Work239000 (239/600t), UP port closed before save.

- Window GREEN: restarted with fixed UI,39.8% and239/600tick fully readable; raw Work239000 preserved exactly, UP0X retained, five other ports regain fresh100k. Opening UP resumes to57.5%; cancel shows0%, input64/64/32 and output8 unchanged, all six powers0. JEI/projection/build/frame and actual6-way appearance passed.19 evidence PNGs plus two session logs and isolated fixture datapack retained. Client closed normally and prior dev-client options restored byte-for-byte.
- UI-only revalidation: test verifyReleaseVersion build sourcesJar passed; JUnit148/148. Runtime byte comparison shows only client ResonanceScreen.class and JEI SimulationJeiPlugin.class changed from the full580/580-tested stacks. Every common/server class is byte-identical. Source JAR bytes match every current Java source. No instance installation, remote publication or Git tag;15 historical artifacts still preserved.
- Integration retained as local-delivery-only; no branch merge/push or cleanup of the shared worktree. All planned implementation and acceptance work handled; final artifacts and source ZIP integrity being refreshed with evidence.
