# GODEZ Mobile Editor

## Goal

Make the existing Godot-based GODEZ 2D editor comfortable to use on Android touchscreens. This is a touch-first interaction layer for the existing editor, not a separate editor and not a replacement for Godot's scene, input, rendering, or editing systems.

## Interaction principles

- Preserve mouse, keyboard, stylus, and desktop workflows.
- Use the same editor actions and undo/redo history as the desktop editor.
- Do not steal touches from controls, text fields, popups, or draggable handles.
- Prefer direct manipulation on the 2D canvas, with predictable gesture ownership.
- Keep the gesture path lightweight: no per-frame allocations and no unnecessary canvas redraws.

## 2D canvas gestures

| Gesture | Action |
| --- | --- |
| One-finger drag on empty canvas | Pan the 2D workspace |
| One-finger drag on a selectable object | Move/select it using the existing editor tool |
| Two-finger drag | Pan the workspace |
| Two-finger pinch | Zoom around the midpoint between the fingers |
| Double tap on empty canvas | Reset/fit view only if it can be done without conflicting with object editing |
| Tap | Select using the existing selection rules |

Gesture arbitration must be explicit. A second touch may promote an active canvas pan to a two-finger pan/pinch, but must never convert an in-progress object transform into a camera gesture. Touches that begin on UI controls remain owned by those controls.

## Motion and responsiveness

- Apply touch deltas in screen-space pixels and convert through the canvas transform.
- Anchor pinch zoom at the gesture midpoint so the point under the fingers remains stable.
- Use a bounded zoom range and clamp the canvas offset to safe numeric limits.
- Optional inertial panning should use elapsed frame time, exponential velocity decay, and a small stop threshold.
- Cancel inertia immediately when a new touch, editor modal, focus change, or scene switch begins.
- Avoid hard-coded 60 FPS assumptions. The editor should update from the engine frame delta and remain smooth on 60 Hz, 90 Hz, and 120 Hz displays when the device and build can sustain them.
- Performance target: stable frame pacing, with 60 FPS as the baseline target; higher refresh rates are opportunistic, not guaranteed.

## Mobile layout direction

- Provide a compact, thumb-reachable top action bar for Run, Undo, Redo, Save, and Add Node.
- Keep the scene tree and Inspector available as collapsible panels rather than permanently consuming canvas width.
- Use touch targets sized for fingers and retain keyboard shortcuts when a hardware keyboard is connected.
- Keep the 2D canvas as the primary work surface in portrait and landscape layouts.
- Use safe-area insets and avoid placing critical controls against display cutouts or system gesture edges.

## Adaptive screen sizing and responsive layout

The editor must adapt to the available Android window in density-independent units. Never size the whole UI from raw physical pixels, a hard-coded device model, or a single assumed aspect ratio.

### Window classes

Choose layout from the current usable window width in dp (after system insets), and recalculate whenever the window size, orientation, split-screen state, or display configuration changes.

| Usable width | Layout class | Required behavior |
| --- | --- | --- |
| Below 360 dp | Extra-compact | Canvas-first; one compact action row; panels open as full-height sheets; hide nonessential labels before shrinking touch targets |
| 360–599 dp | Compact | Phone layout; collapsible scene tree and Inspector; one panel open at a time; canvas remains the main area |
| 600–839 dp | Medium | Two-pane layout where practical; collapsible side panel; keep primary actions visible |
| 840 dp and above | Expanded | Three-pane editor may be shown when each pane meets its minimum width; otherwise collapse the least-used pane |

These are layout breakpoints, not supported-device limits. The layout must continue to work below and above them.

### Dimension tokens

Use these as starting design tokens, then verify them on real devices:

- Minimum interactive target: 48 × 48 dp. Prefer 52–56 dp for frequently used mobile actions.
- Toolbar: 56 dp high in compact layouts; allow 64 dp when labels or system insets require it.
- Standard spacing: 8 dp; section spacing: 12–16 dp; outer content padding: 12 dp compact and 16 dp medium/expanded.
- Compact side sheet: full usable width on narrow phones. On wider windows, target 280–320 dp and never cover the canvas permanently.
- Scene tree / Inspector expanded pane: target 240–300 dp each; do not force both open if the remaining canvas would become unusably narrow.
- Body text: 14–16 sp; secondary labels: 12–14 sp; important action labels: at least 14 sp.
- All text uses sp and respects Android font scaling. All layout dimensions use dp and respect display density.

### Portrait behavior

- Keep the 2D canvas visible as the central work surface.
- Place the primary actions in a reachable top or bottom action bar, accounting for status/navigation bars and display cutouts.
- Open Scene Tree, Inspector, and other secondary tools as dismissible sheets or drawers.
- Do not stack several permanent toolbars if that leaves too little canvas height.
- When the keyboard opens, resize or pan the editor content so the active field remains visible; never cover text fields with the keyboard.

### Landscape behavior

- Use the additional width for a canvas plus one or two side panels only when minimum pane widths are satisfied.
- Put secondary actions in compact toolbars; keep the canvas from being squeezed between fixed-width panels.
- Respect left/right system gesture insets and display cutouts.
- Preserve the selected node, zoom, canvas position, and open project when rotating.

### Safe areas, scaling, and accessibility

- Apply system window insets to the outer editor layout; do not manually assume a particular notch, camera cutout, status bar, or navigation mode.
- Keep interactive controls outside system gesture exclusion zones unless a deliberate platform-approved interaction requires otherwise.
- Reflow rather than clip when the user increases font size or display size.
- Support right-to-left layout direction and Arabic text without reversing icon artwork or corrupting code-editor text direction.
- Avoid fixed-height text containers; allow labels to wrap or move into tooltips/secondary panels.
- Ensure dialogs and menus fit within the usable window and can scroll when content exceeds it.

### Runtime adaptation rules

- Base all decisions on the current usable window dimensions and density, not a one-time startup measurement.
- Recompute layout on resize, rotation, split-screen, freeform window changes, keyboard appearance, and display scaling changes.
- Use anchors, containers, size flags, and minimum/maximum constraints instead of absolute screen coordinates.
- Preserve editor state while rearranging controls; responsive changes must not recreate or discard the open scene.
- Avoid stretching the UI uniformly to fit. Reflow panels and controls while preserving touch-target and typography sizes.

### Device validation matrix

Before calling the mobile layout complete, test at minimum:

1. Narrow phone window below 360 dp.
2. Typical phone window from 360 to 599 dp.
3. Large phone / small tablet window from 600 to 839 dp.
4. Tablet or expanded window at 840 dp and above.
5. Portrait and landscape for each available class.
6. System font/display scaling at default and enlarged settings.
7. Gesture navigation and three-button navigation.
8. Notched/cutout display, split-screen, and software keyboard open.

A device class is not considered validated merely because the editor launches; check clipping, overlap, scrolling, touch-target reachability, and preservation of canvas/editor state.

## Implementation sequence

1. Inspect the current 2D canvas editor input path and Android editor startup/layout path on the active GODEZ branch.
2. Add a small, explicit touch gesture state machine to the existing 2D canvas editor.
3. Add midpoint-anchored pinch zoom and two-finger pan without changing desktop mouse behavior.
4. Add optional inertial panning with frame-time-based decay and cancellation rules.
5. Add mobile panel layout and thumb-sized toolbar controls.
6. Add regression tests or reproducible manual test cases for touch, mouse, stylus, and mixed input.
7. Build and run the Android editor before treating the feature as complete.

## Acceptance checks

- One-finger canvas pan does not activate when the touch starts on a UI control.
- Object dragging remains object dragging; it is not hijacked by canvas navigation.
- Two-finger pan and pinch can be combined without a jump when the second finger lands.
- Pinch zoom remains centered on the fingers' midpoint.
- Releasing the fingers stops direct movement; inertia, when enabled, decays smoothly and can be interrupted immediately.
- Mouse and keyboard editing behave as before.
- The editor remains usable in portrait and landscape orientations.
- No fixed frame-rate promise is made; frame pacing is measured on real Android devices.

## Clear actions and universal shortcuts

GODEZ must make common actions visible without turning the whole editor into a wall of buttons. Every editor action should remain discoverable through a consistent shortcut system, while the main workspace shows only the actions relevant to the current context.

### Always-visible quick actions

Keep a compact, touch-friendly action bar with:
- **Add**: add a node or resource appropriate to the current context.
- **Select / Move**: return to the standard 2D selection and transform tool.
- **Undo** and **Redo**.
- **Save**.
- **Run** and **Stop**.
- **Import**: open the Android quick asset import flow on Android.
- **Search actions**: open the command/shortcut search.

Do not place every editor command on the main toolbar. Advanced actions remain available through contextual menus, the command search, or the relevant dock.

### Universal command search

Provide one searchable command palette that can find every registered editor action, including actions contributed by editor plugins when available.

- Search by action name, common synonym, or shortcut.
- Show the action's current keyboard shortcut beside its name.
- Activating a result executes the same command as its existing menu item or shortcut; do not create duplicate implementations.
- Group results by context (Scene, 2D Canvas, Nodes, Files, Animation, Audio, Project, Editor).
- Include recent actions and user-pinned favorites near the top.
- Support touch selection, hardware keyboard navigation, and an Escape/back action to close.
- If a command is unavailable in the current context, explain why or show it disabled rather than silently omitting it.
- Never advertise a command that the current 2D-only build cannot execute.

### Shortcut coverage and customization

- Every registered editor action must expose its shortcut, if one exists, in the command palette and the relevant menu or contextual action.
- Actions without a default shortcut must still be searchable and may be assigned a user shortcut.
- Preserve Godot's existing default keyboard mappings wherever possible; do not arbitrarily remap desktop workflows.
- Provide a central **Editor > Shortcuts** settings page to search, assign, reset, and detect conflicting shortcuts.
- Display shortcuts in menu labels and command search results when a hardware keyboard is connected.
- On touchscreen-only devices, provide equivalent tappable quick actions and the searchable command palette; do not require a physical keyboard.
- Support external keyboards and common modifier keys without changing text entry behavior in code editors or text fields.
- Resolve conflicts explicitly and provide a clear reset-to-default action.

### Contextual quick-action strip

When an object, node, file, or animation is selected, show a small strip of relevant actions for that selection (for example rename, duplicate, delete, attach script, or open). The strip must:
- Change with the current selection and active editor.
- Use clear text labels or familiar icons with accessible tooltips.
- Keep destructive actions visually separated and require confirmation where appropriate.
- Never replace the full Inspector or remove advanced properties.
- Remain collapsible so the 2D canvas keeps enough space.

### Acceptance checks

- A beginner can find a command by typing part of its name without knowing which menu contains it.
- Every action registered by the editor or an enabled editor plugin is searchable; unavailable 3D-only commands are not exposed as working actions.
- Existing keyboard shortcuts continue to work unless the user changes them.
- Shortcut conflicts are detected before saving a new mapping.
- Common actions can be completed by touch without opening deep menus.
- The main toolbar remains compact and does not attempt to display every command at once.

## Android quick asset import

The mobile editor should provide a prominent **Import / Restore files** action that opens Android's system Storage Access Framework picker instead of asking the user to leave GODEZ and manually move files with a separate file-manager app.

### Picker behavior

- Launch the Android system picker at **Downloads** when the provider supports an initial location hint. Android or a document provider may ignore that hint; the picker must still remain usable.
- Offer two clear paths: **Choose files** (multiple selection) and **Choose folder** (tree selection).
- Use Android's document picker APIs and persist URI permissions only when the platform grants them. Do not request broad storage access just for importing.
- After selection, show a simple confirmation with the selected names and destination inside the current project.
- Default to **Copy into project** so the project remains portable and does not break when the original Downloads item is moved or deleted.
- For folder selection, recursively copy supported files and preserve the folder structure. Handle nested folders, duplicate names, cancellation, read errors, and large imports without freezing the editor.
- For file selection, allow multiple files in one operation.
- Import through Godot's existing resource/import pipeline. Let Godot determine which formats are supported by the current build; do not claim that every extension is supported.
- Never silently overwrite an existing project file. Offer a clear conflict choice (keep both / replace / skip).
- Show progress and a final summary (imported, skipped, failed), with a way to open the destination folder in the FileSystem dock.
- Keep the normal desktop file dialog and existing project workflows unchanged.

### Acceptance checks

- Tapping the mobile Import / Restore action opens Android's native document picker.
- The picker starts in Downloads when the Android provider honors the initial URI.
- Users can select multiple files or a whole folder without manually moving items first.
- Imported content is copied into the selected project folder and appears after the normal Godot filesystem scan/import completes.
- Cancelling the picker makes no project changes.
- Duplicate files are never overwritten without an explicit choice.
- Large folder imports run asynchronously and report partial failures without losing already copied files.
- The feature works with Android's Storage Access Framework and does not depend on a specific manufacturer's file-manager app.

