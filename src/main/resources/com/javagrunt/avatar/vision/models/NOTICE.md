# Face models

The three `.onnx` files are Google's MediaPipe Face Landmarker models (`face_landmarker.task`, float16 v1),
Copyright Google, licensed under the Apache License 2.0 (`LICENSE-2.0.txt`). They were converted from TFLite to
ONNX by a third party and are used here unmodified.

- Original: https://ai.google.dev/edge/mediapipe/solutions/vision/face_landmarker
- Conversion: https://huggingface.co/t9749/mediapipe-face-landmarker-onnx
  at revision `5c3cc92b90fee044d05504404ed52983b3fd8eab`

| File | SHA-256 |
|---|---|
| `face_detector.onnx` | `c0a93c2f5bbe0fafeb24c0ae3443f9f941f0e3e9019e0ac69453a2e638cb3242` |
| `face_landmarks_detector.onnx` | `3cdfb2d9d9b3cfea1420e399e4a580b020083f91440ca68d3682bd0f2626a2e3` |
| `face_blendshapes.onnx` | `3f2e7be8748d33766f8078f7165ab1da72aad0c90956ad56b0046eca96134715` |

# Hand and body models

Google's MediaPipe Hands and Pose models, Copyright Google, licensed under the Apache License 2.0
(`LICENSE-2.0.txt`). They were converted to ONNX for the OpenCV Model Zoo and are used here unmodified, renamed.

| File | Source at Hugging Face | Revision | SHA-256 |
|---|---|---|---|
| `palm_detector.onnx` | `opencv/palm_detection_mediapipe`, `palm_detection_mediapipe_2023feb.onnx` | `233e619dcea1759bf6de707b9b904fe30881ea55` | `78ff51c38496b7fc8b8ebdb6cc8c1abb02fa6c38427c6848254cdaba57fcce7c` |
| `hand_landmarks_detector.onnx` | `opencv/handpose_estimation_mediapipe`, `handpose_estimation_mediapipe_2023feb.onnx` | `4b2a0b446e5cf2f11fb6b2c7251091c035d2c1f7` | `db0898ae717b76b075d9bf563af315b29562e11f8df5027a1ef07b02bef6d81c` |
| `pose_landmarks_detector.onnx` | `opencv/pose_estimation_mediapipe`, `pose_estimation_mediapipe_2023mar.onnx` | `8cd55743af63a8578effaf144a68cb58f6450fe9` | `9d89c599319a18fb7d2e28451a883476164543182bafca5f09eb2cf767ed2f3f` |
