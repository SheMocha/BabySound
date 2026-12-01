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
- `mix_studio` — Mix Studio Screen (`Ready Mixes` & `My Mixes` tabs)
- `library` / `library?category={category}` — Illustrated Sound Library Grid
- `player/{soundId}` — Full-Screen Illustrated Multi-Sound Mixer & Player
- `favorites` — Saved Favorite Sounds Grid
- `settings` — Minimal Settings & Safe Listening Screen
- `premium` — Luniva Premium Plans & Google Play Billing Screen

### Navigation Flow
- From **Home**, parents can tap the large central **Play** button (immediately plays the last played or saved mix and opens the Multi-Sound Mixer), tap the featured **Mix Studio** card, or tap one of four large rounded shortcut pills: **Sounds**, **Favorites**, **Timer**, and **Settings**.
- On **Mix Studio**, **Sound Library**, **Favorites**, and **Settings**, a clean top navigation bar with back affordance keeps navigation simple and clutter-free, while the compact **Bottom Mini-Player** floats above the system navigation bar whenever audio is active.
- On **Multi-Sound Mixer & Player**, full-screen color immersion takes over with the active mix bar + **Save Mix** button, multi-track volume rack, Timer sheet, Master Volume control, Previous/Next spotlight switching, and Favorite star toggle.

---

## 4. Home Screen Specifications

- **Full-Bleed Illustrated Night Sky:** Original Luniva storybook nighttime sky featuring a smiling golden moon, fluffy pastel clouds, twinkling yellow stars, and rolling green/teal sleepy hills (`img_illustrated_home_sky`).
- **Luniva Branding:** Friendly rounded wordmark (`Fredoka`) + subtitle at the top.
- **Large Central Play Button:** Tactile circular golden-yellow Play button (with subtle pulsing moonlight halo when playing) showing the active/last played sound name directly beneath it so returning parents restart playback in one tap.
- **Recently Played Strip (Phase 2):** Horizontal scrollable row of colorful illustrated sound pills (`home_recent_section` / `home_recent_row`) displayed when the user has playback history. Shows up to 10 deduplicated most-recently-played sounds; tapping any pill immediately starts playback and opens the Main Sound Player.
- **Featured Mix Studio Card + 4 Illustrated Shortcut Buttons:** Rounded, colorful, generous-touch-target shortcuts arranged cleanly below the Play button:
  - **Mix Studio** (featured full-width card showing total Ready + Custom mix count, opens `MixStudioScreen`)
  1. **Sounds** (opens Sound Library)
  2. **Favorites** (opens Favorites)
  3. **Timer** (opens Sleep Timer sheet directly; shows live remaining countdown when active)
  4. **Settings** (opens Settings)
- **Rotation & Screen-Size Resilience:** Wrapped in `BoxWithConstraints` + vertical scroll so landscape orientation and compact screens remain cleanly usable without overlapping controls.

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

## 6. Main Multi-Sound Mixer & Player Screen Design

The centerpiece of Luniva is a **real simultaneous Multi-Sound Mixer** modeled after the primary reference layout (`com.dreamstudio.babysleepsounds`), preserving per-sound animated vibrant colors (`animateColorAsState`) and large central custom vector artwork (`AnimatedContent`).

### Vertical Layout (Top to Bottom)
1. **Top Utility Bar:**
   - Left: Back button + **Favorite Star** toggle (for the currently spotlighted sound)
   - Center: **Large Sleep Timer Pill** (`Timer` or live countdown `MM:SS`; controls the **entire** multi-sound mixer)
   - Right: **Master Volume Control Pill** (displays live `%` and toggles quick inline Master Volume slider)
2. **Multi-Track Mixer Rack (`mixer_tracks_row`):**
   - Scrollable horizontal rack displaying every sound currently in the mix (supports up to **8 simultaneous tracks**, verified for 5+ simultaneous tracks) plus an **`+ Add Sound`** card (`mixer_add_sound_button`).
   - Each **Mixer Track Card** contains:
     - Active **Enable / Disable** toggle (`On` / `Off`) — independently turns that track on or off without affecting any other track
     - **Track Settings** button (`Icons.Rounded.Tune`) — opens `TrackSettingsSheet` (enable toggle, precise volume slider, **Change Sound**, **Remove from Mix**)
     - Sound illustration icon — tapping updates the large central spotlight illustration & background theme **without stopping any active tracks**
     - Sound title & live percentage
     - **Individual Volume Slider (`0–100%`) directly below the sound icon**
   - **`SoundPickerSheet`:** Categorized grid of all 22 sounds showing `"In Mix"` indicators (preventing duplicate tracks) and `"PRO"` badges for locked Premium sounds (opening `PremiumScreen` without interrupting active playback).
3. **Large Central Sound Illustration:** Custom animated Compose `Canvas` artwork of the selected track inside a soft glowing circle, with sound title and category below.
4. **Bottom Controls:**
   - **Previous** / **Large Play-Pause** (plays or pauses ALL enabled tracks together) / **Next**
   - Always-accessible **Master Volume Slider** scaling all active tracks proportionally without overwriting individual track volumes.
5. **No Progress Bar:** Continuous looping sleep sounds intentionally omit any seek bar or timeline.

---

## 7. Bottom Mini-Player Design (Redesigned Black Media Card)

Displayed as a large, horizontally spacious **black Android media player card** anchored to the bottom of non-player screens (`Home`, `Mix Studio`, `Sound Library`, `Favorites`, `Settings`, `Premium`) whenever an audio session is active. Remains completely independent from the Android system notification and lock-screen media controls (`MediaSessionService`).

### Visual & Layout Characteristics
- **Card Surface:** Deep black-charcoal vertical gradient (`#14151B` → `#070709`), large `28.dp` rounded corners, subtle `1.dp` light border, `18.dp` elevation shadow, responsive max width (`560.dp`) with compact-screen adjustments (`< 360.dp`), and `navigationBarsPadding()`.
- **Visibility & Layout Guards:** Automatically hidden on `SoundPlayerScreen`, while `SleepTimerSheet` is open, or while the IME soft keyboard is visible. All non-player scrollable screens reserve `224.dp–248.dp` bottom clearance whenever the mini-player is active so controls and bottom list items are never obscured.

### Top Section
- **Left (Rounded Square Artwork — `62.dp` / `54.dp` compact):**
  - Ready Mix active → `PresetArtworkCanvas` on preset gradient.
  - Saved Custom Mix or ad-hoc multi-sound mix active → composite layered multi-track `SoundArtworkCanvas` artwork on active track colors.
  - Single sound active → `SoundArtworkCanvas` on sound gradient.
- **Center (Tappable area opening the full Multi-Sound Mixer):**
  - App title: `"Luniva"` (crisp white bold).
  - Active sound or mix title (`MiniPlayerStateMapper.resolveDisplayMode`): Ready Mix title, saved Custom Mix name, localized `"Custom Mix"` / `"Özel Miks"` when multiple ad-hoc tracks play simultaneously (never masquerading as a single sound), or single sound title, plus active track count badge when `> 1`.
  - Secondary hint: `"Tap to open"` / `"Açmak için dokun"` (muted gray).
- **Right (Functional Controls Only):**
  - Circular white **Play / Pause** button controlling the entire active mix.
  - Subtle gray **Close / Stop** button stopping all active tracks and dismissing the mini-player.
  - **Cast / Device Output Icon Strictly Omitted:** Because Luniva does not implement Cast / MediaRouter output switching, no decorative or nonfunctional Cast icon is rendered.

### Middle Section — Stopwatch Timer Shortcuts (`15`, `30`, `60` min)
- Three custom-drawn outlined stopwatch icon buttons displaying `15`, `30`, and `60` centered inside, meeting `>= 48.dp` touch targets.
- **Interaction Rule (`LunivaViewModel.selectOrToggleTimerShortcut`):**
  - Tapping the currently active shortcut duration **cancels** the timer.
  - Tapping a different shortcut (or when no timer is active) **starts or replaces** the sleep timer for the **entire** active mix (fading and stopping all simultaneous tracks together on expiry).
- Active shortcut highlights with `LunivaWarmYellow` stroke, text, and soft glow fill.

### Bottom Section — Honest Non-Seeking Playback Progress Bar (`MiniPlayerProgressModel`)
- **Finite Sleep Timer Active:**
  - Left: Elapsed timer duration (`MM:SS` / `H:MM:SS`).
  - Center: Read-only horizontal rail filling `0f..1f` (`SleepTimerState.elapsedProgress`) with crisp white progress dot (strictly non-seeking — no `Slider`).
  - Right: Live remaining countdown (`-MM:SS` / `-H:MM:SS`).
- **Continuous Infinite Looping Mode (No Finite Timer Active):**
  - Left: Real elapsed playback session time driven by `PlaybackSessionClock` inside `LunivaPlaybackService` (accumulates strictly while playing, pauses cleanly on pause, resumes without drift, resets on stop or mix load).
  - Center: Calm read-only continuous ambient rail indicator (gently gliding while playing, dim static indicator while paused) — **never** fakes a percentage of a nonexistent total duration.
  - Right: `∞` continuous loop symbol — **never** invents a fake total duration.
- **Explicitly Excluded:** Zero seeking `Slider`, zero fake Cast button, zero fake total durations, zero advertisements.

---

## 8. Simultaneous Multi-Track Audio Mixer & Playback Engine

Powered by **AndroidX Media3 (`ExoPlayer` + `SimpleBasePlayer` + `MediaSessionService`)** via `MultiTrackAudioMixer`:
- **True Simultaneous Playback (`MAX_SIMULTANEOUS_TRACKS = 8`):** Every enabled track owns its own independent `ExoTrackAudioPlayer` wrapping a dedicated `ExoPlayer` configured with `Player.REPEAT_MODE_ONE`, `C.WAKE_MODE_LOCAL`, `handleAudioFocus = false`, and `handleAudioBecomingNoisy = false`.
- **No Track Interference:** Adding or activating a sound from the Mixer, Sound Library, Favorites, or Recently Played **never** stops existing active tracks. Disabling or removing a track releases **only** that track's `ExoPlayer` while all remaining tracks continue playing uninterrupted. Duplicate players for the same `soundId` are prevented by design.
- **Independent & Master Volume Calculation:** Each track's effective output volume is computed continuously as:
  `effectiveVolume = clamp(trackVolume * masterVolume * fadeMultiplier * duckMultiplier, 0f, 1f)`
  Adjusting an individual slider alters only that track; adjusting Master Volume scales the complete mix without ever mutating saved individual track volumes.
- **Centralized Audio Focus (`AndroidAudioFocusCoordinator`):** `MultiTrackAudioMixer` requests Android AudioFocus (`AUDIOFOCUS_GAIN` with `USAGE_MEDIA` / `AUDIO_CONTENT_TYPE_MUSIC`) **once** for the entire mix so individual track players never steal focus from one another. Handles transient loss (pauses all tracks and auto-resumes on gain), ducking (scales all tracks to `0.25x`), and permanent loss (pauses all tracks cleanly).
- **Headphone Disconnection:** `LunivaPlaybackService` registers a single `BroadcastReceiver` for `AudioManager.ACTION_AUDIO_BECOMING_NOISY` that pauses all active tracks together.
- **Foreground Service & Lock-Screen Controls (`MixerSessionPlayer`):** `MediaSession` is backed by a Media3 `SimpleBasePlayer` adapter (`MixerSessionPlayer`) representing the complete mix (e.g., `"Hair Dryer + 4"`). System notification and lock-screen Play/Pause/Stop controls manage all active tracks together under `android:foregroundServiceType="mediaPlayback"`.

---

## 9. Timer Behavior (Synchronized Multi-Track)

- **Options:** `15`, `30`, `45`, `60`, `90` minutes + Custom minute input (`1–480` min), plus persisted **Default Timer Duration** (`0/Off, 15, 30, 45, 60, 90` min).
- **Execution:** Driven inside `LunivaPlaybackService` by `SleepTimerController` using `SystemClock.elapsedRealtime()` so countdowns remain accurate while backgrounded or with the screen locked.
- **Synchronized Fade-Out & Full Stop:** When gradual fade-out (`timer_fade_out`) is enabled, `SleepTimerController` drives `mixer.setFadeMultiplier(...)` over the final 30 seconds, fading **ALL active tracks together**. When the timer expires, `mixer.stopAllAndReleasePlayers(clearTracks = false)` stops and releases **all** track players cleanly while keeping the user's saved mix ready for the next bedtime session.
- **Separation from Playback Progress:** Timer countdown is an independent utility control and is never rendered as a media seek/progress bar.

---

## 10. Favorites & Recently Played Architecture (Phase 2)

### Favorites
- **Star Toggle:** Every `SoundGridTile` (Sound Library & Favorites) and the Main Sound Player top bar provides a star toggle (`Icons.Rounded.Star` / `Icons.Rounded.StarOutline`) that immediately updates state and persists via `LunivaPreferences.toggleFavorite(soundId)`.
- **Dedicated Favorites Screen (`FavoritesScreen`):** Displays saved favorite sounds in the same vibrant illustrated 2-column (3-column on wide screens) `SoundGridTile` layout. Tapping a favorite opens the Main Sound Player and starts playback immediately.
- **Empty State:** When no favorites are saved, displays an original illustrated sleeping moon, cloud, and twinkling stars artwork (`EmptyFavoritesIllustration`) with a friendly localized message and a **Browse Sounds** CTA.

### Recently Played
- **History Algorithm:** Pure helper `LunivaPreferences.buildUpdatedRecentHistory(currentIds, soundId, maxSize = 10)` promotes each played sound to index `0`, eliminates duplicates, and caps history at **10 sounds**.
- **Recording:** `LunivaViewModel.playSound()` and `startHomeQuickPlay()` record the played sound immediately via `LunivaPreferences.recordSoundPlayed(soundId)`.
- **Home Screen Integration:** `HomeScreen` maps `recentSoundIds` against the catalog and renders a horizontal scrollable strip of illustrated sound pills (`home_recent_<id>`). Tapping any pill immediately starts playback and navigates to the Main Sound Player.

---

## 11. Settings, Localization & Data Persistence (Phase 2)

### Settings Screen (`SettingsScreen`)
Minimal, illustrated, bedtime-friendly settings screen containing:
1. **Language Selection:** Device Default (`system`), English (`en`), Türkçe (`tr`) pill selector.
2. **Default Timer Duration:** Off (`0`), `15`, `30`, `45`, `60`, `90` min pill selector.
3. **Gradual Fade-Out Preference:** Toggle switch for 30-second gentle volume fade-out.
4. **Default Volume Preference:** Responsive slider (`5%–100%`) persisted offline and synced with active playback volume.
5. **Premium Status:** Displays honest current tier (`Free` / `Ücretsiz`).
6. **Restore Purchases Entry:** Opens an honest Phase 3 notice dialog explaining that Google Play Billing will be enabled in Phase 3 (never simulates purchases).
7. **Privacy Policy:** Dedicated localized dialog detailing offline-first storage and zero microphone/account collection.
8. **Terms of Service:** Dedicated localized dialog including non-medical disclaimer and safe crib listening guidance.
9. **Contact & Support:** Dialog displaying `support@luniva.app` with an `Intent.ACTION_SENDTO` (`mailto:`) action and graceful fallback message when no email client is installed.
10. **Application Version:** Dynamically rendered from `BuildConfig.VERSION_NAME` and `BuildConfig.VERSION_CODE`.

### Localization Approach (English & Turkish)
- **Full String Parity:** All user-facing UI text, sound names, category titles, dialogs, timer labels, and accessibility content descriptions live in `res/values/strings.xml` (English) and `res/values-tr/strings.xml` (Turkish) with zero hardcoded UI strings.
- **Default Resolution (`LocaleHelper.resolveLocale`):** Uses Turkish (`tr`) when device language is Turkish, and defaults to English (`en`) for all other device languages.
- **Instant Live Switching Without Playback Interruption:** `MainActivity` provides a localized `Context` via `CompositionLocalProvider(LocalContext, LocalConfiguration)` keyed on `uiState.language`, so switching languages updates every screen immediately without recreating the Activity or interrupting Media3 audio playback.
- **Cold-Start Persistence:** `LocaleHelper` mirrors the selected language code to synchronous `SharedPreferences` (`luniva_locale_sync`) read inside `MainActivity.attachBaseContext()` so the chosen language is active immediately on cold app launch.
- **Localized Media Notification:** `LunivaAudioController.buildMediaItems()` resolves sound and category titles through `LocaleHelper.createLocalizedContext()` so lock-screen/notification controls reflect the active app language.

### Local Data Persistence (Jetpack DataStore)
All user preferences and history are persisted offline via **Jetpack DataStore Preferences** (`luniva_user_preferences`), keeping the app lightweight and zero-network without requiring Room SQLite tables yet:
| DataStore Key | Type | Default | Purpose |
|---|---|---|---|
| `last_played_sound_id` | `String` | `null` | Quick-play target on Home screen |
| `recent_sound_ids` | `String` (CSV) | `""` | Deduplicated MRU history (max 10) |
| `favorite_sound_ids` | `Set<String>` | `emptySet()` | Starred favorite sound IDs |
| `mixer_tracks_config` | `String` | `""` | Serialized multi-sound mixer tracks (`soundId:vol:enabled\|...`), restored on launch **without auto-playing** |
| `selected_sound_id` | `String` | `null` | Last spotlighted sound ID in the Mixer screen |
| `language_code` | `String` | `"system"` | `system`, `en`, or `tr` (mirrored to `luniva_locale_sync`) |
| `default_timer_minutes` | `Int` | `30` | Default timer preset (`0..480`) |
| `default_volume` | `Float` | `0.80f` | Master volume level (`0.05f..1.0f`) |
| `timer_fade_out` | `Boolean` | `true` | 30-second gradual fade-out toggle |

---

## 12. Monetization Architecture (Phase 3 — Implemented)

### 12.1 Access Levels & Sound Access Control
Luniva defines **3 Premium purchase tiers** alongside a complete **Free** experience:
- **Free:** 12 designated core sounds across all 4 categories (`hair_dryer`, `washing_machine`, `electric_fan`, `shower`, `white_noise`, `heartbeat`, `gentle_shushing`, `rain`, `ocean_waves`, `forest`, `lullaby`, `music_box`), full background playback, sleep timer, favorites, recently played, localization, and strictly non-intrusive ads outside playback.
- **Premium Monthly (`PRODUCT_ID_MONTHLY_SUB`):** Recurring monthly subscription unlocking all 22 sounds and removing all advertisements.
- **Premium Yearly (`PRODUCT_ID_YEARLY_SUB`):** Recurring annual subscription with the same Premium benefits.
- **Lifetime Premium (`PRODUCT_ID_LIFETIME`):** One-time non-consumable purchase granting permanent Premium access and zero ads. Clearly separated from recurring subscriptions in UI copy and disclosures.

Free users see all 22 sounds in the Sound Library; the 10 Premium sounds (`vacuum_cleaner`, `air_conditioner`, `car_engine`, `train`, `womb_sound`, `soft_breathing`, `flowing_water`, `wind`, `birds`, `gentle_piano`) display a golden **Lock + PRO** badge. Tapping a locked sound opens `PremiumScreen` **without interrupting active playback**.

### 12.2 Google Play Billing Architecture
Implemented using official **Google Play Billing Library (`com.android.billingclient:billing-ktx:7.1.1`)** in `com.luniva.monetization.billing.LunivaBillingManager`:
- **Connection & Reconnection:** Connects on app startup (`LunivaApplication.onCreate`), refreshes on `MainActivity.onResume`, and uses bounded exponential backoff on `onBillingServiceDisconnected()`.
- **Dynamic Product Retrieval:** Queries `BillingClient.ProductType.SUBS` (Monthly & Yearly) and `BillingClient.ProductType.INAPP` (Lifetime) via `queryProductDetails`. All prices and billing periods are rendered dynamically from Google Play `ProductDetails` — **never invented or hardcoded**.
- **Purchase Flow:** Launches real Google Play Billing sheet via `billingClient.launchBillingFlow(activity, params)`. Never simulates purchases or unlocks Premium on button tap.
- **Pending Purchases & Acknowledgement:** Configured with `PendingPurchasesParams.newBuilder().enableOneTimeProducts().enablePrepaidPlans()`. Unacknowledged `PURCHASED` transactions are acknowledged via `acknowledgePurchase`; `PENDING` purchases surface an honest pending banner and **never unlock Premium early**.
- **Restore & Refresh:** Queries both `SUBS` and `INAPP` active purchases via `queryPurchasesAsync` and reconciles against `PremiumEntitlementManager`.

### 12.3 Product ID Configuration (Play Console Setup Required)
Configured in `com.luniva.monetization.config.MonetizationConfig` as documented placeholders that **must be created and activated** in Google Play Console under package `com.aistudio.luniva.kzmptr`:
| Tier | Constant | Placeholder Product ID | Google Play Type |
|---|---|---|---|
| Monthly Subscription | `PRODUCT_ID_MONTHLY_SUB` | `luniva_premium_monthly` | Subscription (`SUBS`, base plan monthly auto-renewing) |
| Yearly Subscription | `PRODUCT_ID_YEARLY_SUB` | `luniva_premium_yearly` | Subscription (`SUBS`, base plan yearly auto-renewing) |
| Lifetime Premium | `PRODUCT_ID_LIFETIME` | `luniva_premium_lifetime` | One-time product (`INAPP`, non-consumable) |

### 12.4 Premium Entitlement Logic & Verification Boundary
Managed centrally by `PremiumEntitlementManager` + pure `EntitlementResolver`:
- **Precedence:** `PREMIUM_LIFETIME` > `PREMIUM_YEARLY` > `PREMIUM_MONTHLY` > `FREE`.
- **Expiration, Cancellation & Refunds:** Whenever live Google Play `queryPurchasesAsync` succeeds (`BillingResponseCode.OK`), the returned active purchase list is authoritative. If a subscription expires, cancels past period end, or is refunded, `applyLivePlayPurchases` immediately downgrades to `FREE` and clears the local cache.
- **Bounded Offline Grace Cache:** Local DataStore (`luniva_entitlement_cache`) stores the last Google-Play-verified tier, SHA-256 purchase token hash, and verification timestamp so paying users retain access on offline restarts (subscriptions bounded to `OFFLINE_ENTITLEMENT_GRACE_MS = 72h`). Local cache is **never** trusted as standalone proof once online.
- **Production Backend Verification Requirement:** Client-side `OnDevicePlayBillingVerifier` validates Play purchase state and product IDs while Luniva has no custom backend. For strong anti-tampering protection in production, implement a backend service behind `PurchaseVerificationBridge` that validates `purchaseToken` via the **Google Play Developer API** (`purchases.subscriptionsv2.get` / `purchases.products.get`) and subscribes to **Real-Time Developer Notifications (RTDN)**.

### 12.5 AdMob Configuration & Strict Bedtime Safety Policy
Implemented with **Google Mobile Ads SDK (`play-services-ads:23.6.0`)**:
- **Development Test IDs (Active):**
  - App ID (`app/build.gradle.kts` `manifestPlaceholders["ADMOB_APP_ID"]`): `ca-app-pub-3940256099942544~3347511713`
  - Banner Ad Unit (`MonetizationConfig.TEST_BANNER_AD_UNIT_ID`): `ca-app-pub-3940256099942544/6300978111`
  - Interstitial Ad Unit (`MonetizationConfig.TEST_INTERSTITIAL_AD_UNIT_ID`): `ca-app-pub-3940256099942544/1033173712`
- **Production Configuration Locations:** Replace `manifestPlaceholders["ADMOB_APP_ID"]` in `app/build.gradle.kts` (release buildType) and `PROD_BANNER_AD_UNIT_ID` / `PROD_INTERSTITIAL_AD_UNIT_ID` in `MonetizationConfig.kt` before Play release.
- **Enforced Restrictions (`AdPlacementPolicy`):**
  - ZERO ads for Premium users (cached interstitials immediately cleared on upgrade).
  - ZERO audio ads.
  - ZERO ads during active audio playback (`isAudioPlaying == true`).
  - ZERO ads while sleep timer countdown is running (`isTimerActive == true`).
  - ZERO ads over Main Sound Player controls or inside the Bottom Mini-Player.
  - Banner ads appear strictly at the bottom of non-player browsing screens (`SoundLibraryScreen`, `FavoritesScreen`, `SettingsScreen`) when free, silent, timer inactive, and consent obtained.
  - Interstitial ads appear strictly at natural navigation returns while silent & timer inactive, capped at `>= 3 min` cooldown, `>= 4` navigations before first impression, and max `3` per session.
  - Configured with `RequestConfiguration.MAX_AD_CONTENT_RATING_G` for family safety.

### 12.6 Privacy & Consent Flow (Google UMP)
Implemented in `LunivaConsentAndAdManager` using **Google User Messaging Platform (`user-messaging-platform:3.1.0`)**:
- On launch (`MainActivity.onCreate`), requests `consentInfo.requestConsentInfoUpdate(...)` and shows the UMP consent form via `loadAndShowConsentFormIfRequired(activity)` where required (EEA/UK/regulated jurisdictions).
- `MobileAds.initialize` is invoked **only after** `consentInfo.canRequestAds()` returns `true`; non-personalized ad preferences are automatically respected via UMP/TCF signals.
- When `privacyOptionsRequirementStatus == REQUIRED`, `SettingsScreen` displays an **Ad Privacy Settings** row calling `UserMessagingPlatform.showPrivacyOptionsForm(activity)`.
- **Collected Data & Third-Party SDKs Disclosure:** No account registration; no microphone permission; preferences stored locally via DataStore; Google Play Billing processes payments; Google Mobile Ads & UMP process ad delivery/consent strictly for Free users. Disclosed clearly in both English and Turkish Privacy Policy dialogs.

### 12.7 Required Google Play Console & AdMob Setup
1. Create app entry in Google Play Console matching `applicationId = "com.aistudio.luniva.kzmptr"` (or your final production applicationId).
2. Upload a signed `.aab` to an **Internal Testing** track (required before Play Billing returns `ProductDetails`).
3. In **Monetize → Products → Subscriptions**, create and activate:
   - `luniva_premium_monthly` (monthly auto-renewing base plan)
   - `luniva_premium_yearly` (yearly auto-renewing base plan)
4. In **Monetize → Products → In-app products**, create and activate:
   - `luniva_premium_lifetime` (one-time non-consumable product)
5. Add Google accounts under **Setup → License testing** for sandbox billing tests.
6. In Google AdMob Console, register the Android app, configure GDPR/UMP funding choices messages, create real Banner & Interstitial ad unit IDs, and populate them for release builds only.
7. Complete Google Play **Data Safety** form disclosing Google Play Billing and Google Mobile Ads SDKs.

### 12.8 Monetization Testing Instructions (Play Console Sandbox)
1. Install the Internal Testing track build from Google Play on a physical Android device signed into a License Tester account.
2. Open `PremiumScreen` and confirm live localized prices load from Google Play (Monthly, Yearly, Lifetime).
3. Test **Monthly**, **Yearly**, and **Lifetime** purchases using Play's **"Test card, always approves"**, confirming acknowledgement, immediate unlocking of all 22 sounds, and removal of all ads.
4. Test **"Slow test card, approves after a few minutes"** to verify Pending Purchase banner displays and Premium remains locked until approval completes.
5. Test **"Test card, always declines"** and pressing Back in Play sheet to verify clean error/cancellation handling without unlocking Premium.
6. Test **Restore Purchases** after reinstalling/clearing app data on the same tester account.
7. Allow a test subscription to expire (5-minute sandbox period) and reopen app to verify `onResume` revokes entitlement back to Free and re-locks Premium sounds.
8. Verify Free users see test Banner ads ONLY on non-player screens while silent and with no timer active, and verify ads disappear immediately when playback or timer starts.

### 12.9 Production Release Checklist
- [ ] All 3 Play Console product IDs created, priced, and activated (`luniva_premium_monthly`, `luniva_premium_yearly`, `luniva_premium_lifetime`).
- [ ] Real AdMob App ID configured in release `manifestPlaceholders["ADMOB_APP_ID"]` and real Ad Unit IDs configured in `MonetizationConfig` (keeping test IDs for `BuildConfig.DEBUG`).
- [ ] UMP GDPR/privacy consent message published in AdMob Console.
- [ ] Privacy Policy & Terms of Service hosted at public URLs and linked in Play Console Store Listing + Data Safety form completed.
- [ ] Backend verification endpoint + RTDN implemented behind `PurchaseVerificationBridge` (recommended before large-scale launch).
- [ ] Release `.aab` signed with production upload key and verified end-to-end on Internal/Closed testing track.

---

## 13. Technical Architecture

- **Architecture Pattern:** MVVM (`ViewModel` + `StateFlow` + `collectAsStateWithLifecycle`) + Repository pattern + Manual DI (`LunivaAppContainer`).
- **Packages:**
  - `com.luniva.core.theme` — Color palette, Fredoka/Nunito typography, Material 3 theme
  - `com.luniva.core.navigation` — `LunivaRoutes`, `LunivaApp`
  - `com.luniva.core.utils` — `AppLanguage`, `LocaleHelper` (cold-start & Activity-safe live Compose localization)
  - `com.luniva.data.models` — `SoundCategory`, `SoundItem` (with `isPremium`), `SoundIllustrationType`
  - `com.luniva.data.mix` — `MixModels` (`MixTrackVolume`, `PresetMix`, `CustomMix`, `MixTrackSerializer`), `PresetMixCatalog` (6 built-in presets), `CustomMixRepository`
  - `com.luniva.data.database` — `LunivaDatabase` (Room SQLite), `CustomMixEntity`, `CustomMixDao`
  - `com.luniva.data.repositories` — `SoundCatalogRepository` (AssetManager-verified catalog with Free/Premium access filtering)
  - `com.luniva.data.preferences` — `LunivaPreferences` (DataStore persistence for favorites, recents, language, timer, fade-out, volume, active mixer restore)
  - `com.luniva.audio.mixer` — `MixerModels`, `MixerConfigSerializer`, `MultiTrackAudioMixer` (including atomic `loadMix`), `ExoTrackAudioPlayer`, `AndroidAudioFocusCoordinator`
  - `com.luniva.audio.service` — `LunivaPlaybackService`, `MixerSessionPlayer`, `LunivaPlaybackStateHolder`, `LunivaSessionCommands`
  - `com.luniva.audio.player` — `LunivaAudioController` (`MediaController` bridge dispatching multi-track mixer & mix-load commands)
  - `com.luniva.audio.timer` — `SleepTimerController`, `PlaybackSessionClock` (monotonic playing-only session clock & `PlaybackTimeFormatter`)
  - `com.luniva.monetization.config` — `MonetizationConfig` (Play product ID placeholders, AdMob test IDs, guardrails)
  - `com.luniva.monetization.entitlement` — `PremiumEntitlementModels`, `EntitlementResolver`, `PremiumEntitlementManager`
  - `com.luniva.monetization.billing` — `PurchaseVerificationBridge`, `OnDevicePlayBillingVerifier`, `LunivaBillingManager`
  - `com.luniva.monetization.ads` — `AdPlacementPolicy`, `LunivaConsentAndAdManager`, `LunivaAdBanner`
  - `com.luniva.features.illustrations` — `SoundArtworkCanvas` (original animated Compose vector art for all 22 sounds)
  - `com.luniva.features.mixstudio` — `MixStudioScreen` (`Ready Mixes` + `My Mixes`), `PresetArtworkCanvas` (6 preset artworks + empty state art), `MixDialogs` (`SaveOrEditMixDialog`, `RenameMixDialog`, `DeleteMixConfirmationDialog`, `CreateNewMixChooserSheet`)
  - `com.luniva.features.home` — `HomeScreen` (night sky, quick Play resuming saved mix, Recently Played strip, Mix Studio shortcut, 4 shortcuts, subtle PRO badge)
  - `com.luniva.features.library` — `SoundLibraryScreen` (Free/Premium tiles highlighting all active mixer tracks + gated banner)
  - `com.luniva.features.player` — `SoundPlayerScreen` (Multi-Sound Mixer UI + Active Mix Header & Save Mix flow), `MixerSheets` (`SoundPickerSheet`, `TrackSettingsSheet`), `SleepTimerSheet`
  - `com.luniva.features.favorites` — `FavoritesScreen` (illustrated grid + `EmptyFavoritesIllustration` + gated banner)
  - `com.luniva.features.premium` — `PremiumScreen` (`PremiumHeroIllustration`, dynamic Play plans, disclosures, legal dialogs)
  - `com.luniva.features.settings` — `SettingsScreen` (live entitlement status, real Restore Purchases, Ad Privacy options, gated banner)
  - `com.luniva.features.common` — `LunivaViewModel`, `MixerTrackUiModel`, `MiniPlayerStateMapper`, `LunivaMiniPlayer`, `SoundGridTile`

---

## 14. Asset Requirements

- **Home Sky Illustration:** `res/drawable/img_illustrated_home_sky_*.jpg` (original storybook moon, stars, clouds, hills).
- **Sound & Mix Illustrations:** 22 original Compose `Canvas` sound illustrations (`SoundArtworkCanvas.kt`), 6 original Mix Studio preset illustrations + `EmptyMyMixesIllustration` (`PresetArtworkCanvas.kt`), `EmptyFavoritesIllustration`, and `PremiumHeroIllustration`.
- **Local Audio Assets:** 22 original, royalty-free, seamlessly crossfaded `.wav` files bundled in `app/src/main/assets/sounds/` (16 kHz mono 16-bit PCM, verified at runtime via `AssetManager`).
- **Fonts:** Bundled `res/font/fredoka.ttf` and `res/font/nunito.ttf`.

---

## 15. Mix Studio — Ready Mixes & Custom Mix Library (Implemented)

### 15.1 Mix Studio Layout (`MixStudioScreen`)
Accessible from the Home screen's **Mix Studio** card and directly from the Multi-Sound Mixer top rack bar, `MixStudioScreen` preserves Luniva's colorful storybook aesthetic with two clearly separated tabs:
1. **Ready Mixes (`mix_studio_tab_ready`):** Displays 6 built-in curated bedtime sound blends with original `PresetArtworkCanvas` artwork, localized title & short description, track-volume chips, recommended timer badge, and one-tap **Play** button.
2. **My Mixes (`mix_studio_tab_my_mixes`):** Displays user-created custom mixes persisted locally in Room SQLite, each showing the user's exact verbatim mix name, sound count, optional timer badge, track chips, **Play**, **Edit**, and a **More** overflow menu (**Rename**, **Duplicate**, **Delete** with confirmation dialog). Empty state shows `EmptyMyMixesIllustration` + **Create Your First Mix** CTA.

### 15.2 Built-In Ready Mixes (`PresetMixCatalog`)
Every preset references strictly verified `.wav` files bundled in `app/src/main/assets/sounds/` (zero missing audio files):
| Preset ID | Title (EN / TR) | Tracks & Individual Volumes | Recommended Timer |
|---|---|---|---|
| `preset_deep_sleep` | Deep Sleep / Derin Uyku | `white_noise` 55% *(verified broadband noise mapping for Brown Noise)*, `rain` 30%, `heartbeat` 15% | 45 min |
| `preset_cozy_night` | Cozy Night / Huzurlu Gece | `rain` 45%, `wind` 20%, `forest` 20%, `heartbeat` 15% | 30 min |
| `preset_mothers_womb` | Mother's Womb / Anne Karnı | `womb_sound` 50%, `heartbeat` 35%, `gentle_shushing` 15% | 30 min |
| `preset_rainy_evening` | Rainy Evening / Yağmurlu Akşam | `rain` 50%, `wind` 20%, `ocean_waves` 15% *(verified deep rumble mapping for Thunder ambience)*, `white_noise` 15% | 60 min |
| `preset_soft_comfort` | Soft Comfort / Yumuşak Teselli | `white_noise` 40%, `gentle_shushing` 30%, `soft_breathing` 15%, `heartbeat` 15% | 30 min |
| `preset_nature_dream` | Nature Dream / Doğa Rüyası | `ocean_waves` 40%, `forest` 30%, `birds` 15%, `wind` 15% | 45 min |

### 15.3 Custom Mix Workflows & Preset Protection
- **Create Custom Mix:** Parents can either start from an empty mixer (`+ New Mix → Start Empty Mix`), add sounds & adjust independent sliders, then tap **Save Mix**, OR tap **Save Mix** directly from any active multi-sound mixer configuration.
- **Edit Custom Mix:** Tapping **Edit** on a saved mix loads its exact tracks and volumes into the live Mixer screen so changes are heard in real time. Tapping **Save** presents `SaveOrEditMixDialog` with two clearly separated actions:
  - **Save Changes** — updates the existing Room record in place (`lastModifiedAtEpochMs` refreshed, original ID preserved).
  - **Save as New Mix** — writes an independent copy with a new UUID, leaving the original mix untouched.
- **Modifying a Ready Mix:** Changing tracks or volumes while a built-in preset is active marks `isMixModified = true` in `MixerSnapshot` and offers **Save as New Mix** (recording `presetSourceId`). Built-in `PresetMixCatalog` definitions are strictly immutable and are **never** overwritten.
- **Duplicate / Rename / Delete:** Duplicating creates an independent UUID record; renaming updates the mix name (and updates the live active mix title if currently playing); deleting always requires explicit user confirmation via `DeleteMixConfirmationDialog`.

### 15.4 Local Room SQLite Persistence (`LunivaDatabase`)
Custom mixes are stored locally in Android **Room SQLite** (`luniva_app.db`, table `custom_mixes`) via `CustomMixEntity`, `CustomMixDao`, and `CustomMixRepository`:
| Column | Type | Notes |
|---|---|---|
| `id` | `TEXT PRIMARY KEY` | Stable UUID |
| `name` | `TEXT` | Exact user-entered name (preserved verbatim across language changes) |
| `createdAtEpochMs` | `INTEGER` | Creation timestamp |
| `lastModifiedAtEpochMs` | `INTEGER` | Last edit timestamp (used for descending sort order) |
| `tracksSerialized` | `TEXT` | Lightweight `soundId=0.700;soundId2=0.350` string (no binary audio data, no localized names) |
| `timerDurationMinutes` | `INTEGER NULL` | Optional saved timer duration (`1..480` min) |
| `presetSourceId` | `TEXT NULL` | Optional originating `PresetMix.id` |

### 15.5 Atomic Multi-Track Mix Loading (`MultiTrackAudioMixer.loadMix`)
Selecting any Ready Mix or Custom Mix dispatches `LunivaSessionCommands.ACTION_LOAD_MIX` to `LunivaPlaybackService`, where `MultiTrackAudioMixer.loadMix(...)`:
1. Stops and releases **every** previously active `ExoTrackAudioPlayer` (zero lingering tracks from a previous mix).
2. Deduplicates and validates incoming track specs up to `MAX_SIMULTANEOUS_TRACKS (8)`.
3. Loads exact sound IDs and exact individual volume levels into fresh independent looping players.
4. Starts all tracks simultaneously under a single centralized `AndroidAudioFocusCoordinator` request and updates `LunivaPlaybackStateHolder`, `LunivaMiniPlayer` title, and Media3 notification metadata.

---

## 16. Implementation Phases & Known Limitations

- **Phase 1 — Core Experience (Completed):** Illustrated theme, typography, 22 sound illustrations + 22 local looping `.wav` assets, Home, Sound Library, Main Player, compact Mini-Player without progress bar, Media3 background playback & timer.
- **Phase 2 — Favorites, Recently Played, Localization & Settings (Completed):** Star favorites + dedicated `FavoritesScreen`, deduplicated MRU Recently Played (max 10), full English & Turkish localization (`LocaleHelper`), Settings & DataStore persistence.
- **Phase 3 — Monetization, Consent & Entitlements (Completed in Code — Play Console / AdMob Live Setup Required):** Google Play Billing `7.1.1` (Monthly, Yearly, Lifetime), `PremiumEntitlementManager`, `PremiumScreen`, 12 Free + 10 Premium sounds, Google Mobile Ads `23.6.0` + UMP `3.1.0` + bedtime-safe `AdPlacementPolicy`.
- **Critical Fix — Real Simultaneous Multi-Sound Mixer (Completed in Code — Device Audio Verification Required):**
  - Replaced single-player architecture with `MultiTrackAudioMixer` supporting up to **8 simultaneous independent looping `ExoPlayer` tracks** (`ExoTrackAudioPlayer`).
  - Centralized Android AudioFocus (`AndroidAudioFocusCoordinator`) and `ACTION_AUDIO_BECOMING_NOISY` receiver so active tracks never compete with each other and pause/duck/resume cleanly together.
  - Media3 `SimpleBasePlayer` (`MixerSessionPlayer`) exposes lock-screen & notification Play/Pause/Stop controls for the complete mix inside foreground `LunivaPlaybackService`.
  - Rebuilt `SoundPlayerScreen` with reference-style Multi-Sound Mixer rack (per-track icon, enable toggle, settings sheet, individual volume slider directly below icon, `+ Add Sound` sheet, Master Volume, large central illustration, synchronized Sleep Timer).
  - Persists mixer track list, individual track volumes, selected track, and master volume in DataStore and restores them on launch **without auto-starting audio**.
- **Mix Studio — Custom Mixes & Preset Mix Library (Completed in Code — Device Audio & Restart Verification Required):**
  - Added `MixStudioScreen` with **Ready Mixes** (6 curated localized presets with original illustrations) and **My Mixes** (Room SQLite backed custom mixes).
  - Implemented Create, Save, Edit (**Save Changes** vs **Save as New Mix**), Rename, Duplicate, and Delete (with confirmation) workflows, plus atomic `MultiTrackAudioMixer.loadMix` switching with zero lingering old players.
- **Bottom Mini-Player Redesign (Completed in Code — Device Visual & Audio Verification Required):**
  - Redesigned `LunivaMiniPlayer` as a large black Android media card anchored to the bottom of non-player screens with rounded square artwork, `"Luniva"` + active mix/sound title + `"Tap to open"`, functional Play/Pause & Stop controls (omitting any nonfunctional Cast button), `15`/`30`/`60` min outlined stopwatch timer shortcuts with toggle/replace behavior, and an honest non-seeking progress bar (`PlaybackSessionClock` + `∞` for infinite loop; elapsed + progress rail + `-remaining` for finite timer).
  - Added IME keyboard and `SleepTimerSheet` visibility guards plus generous bottom clearance across all 6 non-player screens while keeping Android notification/lock-screen controls completely independent.
- **Known Limitations:**
  - Maximum simultaneous tracks is capped at `8` (`MultiTrackAudioMixer.MAX_SIMULTANEOUS_TRACKS`) to stay well within Android `AudioTrack` / hardware mixer resource limits across low-end and mid-range devices.
  - Cloud build sandbox lacks physical audio hardware and Android Emulator/ADB; all mixer orchestration, preset/custom mix atomic loading, Room entity/repository round-trip CRUD, mini-player state mapping, session elapsed clock pause/resume, timer shortcut toggle/replace, independent/master volume scaling, focus loss/ducking, timer fade-out/stop, and persistence rules are verified via deterministic JVM unit tests, while live audible multi-track output, visual layout across screen sizes, physical app cold-restart Room persistence, and lock-screen playback must be verified on a real Android device.
