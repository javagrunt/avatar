# JavaGrunt Avatar: agent guide

Recorded from the user on 2026-12-26.

- **Goal:** a custom VTuber avatar for the user's Twitch streams, captured by OBS.
- **Audience:** Twitch viewers; the user operates it.
- **Definition of done (first version):** `mvn javafx:run` opens a transparent 640x640 avatar stage and
  a settings stage, with mic-driven visemes, accessory rules, smoothing, persistence, and swappable
  camera, tracker and detector interfaces.
- **Deadline:** none. This is a side project that stays behind the priorities in the user's profile.
- **Autonomy:** full. Agents may edit, commit, create the GitHub repository and push without asking.
- **Look:** a head-and-shoulders version of the user's comic portrait,
  `~/fun/dashaun/abstracts/images/coffeesoftwaredashaun.png`: flat shading, thin dark-brown lines, bald,
  black glasses, cream shirt. The shirt shows Duke, the Java mascot (`Duke`), instead of the portrait's Spring leaf. The default is an anime version of it (`AnimeRenderer`);
  It must read as masculine: square jaw, heavy straight brows, narrow eyes without lashes, thick neck, no blush,
  no lip color or lip outline. The user is 6'4", 260 lb and a former professional athlete, so the body is tall and broad-shouldered,
  but without bulky muscle or chest definition, which the user rejected
  (2026-12-26). `ComicRenderer` keeps the original style. Later, the user may want painted layers with a rig of our own.
- **Stack:** Java 25, OpenJFX 25, ONNX Runtime, Maven, JUnit, and the `ffmpeg` command for the webcam. Non-modular: never add `module-info.java`.

## Constraints

- No VTubing SDKs, Live2D or VRM runtimes, or commercial avatar toolkits.
- No hand-written native OS bindings. Webcam and model access goes through the interfaces in `vision`.
- Capture, audio analysis and inference stay off the JavaFX Application Thread. Workers publish
  immutable records; only `AvatarEngine` moves them into `AvatarState`.
- Glasses are the only accessory. The user does not want hats, headphones or earbuds (2026-12-26).
- Camera frames stay in memory. Never save, log or send them.
- Do not replace the eyelid geometry in `FaceGeometry` with MediaPipe's blink scores: on the user's Facecam those
  scores could not separate blinks from squints.
- Hands and pose run on alternate frames. All face and body models together must stay under 33 ms a frame.
- `AnimeArm` draws the arms. Hands that scratch or hold up the head are drawn behind it; the user rejected versions with
  them on top of the face. Test every `ArmPose` after changing the body or head size.
- Accessory visibility is derived in `AvatarState`. Do not check modes in the renderer.
- In canvas code, put transparency in the color. `setGlobalAlpha` inside a clip fades everything in the clip.
- Keep the avatar window title stable, because OBS capture sources match on it.

## Checks

- `mvn package` runs the tests and builds `target/avatar.jar`.
- For test runs of the app, pass `-Davatar.config=<temp file>` so the user's settings stay untouched.
  Put `audio.microphone=none` in that file to leave the microphone alone.
