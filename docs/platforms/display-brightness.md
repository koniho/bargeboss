# Gameplay brightness hold

`Game.holdDisplayBrightness()` is the shared policy: only the active game's PLAY
state requests a hold, including nested tutorial play. Menus, pause and finished
states release it. Native lifecycle/focus loss releases independently of a frame.
No gameplay state, renderer colors, simulation timing or system auto-brightness
preferences are changed. Desktop does not change the monitor brightness.

Android `PlayBrightness` snapshots an existing window override or the public
`Settings.System.SCREEN_BRIGHTNESS` setting on entry, then applies it through
`WindowManager.LayoutParams.screenBrightness`. It restores the previous window
attribute on pause, focus loss or activity destruction. It performs no settings
reads/writes per frame. Missing/invalid settings leave system behavior in control.
The public setting may represent a preferred level rather than instantaneous
adaptive luminance on some phones; an imperceptible capture is not guaranteed.

The iOS host snapshots its window's `UIScreen.brightness`, writes that value on
entry, and restores it on pause, resign-active, window removal or termination.
Both Metal and Core Graphics use this same host path. Unlike Android, UIKit's
brightness property affects the screen, not just the app window, so explicit
restoration is essential. There is no cross-platform public auto-brightness toggle.
These adapters use documented setters, not sensor interception or repeated writes
that fight the operating system. Physical sensor-occlusion behavior on iOS remains
a device acceptance check; shared tests cannot establish it. System thermal/display
limits still apply.

References:
- [Android window brightness](https://developer.android.com/reference/android/view/WindowManager.LayoutParams#screenBrightness)
- [Android current brightness setting](https://developer.android.com/reference/android/provider/Settings.System#SCREEN_BRIGHTNESS)
- [Apple screen brightness](https://developer.apple.com/documentation/uikit/uiscreen/brightness)

Validation: start play with auto brightness enabled, cover/uncover the sensor,
pause, adjust system brightness, resume, and background/foreground the app.
Verify the held level and restoration; also test loss of focus to Control Center
or notification shade, tutorial pause, and both render backends. Settings must not
be changed permanently and no unrelated app should inherit an override.
