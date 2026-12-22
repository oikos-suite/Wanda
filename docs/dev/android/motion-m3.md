# Material 3 Expressive & Motion

## 1. Theming and Motion Scheme

- Use `MaterialExpressiveTheme` with `WandaMotionScheme` (`ui/theme/WandaMotionScheme.kt`): Material's expressive springs, drawn tighter. It is the only place in the app where a spring's numbers are written.
- Retrieve spring specifications directly from `MaterialTheme.motionScheme` — do not hand-roll raw `spring()` parameters in screen implementations, and do not leave a transition on Compose's own default (`fadeIn()` with no spec is slower than everything around it).

### One pace

| What moves | Spatial | Fades |
| --- | --- | --- |
| Arrives: a page, a sheet opening, a row landing | `defaultSpatialSpec` | `defaultEffectsSpec` |
| Leaves, or goes back: a page, a sheet closing, the player going down | `fastSpatialSpec` | `fastEffectsSpec` |
| Answers a finger: a press, a toggle | `fastSpatialSpec` | `fastEffectsSpec` |
| One large thing worth following across the screen | `slowSpatialSpec` | `slowEffectsSpec` |

- A way back is never slower than the way in. A back swipe's page is gone in `BACK_SWIPE_MILLIS` at most; `BackPaceTest` holds it there.
- A spring over pixels or `Dp` needs a threshold (`within`), or it goes on redrawing the screen well after it looks still.
- A page change must not blur, or otherwise filter, a whole screen on every frame. Only a back swipe does, for the page it reveals.

## 2. Screen Transitions & Navigation

- Employ shared-element transitions for Mini-Player → Now Playing transitions.
- Support predictive back navigation across all application screens.

## 3. Expressive Components

Prefer Material 3 Expressive components over older or static equivalents:
- `ShortNavigationBar`
- Wavy progress bars
- `FloatingToolbar`
- Expressive `LoadingIndicator`
- `MaterialShapes` polygonal morphs
