# Abdullah Edit (`Abdullah-edid`)

A modern Android video editing application built with **Kotlin**, **Jetpack Compose (Material 3)**, and **AndroidX Media3 (ExoPlayer + Transformer + Effects)**.

## Features

- **Multi-Clip Timeline & Merge**: Pick one or more videos, reorder clips, remove clips, and merge them seamlessly during export.
- **Precision Trim**: Adjust start and end timestamps per clip with live trimmed duration feedback.
- **Speed Control**: Change playback & export speed (`0.25x` to `3.0x`) with synchronized audio/video speed processing.
- **Transform & Aspect Ratio**: Rotate clips (`0°`, `90°`, `180°`, `270°`) and crop/format to `Original`, `16:9`, `9:16`, `1:1`, or `4:5`.
- **Filters & Color Grading**: Real-time preview & export for `B&W`, `Invert`, `Warm`, `Cool`, `Vivid`, `Vintage`, plus fine sliders for **Brightness**, **Contrast**, and **Saturation**.
- **Text Overlay**: Add custom styled text with color, size, and position (`Top`, `Center`, `Bottom`) controls.
- **Audio & Background Music**: Mute original video audio and loop a custom background music track across the composition.
- **HD MP4 Export**: Hardware-accelerated H.264/AAC export (`Original`, `1080p`, `720p`, `480p`) saved directly to `Movies/AbdullahEdit` with share support.

## Tech Stack

- **Language**: Kotlin 2.0.21
- **UI**: Jetpack Compose + Material 3 Dark Studio Theme
- **Media Engine**: AndroidX Media3 `1.5.1` (`media3-exoplayer`, `media3-transformer`, `media3-effect`, `media3-ui`, `media3-common`)
- **Build System**: Gradle 8.10.2 / AGP 8.7.3 (Min SDK 26, Compile/Target SDK 35)
- **CI**: GitHub Actions (`.github/workflows/android.yml`) runs unit tests and builds `app-debug.apk`.

## Building

Open in Android Studio (Ladybug or newer) or run with Gradle 8.10.2:

```bash
gradle testDebugUnitTest assembleDebug
```
