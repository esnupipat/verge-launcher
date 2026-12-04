# Verge Launcher — Project Rules

## Scope & Architecture
- Gradle Android project lives directly at the repository root.
- Build **Phase 1 only**: Home screen, left/right edge wheel gesture, app launch via `PackageManager`, Room persistence for launch counts, Graphite theme, Geist typography, and basic settings (side, roll speed, friction, visible apps, ring duration).
- Do NOT write code, stubs, menus, or placeholders for Search, Folders, System Widgets (`AppWidgetHost`), Edit Mode, Paper theme, or cloud/sync features unless explicitly asked.
- Keep gesture state and math in pure Kotlin classes (`WheelGestureController`) with deterministic timestamps, separate from Jetpack Compose UI.

## Visual & Design System (Graphite Default)
- Colors: `#000000` background, `#EDEDEF` ink, `#8A8A8F` mute, `#1C1C1E` tile, `#2A2A2D` hairline border/dividers, `#7DB7FF` default accent.
- Radii: `13.dp` for app tiles/icon masks, `28.dp` for wheel outer edge, `22.dp` for sheets.
- Spacing & touch: `8.dp` grid (`4.dp` tight pairs), `1.dp` hairline dividers, `>= 48.dp` touch targets.
- Typography: Geist (`geist_light.ttf` for `72.sp` clock with `tnum` tabular numerals, `geist_regular.ttf` for `13–15.sp` labels/settings and `22.sp` headings, `geist_medium.ttf` for `11.sp` uppercase app labels with `0.14.em` letter spacing).
- Avoid Material 3 default elevation/shadows, heavy gradients, or default ripples (`indication = null`) on gesture/minimal surfaces; use subtle translucency + `1.dp` border + faint top highlight on overlays.

## Engineering & Bug Prevention Rules
- Use monotonic timestamps and cancellable timers; always cancel pending snap, settle, or ring-fill timers on pointer movement outside the `14.dp` dead zone, target change, horizontal swipe `> 100.dp`, or finger release.
- Never leave dead code, dummy/mock app lists in production paths, or unrequested refactors across unrelated files.
