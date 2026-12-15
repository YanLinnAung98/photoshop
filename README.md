# ShwePhoto Pro

Phone Photoshop-like professional photo editor for Android — Yan's approved
design: neutral dark-gray Photoshop-style workspace, blue accent (#31a8ff),
left tool bar, rulers/guides, right panel dock, bottom Layers panel,
Adjustments with histogram + Curves.

**Offline only.** No internet permission, no account, no Generative Fill /
cloud AI (by design — Yan does not use it).

- Package: `com.yan.shwephoto`
- minSdk 26 · targetSdk 35 · Kotlin + Jetpack Compose
- AGP 8.7.3 · Kotlin 2.0.21 · Compose BOM 2024.12.01 (same pinned set as GlowMe)

## Phase 1 (this build) — real working editor

- New Document presets (Movie Poster 1920×1080, YouTube Thumbnail 1280×720,
  Facebook 1080×1080, TikTok 1080×1920, Custom) + Open Photo as background
  layer, with large-image downsampling guard (working cap 2048 px, no OOM on
  12MP+ photos) and EXIF rotation.
- Layers: image / paint / type layers; add image, add text (editable Burmese,
  size, colour, bold, serif/sans), duplicate, delete, reorder, rename, lock,
  visibility eye, Opacity, Fill, blend modes (Normal, Multiply, Screen,
  Overlay, Soft Light, Darken, Lighten).
- Canvas composite honours order/visibility/opacity/blend; pinch zoom, pan,
  zoom controls, rulers/guides/grid toggles, selected-layer bounding box with
  handles.
- Working tools: Move, Marquee (fill/delete), Crop (ratio presets + apply),
  Eyedropper, Brush (size/hardness/opacity/flow/colour), Eraser, Gradient,
  Type, Hand, Zoom.
  **Lasso and Clone Stamp are in the tool bar but clearly labelled Phase 2**
  (toast + Roadmap screen) — they are not faked.
- Adjustments per layer (non-destructive colour matrix): Exposure, Contrast,
  Highlights, Shadows, Saturation, Temperature; film presets; sampled RGB
  histogram; Curves graph with draggable points and Apply (LUT).
- Undo/redo, 25 steps. Project save/load in app-private storage
  (JSON + layer PNGs), Recent Files, debounced autosave.
- Export PNG (transparent when background hidden) / JPG to
  `Pictures/ShwePhotoPro` via MediaStore + share intent.
- Settings: rulers/guides/grid, default export format/quality.
- Features/Roadmap screen listing Phase 2/3.

## Phase 2 (planned)

Layer masks + mask brush, lasso/magic wand/quick select, clone stamp/healing,
warp/liquify/perspective, adjustment layers, layer effects (fx), shapes,
batch export, layer groups/link.

## Phase 3 (planned)

Offline background cutout, poster/thumbnail templates, PSD basic
import/export, RAW/DNG basic, stylus pressure.

## Build

GitHub Actions (`.github/workflows/build.yml`) builds the debug APK and
uploads it as the **`shwephoto-debug-apk`** artifact. The workflow installs
SDK packages with `sdkmanager` directly and Gradle 8.9 via
`gradle/actions/setup-gradle` (same proven pattern as GlowMe).

Local: `./gradlew assembleDebug` (needs Android SDK 35 + network for AGP).
