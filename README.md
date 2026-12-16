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


## v0.4.1 — method-size refactor (no behaviour change)

`EditorScreen` exceeded the JVM 64KB single-method bytecode limit
(MethodTooLargeException). Editor state/logic moved into an `EditorState`
holder and the UI split into section composables in `EditorSections.kt`
(top bar, options, tool bar, canvas stage + gesture/draw handlers, dock,
overlays, bottom panel, status bar, dialogs). Same UI, same features.

## v0.4.0 — collapsible bars, preview-only, selection fix, bug hunt

- **Collapsible side tool bar + right dock**: chevron handle on each canvas
  edge, tap or swipe to hide/show with width animation; canvas uses the full
  width when hidden; FG/BG swatches travel with the tool bar.
- **Preview-only mode**: Fullscreen button in the top bar shows the final
  composite alone (exactly as export), all chrome hidden; pinch zoom/pan,
  single tap toggles the minimal exit/zoom chip, double-tap Fit/100%,
  checkerboard transparency toggle, Back exits preview only.
- **Layer select/unselect fixed**: root cause was `Document.selected()`
  falling back to the last layer, so deselect was impossible and tools acted
  on a layer that did not look selected; mask-edit/clone/bg states also
  survived layer switches, and the brush silently created+selected a new
  paint layer. Now: exact selection only, tapping any layer row always
  selects it, switching layers exits the previous layer's edit modes, and
  unselect is explicit (selected row ✓, Layers header Deselect, selected-
  layer chip ✕ above the canvas, or tap empty stage outside the document).
  Tools with no/invalid layer show a clear Burmese hint.
- **Tool upgrades**: Move auto-select (tap visible content) + 1px/10px nudge
  buttons; brush smoothing slider + `[ −` / `+ ]` quick size; floating
  selection action bar (Fill/Delete/Copy/Invert/Deselect); Crop and
  Transform/Warp Apply/Cancel bars (Transform Cancel restores prior values);
  text alignment (left/centre/right) + line spacing; Zoom tap centres on the
  tap, long-press zooms out, Fit/100%; Eyedropper drag-samples live with a
  hex readout; long-press any tool/dock icon for its name.
- **Bug hunt fixes**: lasso polygon selection never marked dirty (Fill/Delete
  dead), group delete left dangling groupIds, duplicate inserted at stack
  end (could hide in a collapsed group), shape layers ignored opacity,
  group opacity ignored, canvas rotate/flip offsets wrong for raster layers,
  saved paths not following crop/resize/rotate, undo/history racing busy
  background ops (busy could also stick forever on failure), no Back-button
  handling, dialog state written during composition, stale selection after
  undo/canvas transforms, process-death restore of the open document.

## v0.5.0 — simpler UI + video bug fixes

Yan's v0.4.1 phone-test video showed a cluttered workspace and bugs.
v0.5.0 simplifies the chrome and fixes every observed issue; no feature
was removed, secondary controls moved behind "More" / View menu / expand:

- Options bar: no horizontal scroll. One tidy row of essentials per tool,
  secondary controls behind a "More" toggle (second row). Colour swatch
  rows removed (FG/BG swatches + Colour picker already exist).
  Rulers/Guides/Grid moved to the top-bar View (eye) menu.
- Removed redundant chips: no "Selection active" chip, no selected-layer
  chip, no floating Crop/Transform/Warp bars (Apply/Cancel live in the
  options bar). Exactly two deselect buttons remain, clearly labelled
  "Selection ✕" (floating selection bar) and "Layer ✕" (Layers header).
- Layers panel compact: Blend + Opacity in one row, Fill behind a ▾
  expand chevron, one footer icon row (Add menu = Paint/Image/Text/
  Adjustment, Duplicate/Up/Down/Rename/Link/fx/Mask/Group/Delete;
  long-press an icon for its name). Panel structure is stable when
  selection clears (controls disable, rows never vanish/jump), and the
  default height shows at least 3 layer rows.
- Slim one-line status bar (zoom %, Fit, 100%, size, memory).
  Toolbar 44dp, dock 40dp; canvas gets the reclaimed space.
- Blank-workspace fix: bar widths are fixed and toggled instantly by
  tapping the edge chevrons (animated widths + swipe-collapse removed,
  they fought other gestures and could leave the workspace blank/jumping).
  Editor opens with toolbar visible, panel at default height, canvas fitted.
- Home/layer rows: opaque fixed-height rows (no ghost/overlap scrolling).
- Messages deduped (same message max once per 3s, single slot).
- Move auto-select prefers the topmost unlocked layer; locked Background
  no longer nags repeatedly.
- Default FG black / BG white (Photoshop standard) — brush visible on
  white canvas.
- Lasso/marquee/shape drawing clipped to document bounds; selection
  outline is high-contrast black+white marching ants.
- Opacity/Fill/option slider values sit clear of the track/thumb.
- One APP_VERSION constant drives Home/Settings/Features version text.

## v0.5.1 — move layers both ways (reorder + canvas Move)

Yan asked whether he can move the layers he wants. Audit found: reordering
was Up/Down buttons only (one row per tap, group children did not travel
with their group, locked layers could be reordered), new layers always
landed on top instead of above the selected layer, group bounds were the
whole canvas (wrong snap/bounding box), Properties Centre/Nudge/X-Y left
group children and linked layers behind, and a layer could be dragged
completely off-canvas with no easy recovery. v0.5.1:

- Drag-to-reorder: press-and-hold the ≡ handle on any layer row, then drag vertically
  (long-press first so the drag never fights list scrolling);
  the row follows the finger (highlight + shadow), neighbours shift live,
  drop commits. One undo step per drag; selection stays on the dragged
  layer. The handle consumes the gesture so list scrolling still works
  from the rest of the row. Up/Down footer buttons remain as an alternative
  and now use the same block-aware step.
- Group-safe: dragging a group moves its children with it as one block;
  dragging past a group header swaps past the whole block; dragging a
  child out of its group removes it from the group; dragging a layer in
  among a group's children joins that group. Group membership is always
  re-derived from position, so it cannot corrupt.
- Locked layers cannot be dragged or Up/Down-reordered (dimmed handle,
  one deduped Burmese hint). Background can be reordered once unlocked.
- Panel top row = topmost layer; composite/export/thumbnail order matches.
  New paint/image/text/shape/adjustment layers insert directly above the
  selected layer (inheriting its group); duplicate above the original.
- Canvas Move: image/paint/text/shape layers, adjustment layers with a
  mask (mask moves), groups (children move, union bounding box + centre
  snap), and linked layers all move together; auto-select picks the
  topmost unlocked visible layer; locked/no-mask-adjustment/empty-group
  give one clear Burmese hint and push no history. Nudge arrows, Move
  options "Centre" chip, Properties Centre / "Canvas ထဲ ပြန်သွင်း"
  (bring into canvas) / Nudge / numeric X-Y all move children+linked too.
  Dragging keeps at least 40px of the layer on-canvas so it cannot be lost.
- Small Burmese hint in the Layers panel: "≡ ကို ဖိဆွဲပြီး layer အစဉ်
  ပြောင်းနိုင်ပါတယ်".

## v0.6.0 — full check + smoothness pass

- Split invalidation: layer select/lock/rename no longer recomposite pixels;
  thumbnails cached per layer (sample-hash), mask/path thumbs downscaled.
- Adaptive preview resolution (1024 → 768/640px on large/many-layer docs,
  labelled in the status bar); export always full resolution.
- Stroke start no longer copies the whole layer bitmap for Brush/Move;
  Quick Select + Eyedropper sample the cached preview composite.
- Pinch recaptures when the finger pair changes and zooms around the
  pinch centroid; pinch-interrupted drags clear ghost shapes/lasso.
- Selection now constrains brush/eraser painting; hidden/locked layers
  are guarded with Burmese hints; mask-edit cannot paint a locked mask.
- Slider touch mapping matches the thumb; trailing-edge bump on release
  (opacity/fill/adjust/text-size) so the final value always shows.
- History: shared 96MB undo+redo budget (redo was uncapped).
- Autosave: serialized, atomic per-file PNG writes, stale-file cleanup,
  snapshot copy off the main thread. Home project list/thumbs load on IO.
- Export: every action guarded by busy; batch sizes letterbox (no stretch).
- Draw phase reuses paint/shader/dash/ImageBitmap objects; flood fills
  allocate no per-pixel neighbour arrays; lasso points decimated.
