# JavaGrunt Avatar

A 2D VTuber avatar for Twitch, written in plain JavaFX. It uses no VTubing SDK, Live2D or VRM runtime.
A webcam drives the head, blinks, gaze, brows, smile, puckered lips and mouth, and your microphone fills in what the camera cannot see.
It also runs without a camera, using made-up movement.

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

Face tracking needs the `ffmpeg` command on the PATH (`brew install ffmpeg`).

On macOS, allow camera and microphone access for the app that starts Java (Terminal, iTerm or your IDE) under
System Settings > Privacy & Security. Without microphone access the settings window reports
"Only silence received". A muted mixer channel or an idle virtual device causes the same message, so
check the selected input too.

## Use it in OBS

1. Start the app and add a window capture source for **JavaGrunt Avatar Stage**.
2. If the background shows up black, set Background to GREEN or MAGENTA in the settings window and add
   a chroma key filter to the source.

Drag the avatar to move it. Double-click it, or right-click it, to open the settings. Closing the
avatar window quits the app; closing the settings window only hides it.

## Settings

The avatar starts with glasses on, like the portrait it is drawn from. Nothing detects real glasses yet, so AUTO
hides them with a webcam and toggles them at random without one.

Settings are saved to `~/.javagrunt-avatar/settings.properties` one second after a change and again on
exit. Use `-Davatar.config=<file>` for a different file.

| Setting | Behavior |
|---|---|
| Glasses | AUTO follows the detector (averaged, with hysteresis and a hold time). ON and OFF override it. |
| Gain, Noise gate | Applied to the level before the viseme guess. Audio is never recorded. |
| Test mouth | Holds one viseme. `OO` is the rounded mouth in "cool". Live returns to the microphone. Not saved. |
| Style | ANIME (default) or COMIC. |
| Mirror | On: the avatar moves like your reflection. Off: it moves the way a camera sees you. |
| Gestures | Recognizes hands and arms, and follows you around in your seat. Off saves CPU. |
| Test gesture | Holds one arm pose. Live returns to the camera. Not saved. |
| Smoothing | EMA alpha per 60 Hz frame. Lower is steadier. |
| Calibrate neutral face | Uses the median of 30 tracker readings as your resting face. Runs by itself the first time a webcam is used. Repeat it after moving the camera. |

## Face tracking

1. In the settings window set Source to **Webcam face tracking**.
2. Type the camera name in Camera, for example `Elgato Facecam 4K`, and press Return. On macOS
   `ffmpeg -f avfoundation -list_devices true -i ""` lists the names. Linux takes a device path. Windows takes
   a DirectShow name and requires one. An empty field uses the first camera on macOS and Linux.
3. Look at the camera with a resting face for a second while it calibrates.

Frames are analyzed in memory on this machine and thrown away. Nothing is saved or sent anywhere. The models
are Google's MediaPipe Face Landmarker, Hands and Pose, bundled under the Apache License 2.0 (see
[NOTICE](src/main/resources/com/javagrunt/avatar/vision/models/NOTICE.md)), and run on ONNX Runtime. ONNX
Runtime has no Intel Mac build, so face tracking needs Apple silicon, Linux or Windows.

The camera decides the mouth shape while it sees a face. F/V and TH come from the microphone, because teeth
and tongue are hard to see. With no face in view, the microphone drives the mouth alone.

## Gestures

| You | The avatar |
|---|---|
| Put a hand on top of your head | Scratches its head |
| Touch your glasses | Adjusts its glasses |
| Rest your chin or cheek on one or both hands | Rests its head on its hands |
| Give a thumbs up | Gives a thumbs up |
| Spread both arms wide | Spreads its arms while the view zooms out |
| Shift or lean in your seat | Shifts and leans with you, then settles back to the center |

A gesture shows after about a quarter of a second (0.7 seconds for resting your head) and ends half a second after
you stop. Hands must be in the picture. The ANIME style draws gestures; COMIC ignores them. The rules and their
thresholds are in `ArmGestures`.

## How it fits together

```
avatar-audio      MicrophoneCapture -> AudioAnalyzer ------------> latest AudioReading --+
avatar-camera     CameraFrameSource -> newest frame                                      |
avatar-inference  FaceTracker + BodyTracker + AccessoryDetector -> latest VisionReading -+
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

## Plugging in other tracking

| Interface in `.vision` | Exists today |
|---|---|
| `CameraFrameSource` | Webcam through the `ffmpeg` command, and synthetic |
| `FaceTracker` | MediaPipe on ONNX Runtime, and synthetic |
| `BodyTracker` | MediaPipe hands and pose on ONNX Runtime |
| `AccessoryDetector` | Synthetic only. TODO: a glasses classifier |

Return an implementation from `VisionSource`, which also fills the Source menu. Return raw values:
`AvatarEngine` does the smoothing, calibration, mirroring and debounce.

The Style setting picks the artwork. `AnimeRenderer` draws the default anime look, with gaze, smile, breathing and a
body that trails the head. `ComicRenderer` (colors in `ComicPalette`) draws the original comic look, which does not
use gaze or smile. To add a style, implement `AvatarRenderer`, add it to `AvatarStyle`, and register it in
`AvatarStage`.

## Credits

The Duke artwork on the shirt is by Sun Microsystems (now Oracle), released under the BSD license. The SVG version is
from [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Duke_(Java_mascot)_waving.svg).
