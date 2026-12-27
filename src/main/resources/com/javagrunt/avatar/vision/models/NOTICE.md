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
