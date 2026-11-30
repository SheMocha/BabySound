# LUNIVA — Design & Architecture Specification

**Product Name:** Luniva  
**Tagline:** Gentle Sounds. Peaceful Nights.  
**Platform:** Native Android (Kotlin, Jetpack Compose, Material 3, AndroidX Media3)  
**Design Direction:** Colorful, playful, friendly, illustrated baby sleep sounds application inspired by classic bedtime picture-book aesthetics.

---

## 1. Product Concept & Design Direction

Luniva is an offline-first, calming baby sleep sounds application built for parents and caregivers. Rather than a dark corporate dashboard, Luniva embraces a warm, colorful, friendly illustrated aesthetic where every sound feels like its own gentle storybook scene.

### Core Experience Principles
- **Zero-Friction Bedtime Flow:** Open app → tap Play or pick a sound → set timer → lock screen.
- **Per-Sound Color & Illustration Identity:** Each sound transforms the main player with its own signature background palette and large central custom vector illustration.
- **Minimal Text & Large Touch Targets:** Rounded controls, generous spacing, minimum `48.dp` interactive targets, and effortless one-handed night operation.
- **Non-Medical Positioning:** Luniva is a calming sleep-routine aid, never a medical device, and includes safe listening reminders (keep volume low, keep phone well away from the crib).

---

## 2. Color Palette & Typography

### Core Storybook Palette
| Token | Hex | Usage |
|---|---|---|
| Night Blue | `#1B2E6B` | Home screen sky backdrop & top-level shell |
| Deep Sky | `#253F8A` | Home gradients & secondary night surfaces |
| Warm Yellow | `#FFD45B` | Moon glow, primary Play accent, favorite stars |
| Turquoise | `#1FB6AA` / `#23A9B5` | Rain, Shower, Flowing Water themes |
| Vibrant Orange | `#F28B3C` | Hair Dryer theme |
| Soft Purple | `#8E5CE6` / `#7B5CE0` | Vacuum Cleaner, Music Box, Shushing themes |
| Rose Pink / Magenta | `#E85D8A` / `#C84B8B` | Heartbeat, Womb Sound, Train themes |
| Soft Green | `#3FA36C` / `#57B368` | Forest, Birds themes |
| Calm Sky / Ocean Blue | `#5A8DEE` / `#2576D2` | White Noise, Electric Fan, Ocean Waves themes |
| Cream White | `#FFFDF8` | Primary high-contrast text & clean illustrations |

### Typography (Locally Bundled via `font-util`)
- **Display / Sound Titles:** `Fredoka` (`R.font.fredoka`) — warm, rounded, playful, and instantly legible.
- **Body / Controls / Labels:** `Nunito` (`R.font.nunito`) — friendly geometric readability at all system font scales (`sp`).

---

## 3. Screen Layouts & Navigation

Navigation is managed via **Jetpack Navigation Compose** with clean top-level routes:
- `home` — Illustrated Home Screen (default start destination)
- `library` / `library?category={category}` — Illustrated Sound Library Grid
- `player/{soundId}` — Full-Screen Illustrated Main Sound Player
- `favorites` — Saved Favorite Sounds Grid
- `settings` — Minimal Settings & Safe Listening Screen

### Navigation Flow
- From **Home**, parents can tap the large central **Play** button (immediately plays the last played or default sound and opens the Main Player) or tap one of four large rounded shortcut pills: **Sounds**, **Favorites**, **Timer**, and **Settings**.
- On **Sound Library**, **Favorites**, and **Settings**, a clean top navigation bar with back/home affordance keeps navigation simple and clutter-free, while the compact **Bottom Mini-Player** floats above the system navigation bar whenever audio is active.
- On **Main Sound Player**, full-screen color immersion takes over with quick category shortcuts, Previous/Next sound switching, Timer sheet, Volume control, and Favorite star toggle.

---

## 4. Home Screen Specifications

- **Full-Bleed Illustrated Night Sky:** Original Luniva storybook nighttime sky featuring a smiling golden moon, fluffy pastel clouds, twinkling yellow stars, and rolling green/teal sleepy hills (`img_illustrated_home_sky`).
- **Luniva Branding:** Friendly rounded wordmark (`Fredoka`) + subtitle at the top.
- **Large Central Play Button:** Tactile circular golden-yellow Play button (with subtle pulsing moonlight halo when playing) showing the active/last played sound name directly beneath it so returning parents restart playback in one tap.
- **4 Illustrated Shortcut Buttons:** Rounded, colorful, generous-touch-target shortcuts arranged cleanly below the Play button:
  1. **Sounds** (opens Sound Library)
  2. **Favorites** (opens Favorites)
  3. **Timer** (opens Sleep Timer sheet directly; shows live remaining countdown when active)
  4. **Settings** (opens Settings)

---

## 5. Sound Library & Categories

A bright, clean 2-column (3-column on tablets) illustrated sound tile grid organized into **4 categories** (22 locally playable offline sounds):

### 1. Household (8 Sounds)
1. **Hair Dryer** — Warm Orange (`#F28B3C`) — `hair_dryer.wav`
2. **Washing Machine** — Ocean Teal (`#2E9BB8`) — `washing_machine.wav`
3. **Vacuum Cleaner** — Soft Purple (`#8E5CE6`) — `vacuum_cleaner.wav`
4. **Electric Fan** — Sky Blue (`#3B9BE8`) — `electric_fan.wav`
5. **Shower** — Bright Turquoise (`#1FB6AA`) — `shower.wav`
6. **Air Conditioner** — Soft Periwinkle (`#5D7CE6`) — `air_conditioner.wav`
7. **Car Engine** — Warm Amber (`#E09A34`) — `car_engine.wav`
8. **Train** — Berry Magenta (`#C84B8B`) — `train.wav`

### 2. Baby Sounds (5 Sounds)
9. **Heartbeat** — Rose Pink (`#E85D8A`) — `heartbeat.wav`
10. **Womb Sound** — Warm Coral (`#D65C75`) — `womb_sound.wav`
11. **Gentle Shushing** — Lavender Purple (`#946BE8`) — `gentle_shushing.wav`
12. **Soft Breathing** — Twilight Indigo (`#5B6AD0`) — `soft_breathing.wav`
13. **White Noise** — Soft Blue (`#5A8DEE`) — `white_noise.wav`

### 3. Nature (6 Sounds)
14. **Rain** — Turquoise (`#23A9B5`) — `rain.wav`
15. **Ocean Waves** — Ocean Blue (`#2576D2`) — `ocean_waves.wav`
16. **Flowing Water** — Aqua Green (`#2BB89A`) — `flowing_water.wav`
17. **Forest** — Soft Forest Green (`#3FA36C`) — `forest.wav`
18. **Wind** — Mint Teal (`#4E9D98`) — `wind.wav`
19. **Birds** — Meadow Green (`#57B368`) — `birds.wav`

### 4. Sleep Music (3 Sounds)
20. **Music Box** — Royal Violet (`#7B5CE0`) — `music_box.wav`
21. **Gentle Piano** — Night Blue (`#3554B8`) — `gentle_piano.wav`
22. **Lullaby** — Starry Golden Indigo (`#4B46A8`) — `lullaby.wav`

Each grid tile features:
- Distinctive vibrant sound color backdrop
- Original custom vector illustration icon
- Sound title
- Favorite **star** toggle button (`Icons.Rounded.Star` / `Icons.Rounded.StarOutline`)
- Tapping any tile immediately starts real audio playback and navigates to the Main Sound Player.

---

## 6. Main Sound Player Design

The centerpiece of Luniva. When switching sounds via Previous/Next or category shortcuts, the background color animates smoothly (`animateColorAsState`) and the large central illustration transitions cleanly (`AnimatedContent`).

### Vertical Layout (Top to Bottom)
1. **Top Utility Bar:**
   - Back button
   - **Sleep Timer Pill** (shows `Timer` or live countdown `MM:SS`; opens Sleep Timer sheet)
   - Favorite Star toggle
2. **Sound Category Shortcuts Row:** Compact scrollable pills (`Household`, `Baby Sounds`, `Nature`, `Sleep Music`) allowing instant jumps to any category's sounds without leaving the player.
3. **Large Central Sound Illustration:** Custom animated Compose `Canvas` artwork inside a soft glowing circle (e.g., orange hair dryer with warm air swirls, turquoise raincloud with falling raindrops, pink pulsing heart, colorful tumbling washing machine, blue rolling ocean waves, soft blue sound ripples).
4. **Sound Name & Category Label:** Centered `Fredoka` display headline.
5. **Primary Transport Controls:**
   - **Previous Sound** button (cycles cleanly across the sound catalog)
   - **Large Play / Pause** button (`84.dp`, cream-white circular tactile surface)
   - **Next Sound** button (cycles cleanly across the sound catalog)
6. **Compact Volume Control:** Rounded translucent bar with mute/low/high icons and responsive `Slider` directly mapped to `ExoPlayer.volume`.
7. **No Progress Bar:** Continuous looping sleep sounds intentionally omit any seek bar or timeline.

---

## 7. Bottom Mini-Player Design (Strict Requirement)

Displayed at the bottom of non-player screens (`Home`, `Sound Library`, `Favorites`, `Settings`) whenever an audio session is active.

### Included Elements
- Small rounded badge showing the active sound's color and custom illustration icon
- Active sound name (and optional subtle "Playing / Paused" label)
- **Play / Pause** circular button
- **Close / Stop** button (`Icons.Rounded.Close`)

### Explicitly Excluded Elements
- **NO progress bar** (`LinearProgressIndicator` / `CircularProgressIndicator`)
- **NO seek bar** (`Slider`)
- **NO timeline, elapsed time, total duration, or playback position indicator**

Tapping the mini-player body re-opens the full Main Sound Player immediately without interrupting playback.

---

## 8. Playback Behavior & Audio Engine

Powered by **AndroidX Media3 (`ExoPlayer` + `MediaSessionService`)**:
- `LunivaPlaybackService` owns the `ExoPlayer` instance and `MediaSession`, surviving normal Activity destruction and screen lock.
- **Continuous Looping:** `Player.REPEAT_MODE_ONE` paired with equal-power crossfaded `.wav` files for seamless playback.
- **Previous / Next:** Handled in both UI (`LunivaViewModel` / `LunivaAudioController`) and service/catalog ordering so switching tracks seamlessly transitions audio, metadata, notification title, and player visuals.
- **Audio Focus & Interruptions:** `AudioAttributes(USAGE_MEDIA, AUDIO_CONTENT_TYPE_MUSIC)` with `handleAudioFocus = true` handles phone calls and competing audio cleanly.
- **Headphone Disconnection:** `setHandleAudioBecomingNoisy(true)` automatically pauses audio if headphones disconnect.
- **Lock-Screen & Notification Controls:** Exposed automatically via `MediaSession` with `PendingIntent` back to `MainActivity`.
- **Foreground Service Compliance:** Declared with `android:foregroundServiceType="mediaPlayback"` and `FOREGROUND_SERVICE_MEDIA_PLAYBACK` + `WAKE_LOCK`.

---

## 9. Timer Behavior

- **Options:** `15`, `30`, `45`, `60`, `90` minutes + Custom minute input (`1–480` min).
- **Execution:** Driven inside `LunivaPlaybackService` by `SleepTimerController` using `SystemClock.elapsedRealtime()` so countdowns continue accurately with the screen locked or app backgrounded.
- **Gradual Fade-Out:** Optional toggle smoothly lowers playback volume over the final 30 seconds before automatically pausing playback and restoring the user's volume level for the next session.
- **Separation from Playback Progress:** Timer countdown is an independent utility control and is never rendered as a media seek/progress bar.

---

## 10. Favorites

- Every sound tile in the Sound Library and the Main Player top bar includes a **Favorite Star** toggle.
- Persisted locally offline via **Jetpack DataStore** (`favoriteSoundIds`) and surfaced on the dedicated **Favorites** screen in the same illustrated tile grid style.

---

## 11. Settings

Minimal, clear, bedtime-friendly settings screen:
- **Language Info:** Resource-based English (`values/strings.xml`) & Turkish (`values-tr/strings.xml`) localization support.
- **Timer Preferences:** Gradual 30-second fade-out switch & default volume slider.
- **Safe Listening Guidance:** Non-medical notice and safe distance/volume advice for caregivers.
- **Monetization & Legal Placeholders (Honest Status):** Clear status for upcoming Phase 3 Google Play Billing (Premium / Restore Purchases), Privacy Policy, Terms of Service, and Support—with no fake purchases or dead-end buttons.
- **App Version:** Displayed dynamically from `BuildConfig.VERSION_NAME`.

---

## 12. Monetization Architecture (Planned — Phase 3)

- **Free Tier:** Core sounds, sleep timer, background playback, and non-intrusive banner/interstitial placements ONLY outside active audio playback (zero audio ads, never interrupting bedtime playback).
- **Premium Tier:** Ad-free experience, additional premium sound packs, and advanced sound options via **Google Play Billing Library** (`BillingClient`) with real entitlement verification and Restore Purchases.
- **Google Mobile Ads SDK:** Test ad unit IDs during development; Google Play Families policy compliance.
- **Strict Rule:** Purchases and premium status are never simulated.

---

## 13. Technical Architecture

- **Architecture Pattern:** MVVM (`ViewModel` + `StateFlow` + `collectAsStateWithLifecycle`) + Repository pattern + Manual DI (`LunivaAppContainer`).
- **Packages:**
  - `com.luniva.core.theme` — Color palette, Fredoka/Nunito typography, Material 3 theme
  - `com.luniva.core.navigation` — `LunivaRoutes`, `LunivaApp`
  - `com.luniva.data.models` — `SoundCategory`, `SoundItem`, `SoundIllustrationType`
  - `com.luniva.data.repositories` — `SoundCatalogRepository` (AssetManager-verified catalog)
  - `com.luniva.data.preferences` — `LunivaPreferences` (DataStore persistence)
  - `com.luniva.audio.service` — `LunivaPlaybackService`, `LunivaPlaybackStateHolder`, `LunivaSessionCommands`
  - `com.luniva.audio.player` — `LunivaAudioController` (`MediaController` bridge)
  - `com.luniva.audio.timer` — `SleepTimerController`
  - `com.luniva.features.illustrations` — `SoundArtworkCanvas` (original animated Compose vector art for all 22 sounds)
  - `com.luniva.features.home` — `HomeScreen`
  - `com.luniva.features.library` — `SoundLibraryScreen`
  - `com.luniva.features.player` — `SoundPlayerScreen`, `SleepTimerSheet`
  - `com.luniva.features.favorites` — `FavoritesScreen`
  - `com.luniva.features.settings` — `SettingsScreen`
  - `com.luniva.features.common` — `LunivaViewModel`, `LunivaMiniPlayer`, `SoundGridTile`

---

## 14. Asset Requirements

- **Home Sky Illustration:** `res/drawable/img_illustrated_home_sky_*.jpg` (original storybook moon, stars, clouds, hills).
- **Sound Illustrations:** 22 original, resolution-independent Compose `Canvas` illustrations (`SoundArtworkCanvas.kt`) with gentle animations during playback.
- **Local Audio Assets:** 22 original, royalty-free, seamlessly crossfaded `.wav` files bundled in `app/src/main/assets/sounds/` (16 kHz mono 16-bit PCM, verified at runtime via `AssetManager`).
- **Fonts:** Bundled `res/font/fredoka.ttf` and `res/font/nunito.ttf`.

---

## 15. Implementation Phases

- **Phase 1 — Core Experience (Current):**
  - `LUNIVA_DESIGN_SPEC.md` in project root
  - Colorful illustrated theme, typography, and 22 original sound illustrations + 22 local looping audio assets
  - Illustrated Home screen with large Play button & 4 shortcuts
  - 4-category illustrated Sound Library grid with favorite stars
  - Per-sound colorful Main Sound Player with Previous/Next, Play/Pause, Volume, Category shortcuts, and Timer
  - Compact Bottom Mini-Player strictly without any progress bar / seek bar / timeline
  - Media3 `ExoPlayer` + `MediaSessionService` background playback & background sleep timer
  - Automated JVM / Robolectric verification tests
- **Phase 2 — Persistence & Polish:**
  - Extended Room database (if needed for multi-track presets), in-app language picker (`AppCompatDelegate.setApplicationLocales`), full legal & support pages
- **Phase 3 — Monetization & Release:**
  - Real Google Play Billing integration (`BillingClient`), real entitlement verification & Restore Purchases, Google Mobile Ads SDK integration (strictly outside active playback), Play Console release prep
