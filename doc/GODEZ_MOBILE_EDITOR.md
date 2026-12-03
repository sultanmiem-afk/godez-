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
