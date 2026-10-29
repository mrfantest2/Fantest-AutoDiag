# AutoDiag appearance implementation plan
Goal: preserve Dark and add a complete Light palette with persisted selection.
Architecture: ThemePalette holds deterministic colors; Appearance resolves preferences and native themes. Existing screens use that mapping rather than duplicated layouts.
Tech stack: native Android Java, platform themes, existing Gradle build.
Spec: docs/superpowers/specs/2026-10-29-appearance-design.md
Constraints: preserve data, TOPDON guards and default Dark; no dependency changes.
Review focus: unknown preference defaults, system-night changes, stale activities on return, chart contrast, dark dialog overrides.
- [x] Add failing ThemePalette tests for mode resolution, contrast and unchanged artwork.
- [x] Implement palette and preference-aware native theme helper; connect all activity windows and custom screens.
- [x] Expose Appearance in Garage settings and full Settings; reconnect old scanner day/night action.
- [x] Run JVM regression suite and build APK/instrumentation; record counts and checksum.
- [x] Verify theme switching and persistence on available device; update compatible S25 installation and preserve data.

Available S25 checks passed. Deck validation blocked by offline device. Evidence: docs/CP022_APPEARANCE_ACCEPTANCE.md.
