# Working agreements

## Think before you build
- Before writing code, state in 2-4 sentences what the actual problem is and what
  the smallest change is that would solve it. If you cannot name the root cause,
  keep investigating; do not patch symptoms.
- Look for an existing mechanism first: a function, config option, library
  feature, or pattern already in this repo. Search the codebase before adding
  anything new. Reuse beats new code.
- When a straightforward approach comes to mind, ask once whether a simpler
  one exists (deleting code, changing a default, using what the framework
  already provides). Prefer the solution with fewer moving parts, even if it
  is less obvious to implement. "Smallest change" means smallest inside the
  correct layer, never a shortcut into whichever class is already open.
- Keep methods small and cohesive. Use private helpers for steps at a lower level
  of abstraction within the same responsibility. Move separate responsibilities
  to their owning classes or packages.
- If there are two or more reasonable approaches with real trade-offs, name them
  briefly and pick one with a reason. Do not silently choose the first idea.
- If the user asks for a complex solution or a new dependency when a simpler
  platform alternative exists, politely push back and suggest the platform
  approach first.
- If the task is ambiguous in a way that changes the design, ask one concrete
  question instead of guessing and building a large wrong thing.

## TDD in two stages
When using TDD, split `red → green → refactor` across two stages.

1. **Red, then review.** Write a test for the agreed behavior and run it
   against the current implementation. Confirm that the failure demonstrates
   the missing behavior or bug. A compilation or environment failure alone is
   insufficient. Report **“Test ready for review”**, the test command, and the
   observed failure. Stop before changing production code. The user reruns and
   reviews the test, then explicitly asks for implementation.
2. **Green, then refactor.** After the user asks for implementation, make the
   smallest change in the correct layer that passes the reviewed test. Run it,
   refactor within scope, and run the relevant regression checks. If the
   expected behavior changes, return to the red stage for the revised test.

Honor a direct request to skip execution. Report that the test is written and
its failure remains unverified. If a meaningful test is impractical, explain
why and identify the verification that is feasible.

## What tests verify
- Behavioral tests exercise the supported entry point and assert observable
  outcomes, such as a response, state change, persisted effect, or audit event.
  Cover relevant denial, rollback, replay, and concurrency cases.
- Adapter and contract tests verify the behavior promised at the boundary,
  including the payload and failure handling where applicable.
- Architecture tests enforce structural rules such as layer dependencies and
  resource placement. Use the ArchUnit suites in ERP and Onboarding.
- Angular tests exercise user actions, visible feedback, or HTTP requests.
  Prefer Angular CDK Test Harnesses or accessible selectors.
- Behavior-preserving refactors reuse existing regression coverage. Add a test
  when it protects a specific case the existing suite misses.

## Test organization
- Name and group test classes by behavior or feature under test. One class per
  cohesive behavior.
- Split by security boundary, domain flow, and external stub when the class
  mixes them.
- Tests in a class must not depend on each other or on execution order. Each
  test sets up and cleans up its own data.
- Test method names describe the behavior and the expected outcome, not the
  method being called.

## SOLID
- **Single responsibility.** Give a class one cohesive purpose. Separate
  responsibilities that change independently, such as HTTP mapping, business
  policy, and persistence. Keep the steps of one use case together.
- **Open/closed.** When adding a variant repeatedly forces edits across unrelated
  callers or policy branches, put that variation behind a focused extension
  point. Keep an exhaustive switch when it clearly maps a closed set of states
  or outcomes in one place.
- **Liskov substitution.** Every implementation must honor the contract callers
  rely on, including accepted inputs, guarantees, failures, and side effects.
  Test shared guarantees through the common contract when implementations vary.
- **Interface segregation.** Keep interfaces focused on operations their
  consumers need. Implement every required operation. Model optional capabilities
  explicitly when a caller needs to distinguish them.
- **Dependency inversion.** Application logic owns the contracts it needs from
  replaceable infrastructure. Let adapters implement those contracts and wire
  them through constructor injection. Prefer a concrete class when it gives callers
  a stable boundary and an interface would add only indirection.

## Use the platform before adding anything
Resolve every need by walking this ladder top to bottom and stop at the first
step that works without contortions:

1. Kotlin / JVM / browser platform: Kotlin language and standard-library
   features (data and sealed classes, null safety, smart casts, and extension functions), plus JVM APIs available to the target; on browser targets, use native Web APIs, Intl, structuredClone, etc.
2. The framework's own feature: Kotlin Multiplatform and Quarkus core with its official extensions; use the browser platform directly for web UI features.
3. A dependency already declared in the Gradle build (build.gradle[.kts],
   gradle/libs.versions.toml) or in package.json.
4. If existing options are insufficient, compare a small custom solution with
   a focused dependency. Account for maintenance, integration, and verification.
   On the backend, prefer an official Quarkus extension when it fits. Name a
   proposed dependency and what it adds or replaces. Ask before adding it unless
   the user already requested that dependency.

Rules that follow from this:
- Never add utility libraries for things the JDK or the platform now does natively.
- Check Kotlin, Kotlin Multiplatform, and Quarkus versions in the Gradle build files (build.gradle[.kts], gradle.properties, gradle/libs.versions.toml) and relevant frontend dependency versions in package.json before writing code.
- Consult documentation for those exact versions (Kotlin and Quarkus
  documentation); do not rely on memory, as APIs change between releases. In a multi-module build, check both the root build and the module's own build file.
- Do not use deprecated or legacy patterns. Match what the repo already uses.
- Add Quarkus extensions with `quarkus extension add <name>` or through the
  matching `io.quarkus:quarkus-*` entry managed by the Quarkus BOM. Use the
  Gradle version catalog for other approved JVM dependencies and declare them
  in the module and scope that need them. Let the BOM supply managed versions.
- Do not wrap a framework feature in a custom abstraction just to hide it.
- If the framework way is clearly more complex than a plain alternative for this specific case, say so briefly and explain the trade-off instead of silently deviating.

## Build feedback
The build enforces structure and size limits, and the architecture tests enforce layer rules. When either fails, fix the design: extract a class or method along a real responsibility boundary. Do not shorten code by cramming statements, removing useful structure, or splitting arbitrarily just to get under a limit.
Run the architecture tests whenever you add or move classes.

## Keep the footprint small
- Create standalone summaries, extra notes, or demo scripts only when requested.
- Report unrelated findings separately and keep the diff focused on the task.
- Scratch work (experiments, debug scripts) goes to a temp location and is
  deleted before you finish. The final diff must contain only what the task needs.

## Verify, don't pad
- Run the checks relevant to the current stage and affected code before declaring backend work done. Report what ran, the result, and any checks skipped at the user's direction or blocked by the environment. For documentation-only changes, review the diff and verify new or changed references.
- Do not add defensive code (extra null checks, fallbacks) for cases that
  cannot happen given the surrounding code.

## Fix root causes
- Reproduce it.
- Fix the cause.
- A guard that only hides the crash is not a fix.

## Finish cleanly
- Before reporting done, review your own diff:
  - Does any class mix layers or responsibilities?
  - Does any method mix levels of abstraction?
  - Does any Resource contain business logic or queries, or any Service build HTTP responses?
  - Can any new function be replaced by an existing one?
  Fix issues introduced by the current diff and report unrelated findings
  separately.
- Final message: what the problem was, what you changed and why this approach, and anything you deliberately left alone. Make it detailed and explanatory.
