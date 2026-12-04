# Minimal Launcher: Design and Function Plan (v2)

Status: planning document. Nothing is built from this yet. It supersedes `minimal-launcher-design-spec.md` where they differ, and it extends that spec with search, folders, widgets, editing, and a roadmap that can keep growing.

---

## 1. Purpose

Minimal Launcher turns the phone's home screen into a quiet surface. Almost everything you see is wallpaper and time. Apps appear only when you ask for them, and one gesture gets you to any app quickly.

The launcher should feel calm, fast, and deliberate. It should never feel like a feed, a dashboard, or a showcase.

## 2. Design principles

1. **Quiet by default.** The home screen shows the time, the date, and nothing else. Every additional element must earn its place.
2. **Reach, then choose.** Opening an app takes one continuous motion: reach to the edge, move to the app, hold to confirm. Nothing needs a second tap.
3. **Motion explains.** Every animation shows what changed: a list moving, a choice locking in, a countdown filling. Nothing animates for show.
4. **Depth through light, not decoration.** Layers are separated by subtle translucency and edge highlights, not by shadows, gradients, or illustrations.
5. **Consistency over novelty.** One corner-radius scale, one type scale, one spacing grid, one accent color. Repetition is what makes minimal design feel finished.

## 3. Inspiration, and the line we don't cross

We take ideas from well-known modern systems, but we design our own visual language.

**Ideas we borrow (general design principles, not protected expression):**
- A search surface that appears from the top of the screen and goes away with a flick.
- A list of apps where items closer to the current selection are larger and more opaque.
- Layered panels: content sits on top of the wallpaper with a soft material.
- Spring-based motion that feels physical but never bounces playfully.
- Large, quiet type for the clock; small, precise type for labels.
- Haptic ticks as a way to confirm selection.

**What we do not reuse:**
- Any company's logos, icons, wallpapers, system fonts, or sounds.
- Exact proportions, shapes, or layouts that identify another product. We choose our own radii, sizes, and spacing values.
- Names that refer to another product's features.
- Vocabulary that is specific to one company's products.

**Our own choices, stated explicitly:**
- Typeface: Geist (open source, SIL Open Font License).
- Corner radii: 13 dp for tiles, 28 dp for the wheel's outer edge, 22 dp for sheets. Not a continuous-curve shape.
- Icons: our own glyph set, or the user's installed app icons, never ours copied from elsewhere.

*Note: this section reflects design intent. For any product release, a qualified person should review trademark and trade dress before launch.*

## 4. Screens

### 4.1 Home
- Time (large, light weight) and date (small, muted), centered in the upper third.
- A thin handle on the right edge at 63% of screen height, showing where the wheel lives.
- Wallpaper is either solid graphite (default) or a user-chosen image, shown dimmed.
- No dock, no grid, no notifications on the home surface.

### 4.2 The wheel (primary interaction)
Behavior is taken from the working carousel in the original app, so it's proven:
- Touch down on the edge zone. The strip slides in from the edge (about 140 ms).
- A 14 dp dead zone around the touch-down point keeps small movements still.
- Finger distance drives the list up to 100 dp. Beyond that, the list keeps moving at a speed that rises with distance, capped.
- Apps closer to the target line are larger and more opaque; distant apps shrink and fade, forming a gentle arc.
- When the finger rests for 0.12 s, the nearest app snaps onto the target line.
- While an app sits on the target and the list is at rest for 0.5 s, a ring fills over the configured duration (default 0.7 s). When full, the app opens.
- Lifting the finger before the ring completes cancels the launch.
- Moving more than 100 dp sideways dismisses the wheel without launching.
- Light haptic tick when the target app changes.

Settings adjust roll speed, friction, visible apps (3, 5, or 7), ring duration, side (right or left), and reverse direction.

### 4.3 Search
- Opened by a downward pull from the top edge of the home screen (proposal, to confirm).
- A single field appears at the top, with results listed below as plain rows.
- Results show apps first, then folders, then contacts or settings when those integrations exist later.
- The search field keeps focus; a second downward pull or tapping outside closes it.
- If nothing matches, the row offers "Search the web" as the last item.

### 4.4 Folders
- A folder appears as one item on the wheel, styled like an app tile with a small grid preview inside.
- Selecting a folder (holding on it) opens a second, smaller wheel listing its apps, using the same mechanics.
- Folders are created by dragging one app onto another in edit mode. Names default to the first app's category, and the user can rename.

### 4.5 Widget panel
- Reached by a horizontal swipe from the home screen (proposal, to confirm).
- Hosts widgets from other apps using the system widget picker. We do not design widgets ourselves.
- Widgets sit in a single column with consistent margins. Each widget keeps its own look.
- The panel is off by default. Users who don't add widgets never see it.

### 4.6 Edit mode
- Entered by holding on empty space or using the settings screen.
- Apps and folders can be reordered, pinned to the top of the wheel, hidden, or moved into folders.
- Exit with a single "Done" control at the top.

### 4.7 Settings
Grouped in one scrollable sheet with plain rows and hairline dividers. No nested menus deeper than two levels.

- **Gesture:** side, hold delay, roll speed, friction, visible apps, ring duration, reverse direction.
- **Appearance:** theme (Graphite default, Paper), accent color, wallpaper, clock style, show date.
- **Apps:** ordering (launch count by default, manual pinning), hidden apps, folders.
- **Widgets:** panel on or off, add or remove widgets.
- **Accessibility:** reduce motion, reduce transparency, haptic strength or off, larger text, TalkBack behavior.
- **About:** version, licenses, and open-source credits.

## 5. Visual system

### 5.1 Color (Graphite, default)
| Token | Value | Use |
|---|---|---|
| background | `#000000` | Base under wallpaper |
| ink | `#EDEDEF` | Primary text |
| mute | `#8A8A8F` | Secondary text, handle |
| tile | `#1C1C1E` | App tile fill |
| line | `#2A2A2D` | Tile border, dividers |
| accent | `#7DB7FF` (default) | Ring, selected states |

Accent choices in Settings: Ice blue `#7DB7FF` (default), Mint `#6EE7B7`, Amber `#F5B85C`, Rose `#F28BA8`, Violet `#A99BFF`.

Paper (light) theme swaps these tokens for a light background, dark ink, and matching tile and line colors. Each theme keeps WCAG AA contrast for text.

### 5.2 Type
- Geist Regular and Medium. Geist Light only for the clock.
- Clock: Light, 72 sp on phones.
- App names: Medium, 11 sp, uppercase, letter-spacing 0.14 em.
- Labels and settings text: Regular, 13 to 15 sp.
- Headings: Regular, 22 sp.

### 5.3 Shape and spacing
- Spacing grid: 8 dp, with 4 dp for tight pairs.
- Touch targets: at least 48 dp.
- Corner radii: 13 dp tiles, 22 dp sheets, 28 dp wheel outer edge.
- Hairline dividers: 1 dp at the `line` token.

### 5.4 Materials
- The default look is flat and dark. No blur is needed for the core experience.
- Where a panel sits over wallpaper (wheel, search, widget panel), it uses a translucent fill plus a 1 dp border and a faint top highlight. This is the "glass" feel, and it costs very little.
- On devices or settings where translucency is reduced, the same panels use the opaque token instead.

### 5.5 Iconography
- App icons are the user's own installed icons, shown in a consistent square mask.
- Launcher UI uses a small set of simple line glyphs we draw ourselves: settings, search, add, done, and close.

## 6. Motion

| Motion | Spec |
|---|---|
| Strip reveal | 140 ms, ease-out |
| Strip collapse | 180 ms, ease-in |
| List follow | Direct, tied to finger |
| List snap | Spring, medium stiffness, no bounce |
| Snap delay | 120 ms of stillness |
| Settle before ring | 500 ms |
| Ring fill | Configured (default 700 ms), linear |
| Haptic tick | One per target change |
| Search reveal | 200 ms, ease-out, drops from top |
| Folder open | 180 ms, scale from the folder tile |
| Launch | Strip fades (150 ms) as the app opens |

When "reduce motion" is on, reveals become immediate, the ring shows as a static fill, and snapping is instant.

## 7. Behavior and data

- **Ordering:** by launch count (highest first) by default. Each app's count is stored locally.
- **Pinned items:** appear first, in the user's order, regardless of count.
- **Hidden items:** removed from the wheel and search, still installed.
- **Storage:** Room (SQLite), local only. No accounts, no sync, no server.
- **Permissions:** none required for the core experience. Each optional feature asks for its own permission when first used.

## 8. Performance budget

- Cold start to home: under 600 ms on a mid-range device.
- Wheel open to first frame: under 100 ms.
- Frame rate during scroll and snap: 60 fps on mid-range hardware.
- No blur during scrolling. Any blurred background is computed once and cached.
- App list is bound to a small pool of rows, not one view per app.
- Icons are cached at display size.

## 9. Accessibility

- All text meets WCAG AA contrast on every theme.
- Every control has a TalkBack label. The wheel announces the target app's name when it changes.
- Touch targets are at least 48 dp.
- Text scales with system font size.
- Reduce motion, reduce transparency, and haptic strength are independent settings.
- The gesture has a non-gesture alternative: search (section 4.3) opens any app by name.

## 10. Roadmap

Each phase is a stopping point that is useful on its own.

**Phase 1: Core**
- Home screen, the wheel with the behavior in section 4.2, launch counts, Graphite theme, Geist, settings for side and roll.

**Phase 2: Find and organize**
- Search, folders, pinning and hiding, edit mode.

**Phase 3: Personalize**
- Paper theme, accent choices, wallpaper, clock style, reduce motion and transparency settings.

**Phase 4: Widgets**
- Widget panel hosting system widgets.

**Phase 5: Device behavior**
- Notifications, rotation, default-launcher setup, and other system behavior, decided with you later.

**Future (not scheduled)**
- Most-used view, quick actions on long-press, shortcuts, backup and restore, and any feature you add to this plan.

## 11. Open questions

1. Should search open from a downward pull (proposed) or from a tap on the clock?
2. Should the widget panel open from a horizontal swipe (proposed) or from the bottom edge?
3. Should folders open as a second wheel (proposed) or as an expanded panel?
4. Should "Search the web" appear in search results by default, or only when the user turns it on?
5. Is the Paper theme needed at launch, or should it wait until Phase 3?

## 12. Change log

- v2: Full design and function plan. Adds search, folders, widget panel, edit mode, performance budget, and the roadmap. Wheel behavior follows the working carousel in the original code.
- v1: Design spec (see `minimal-launcher-design-spec.md`).
