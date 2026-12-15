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

## Phase 1 — real working editor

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
  (Lasso/Clone Stamp arrived in Phase 2, below.)
- Adjustments per layer (non-destructive colour matrix): Exposure, Contrast,
  Highlights, Shadows, Saturation, Temperature; film presets; sampled RGB
  histogram; Curves graph with draggable points and Apply (LUT).
- Undo/redo, 25 steps. Project save/load in app-private storage
  (JSON + layer PNGs), Recent Files, debounced autosave.
- Export PNG (transparent when background hidden) / JPG to
  `Pictures/ShwePhotoPro` via MediaStore + share intent.
- Settings: rulers/guides/grid, default export format/quality.
- Features screen listing all phases with honest limit notes.

## Phase 2 (complete)

- Layer masks: add/delete/apply/disable, mask thumbnail, mask-edit brush
  (black hides / white reveals), honoured in composite, export and
  project save/load.
- Selection: Lasso (freehand polygon), Magic Wand (flood by tolerance),
  Quick Select brush, feather, invert, select all/none, fill/delete,
  copy selection to new layer, marching-ants outline. Marquee unified
  into the same selection mask.
- Clone Stamp (set source point, aligned) and Healing brush
  (sample-and-blend approximation — labelled as such).
- Transform rotate/scale/flip (tool + numeric Properties fields),
  Perspective corner distort, Warp bulge/twist, Liquify push brush.
- Adjustment layers (apply to everything below), Layer Effects fx
  (drop shadow / stroke / outer glow with size/opacity/colour),
  Shape layers (rect / rounded / ellipse / line / star).
- Layer groups (collapse/expand, group visibility, move together) and
  linked layers. Channels R/G/B preview, Paths (save/load selections),
  History panel with labelled steps and tap-to-jump, Properties numeric
  fields, canvas/image size dialogs, rotate/flip canvas, batch export
  (PNG+JPG, poster+thumbnail+square).

## Phase 3 (complete, honest limits)

- **Background Remover**: offline colour/flood-based removal with
  tolerance + feather and Erase/Restore edge-refine brush, producing
  transparent PNG. This is **not AI subject segmentation** — it works
  best on plain, contrasting backgrounds.
- Templates: Movie Poster, YouTube Thumbnail, Facebook Post, Shop
  Promo, ID Photo — real editable layered documents.
- **PSD export**: valid PSD v1 with composite + layer records (raw RGBA
  channels, blend key, opacity, visibility, names) to
  `Downloads/ShwePhotoPro`. Text/shape/adjustment/group layers are
  rasterised; masks/effects baked in. Not full Photoshop compatibility.
- **PSD import**: parses layer records (raw or RLE channels) best-effort;
  falls back to composite image with a clear message. 8-bit RGB only.
- RAW/DNG: opens via file picker when the phone decoder supports it
  (embedded preview); clear message when unsupported.
- Stylus pressure: brush size/opacity respond to S Pen pressure.
- Brush presets, recent colours.

## Build

GitHub Actions (`.github/workflows/build.yml`) builds the debug APK and
uploads it as the **`shwephoto-debug-apk`** artifact. The workflow installs
SDK packages with `sdkmanager` directly and Gradle 8.9 via
`gradle/actions/setup-gradle` (same proven pattern as GlowMe).

Local: `./gradlew assembleDebug` (needs Android SDK 35 + network for AGP).

## v0.3.0 — UI upgrade, smoothness, bug fixes (from Yan's phone video)

- Status-bar insets fixed on Home/Editor/Settings/Roadmap (top bar no longer
  drawn under the clock/battery); document title ellipsizes; undo/redo are
  40dp targets with clear enabled/disabled states.
- Canvas stage strictly clipped — artwork can never paint over the tool bar
  or right dock when zoomed/panned.
- One shared Photoshop-style thin slider (3dp track, subtle blue fill, small
  thumb, numeric field) everywhere: brush, opacity/fill, adjustments, fx,
  text size, colour picker, export quality.
- Options bar: clean horizontal scroll with fade + chevron affordance,
  compact fields, label always matches the active selection tool.
- Status bar: single line, no overlap; tap zoom % / Fit / 100% controls.
- Layers panel: LazyColumn with stable keys, fixed 50dp opaque rows (no
  ghost/overlap scrolling), checkerboard thumbnails, footer reworked into
  evenly spaced 40dp icon buttons + Duplicate/Up/Down/Rename row. Rename is
  explicit only — tapping/scrolling a layer name never opens the dialog.
- Bottom panel drag handle: collapsed / half / full snap heights; canvas
  auto-fits the remaining space.
- Histogram redrawn: fine 128-bin, log scale, muted colours, debounced.
  Guides default OFF (toggle in options), grid subtle, rulers tidy.
- Gesture arbitration: one finger = active tool, two fingers = pinch
  zoom/pan only, remaining finger ignored until all lift (no zoom drift
  while moving a layer); snap-to-centre guides flash on alignment.
- Performance: display-resolution preview composite (≤1024px) while editing,
  full resolution only on export/PSD/share; brush/eraser/mask paint into a
  stroke overlay committed on release (no full recomposite per move) with
  interpolated + historical points and a brush cursor ring; move/clone/
  liquify preview throttled; selection bounds/empty cached; checkerboard via
  cached tile shader; layer thumbnails downscaled; histogram debounced;
  autosave debounced longer and paused during strokes; warp / background
  remover / magic wand / feather / selection fill-delete-copy / crop /
  curves run on background dispatchers with a busy indicator.
- Selection status chip with Deselect; mask-edit chip with Done;
  snackbar-style in-app messages instead of overlapping toasts.
- Foreground/background overlapping swatches + swap at the bottom of the
  tool bar; shared Colour Picker dialog (HSV sliders, hex, preview,
  swatches, recent) for brush/FG/BG, text and fx colours. Gradient can go
  FG → BG colour. Text tool: tap existing text layer to edit, font-size
  slider in options bar. Placed images fit inside the canvas, centred.
- Export dialog: fixed layout (quality row space reserved, no jump),
  Burmese line-height, full-resolution composite rendered on IO.
- Home: real recent-file thumbnails (saved with the project), aspect-true
  preset thumbnails, 56dp rows, ellipsis everywhere.
- Honest limits unchanged: background remover is colour-based (not AI),
  healing is a blend approximation, PSD is basic layered PSD.
