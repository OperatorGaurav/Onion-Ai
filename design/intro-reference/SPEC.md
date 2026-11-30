# OnionAI Splash / Intro Animation — Android implementation spec

Reference design size: **360 x 740 dp** (aspect 9:18.5). Scale everything with the real screen. All times in seconds from intro start.
Open `reference_preview.html` in Chrome to see the exact animation. `preview_frames/` has still frames. `assets/` has final images.

## Assets (res/drawable-nodpi, use WebP)
- `feed_1_single_red.webp`  1080x1920 — camera feed 1
- `feed_2_two_red.webp`     1200x1500 — camera feed 2
- `feed_3_red_and_cut.webp` 1280x1920 — camera feed 3
- `onion_logo.webp` / `.png` — transparent onion cutout (505x536) for the brand screen

## Timeline
| Time | Event |
|---|---|
| 0.0 | Black screen. Viewfinder overlay starts fading in at 0.2s (0.6s fade). |
| 0.5 | Feed 1 starts. Each feed lasts **2.1s**: feed1 0.5–2.6, feed2 2.6–4.7, feed3 4.7–6.8 |
| 6.8 | Scan line hidden. |
| 7.0 | Brand screen fades in (0.9s). Onion scales 0.7→1.0 over 1.1s, cubic-bezier(0.2,1.2,0.4,1) (slight overshoot). |
| 7.4–9.0 | Progress bar fills 0→100% (linear, 1.6s). Then navigate to Home. |
Production suggestion: total ~3s with a Skip button, full version only on first launch (keep these proportions).

## Camera feed layer (per feed)
- Image fills screen, `ContentScale.Crop`, centered.
- Ken Burns: scale 1.0 → 1.07 linear over 2.2s, transform origin (50%, 55%). Boxes live inside the same scaled layer so they move with the photo.
- Crossfade between feeds 0.35s. At each feed start, a white flash overlay: alpha 0.5 → 0 over 0.35s.
- Vignette overlay above the photo: radial dark edges (transparent until 55% radius, up to black @ 45% alpha at corners) + vertical gradient (black 45% alpha at top → transparent by 18% height; transparent until 78%; → black 50% alpha at bottom).

## Viewfinder overlay (above photo)
- 4 corner brackets, 34dp arms, 3dp stroke, white 85% alpha, outer corner radius 10dp. Insets: left/right 7% of width; top 12% of height; bottom 14% of height.
- Top label centered, 20dp from top: red dot (8dp, #FF5252, blinking alpha 1↔0.2 every 0.5s) + text `SCANNING · 1/3` (12sp, white, letter-spacing 0.14em, subtle shadow). Number = current feed (1..3).
- **Scan line**: height 3dp, x from 6% to 94% width, horizontal gradient transparent → #7DFFB0 → transparent, glow 22dp blur of rgba(61,220,132,0.45). Moves top→bottom from **12% to 88% of screen height** over the first **78% of each feed (1.64s)**, then rests at the bottom until the next feed starts and then restarts at 12%.

## Detection boxes (coordinates are fractions of the PHOTO, not the screen)
Convert to screen with the Crop transform: `s = max(W/imgW, H/imgH); offX = (W - imgW*s)/2; offY = (H - imgH*s)/2; x = offX + cx*imgW*s; y = offY + cy*imgH*s; w = bw*imgW*s; h = bh*imgH*s` (cx,cy = box center).
| Feed | cx | cy | w | h | Label | Color |
|---|---|---|---|---|---|---|
| 1 | .52 | .66 | .74 | .44 | Grade A · Healthy 97% | #3DDC84 |
| 2 | .35 | .50 | .47 | .38 | Grade B · Peeling skin 91% | #FFB020 |
| 2 | .78 | .44 | .42 | .36 | Grade B · Dark patch 86% | #FFB020 |
| 3 | .49 | .56 | .33 | .22 | Grade A · Healthy 95% | #3DDC84 |
| 3 | .79 | .567 | .27 | .15 | Inner layers clean 94% | #3DDC84 |
- Box: 2dp border, 10dp corner radius, color per table. A box **appears when the scan line reaches its center Y minus 5% of screen height**. Appear animation 0.3s: scale 1.25→1.0 and alpha 0→1.
- Label chip: sits above the box's top-left, 5dp gap. Filled with the box color, black text, 11sp bold, 6dp radius, padding 3dp vertical / 7dp horizontal. **Improvement for Android:** clamp the chip inside the screen (min 8dp from edges) because in the web preview some labels get clipped at the screen edge.
- Scores/labels are PLACEHOLDERS. In the real app, replace with model output (class, confidence, bounding box).

## Brand screen
- Background: radial gradient centered at (50%, 40%) from `#3A1230` to `#0B0D10` at ~72% radius.
- Content centered vertically, column, centered:
  1. Onion image, width 168dp, soft drop shadow (0 14dp 22dp black 60%) + faint magenta glow (rgba(190,60,120,0.35), 28dp blur); 20dp gap below.
  2. `OnionAI` — 32sp, bold, color #F2F4F5, letter-spacing 0.02em.
  3. `Scan. Grade. Detect.` — 13sp, color #8B949B, 6dp top margin, 26dp bottom margin.
  4. Progress bar 140dp x 4dp, radius 2dp, track #262D33, fill horizontal gradient #B13A7A → #3DDC84.

## Colors
Healthy green #3DDC84 · Warning amber #FFB020 · Recording red #FF5252 · Scan #7DFFB0 · Text #F2F4F5 · Muted #8B949B · App bg #0B0D10 · Track #262D33

## Suggested implementation
- Jetpack Compose: one `Box` with `Animatable`/`rememberInfiniteTransition`, or a single `LaunchedEffect` driving a `timeMs` state (0→9000) and deriving every value from it (matches the web version, which derives everything from elapsed time).
- Draw the scan line and boxes with `Canvas`/`drawWithContent`, labels with `Text`.
- Android 12+ system splash (`Theme.SplashScreen`): static onion logo on #0B0D10, then switch to this intro.
- Use `Coil` or `painterResource` for the WebP images. No WebView, no video.

## Prompt to give your coding agent
"Implement the OnionAI intro animation in my Android app exactly as described in SPEC.md. Use the images in assets/, compare against preview_frames/00_storyboard.png and reference_preview.html. Use Jetpack Compose (or tell me if the project uses XML). Show it once before the home screen, add a Skip button, and keep the placeholder labels behind a data class so I can plug in real model output later."
