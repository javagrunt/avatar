# JavaGrunt Avatar

A 2D VTuber avatar for Twitch, written in plain JavaFX. It uses no VTubing SDK, Live2D or VRM runtime.
Your microphone moves the mouth. Head movement, blinks and accessory detection are synthetic until a
real tracker is plugged in (see [Plugging in real tracking](#plugging-in-real-tracking)).

## Run

Requires JDK 25 and Maven. With SDKMAN, `sdk env` picks the JDK from `.sdkmanrc`.

```bash
mvn javafx:run                 # run from source
mvn package                    # run the tests and build the executable jar
java -jar target/avatar.jar    # run the jar
```

The jar contains JavaFX natives for the machine that built it. To build for another one, add
`-Djavafx.platform=win`, `linux`, `mac` or `mac-aarch64`.

The JAR prints "Unsupported JavaFX configuration: classes were loaded from 'unnamed module'". That is
expected for any shaded JavaFX jar and is harmless.

On macOS, allow microphone access for the app that starts Java (Terminal, iTerm or your IDE) under
System Settings > Privacy & Security > Microphone. Without it the settings window reports
"Only silence received". A muted mixer channel or an idle virtual device causes the same message, so
check the selected input too.

## Use it in OBS

1. Start the app and add a window capture source for **JavaGrunt Avatar Stage**.
2. If the background shows up black, set Background to GREEN or MAGENTA in the settings window and add
   a chroma key filter to the source.

Drag the avatar to move it. Double-click it, or right-click it, to open the settings. Closing the
avatar window quits the app; closing the settings window only hides it.

## Settings

The avatar starts out like the portrait it is drawn from: glasses on, hat and headphones off. AUTO follows a
synthetic detector for now, so accessories set to AUTO come and go by themselves.

Settings are saved to `~/.javagrunt-avatar/settings.properties` one second after a change and again on
exit. Use `-Davatar.config=<file>` for a different file.

| Setting | Behavior |
|---|---|
| Glasses, Hat, Headphones | AUTO follows the detector (averaged, with hysteresis and a hold time). ON and OFF override it. |
| Earbuds | Manual. Always hidden while headphones are visible. |
| Gain, Noise gate | Applied to the level before the viseme guess. Audio is never recorded. |
| Test mouth | Holds one viseme. Live returns to the microphone. Not saved. |
| Smoothing | EMA alpha per 60 Hz frame. Lower is steadier. |
| Calibrate neutral face | Uses the median of 30 tracker readings as your resting face. |

## How it fits together

```
avatar-audio      MicrophoneCapture -> AudioAnalyzer ------------> latest AudioReading --+
avatar-camera     CameraFrameSource -> newest frame                                      |
avatar-inference  FaceTracker + AccessoryDetector ---------------> latest VisionReading -+
                                                                                         v
JavaFX thread     AvatarEngine (each frame: calibrate, smooth, debounce) -> AvatarState
                                                       AvatarStage <- AvatarState <-> SettingsStage
```

Workers publish immutable records and never touch JavaFX. Only the JavaFX thread reads or writes
`AvatarState`.

| Package | Contents |
|---|---|
| `com.javagrunt.avatar` | `Launcher`, `AvatarApp`, `AvatarEngine` |
| `.state` | `AvatarState`, accessory rules, EMA, hysteresis, calibration |
| `.audio` | Microphone capture, levels, audio visemes |
| `.vision` | Camera, tracker and detector interfaces, synthetic versions, ffmpeg webcam |
| `.config` | Properties persistence |
| `.ui` | Avatar window, layer renderer, settings window |

## Plugging in real tracking

Search for `TODO` in the code. The three interfaces are in `.vision`:

| Interface | Implement it with | Exists today |
|---|---|---|
| `CameraFrameSource` | Any webcam backend | Synthetic, and a webcam through the `ffmpeg` command |
| `FaceTracker` | A landmark model (OpenCV, ONNX Runtime, or an external process) | Synthetic |
| `AccessoryDetector` | An image classifier | Synthetic |

Return your implementation from `VisionSource`, which also fills the Source menu. Return raw values:
`AvatarEngine` does the smoothing, calibration and debounce. If a tracker sets `FaceSignals.viseme`,
it takes over the mouth from the audio.

For the ffmpeg webcam, the Camera field takes an avfoundation index or name on macOS, a device path on
Linux, or a DirectShow name on Windows (required there). On macOS,
`ffmpeg -f avfoundation -list_devices true -i ""` lists the choices.

To change how the character looks, edit `AvatarPalette` for colors and `AvatarRenderer` for shapes.
