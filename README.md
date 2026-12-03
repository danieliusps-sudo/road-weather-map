# Road Weather Map

An Android app that shows the current state of Lithuanian roads. Firebase Authentication
gates access; signed-in users see every road weather station published by Via Lietuva as a
pin on a Google Map, can filter the pins by road, surface condition, air temperature and
active warnings, and can tap a pin for the station's full reading. The interface is fully
localised into English and Lithuanian with a built-in language switcher.

Kotlin, Jetpack Compose, Hilt, Retrofit + kotlinx.serialization, Maps Compose. Built as a
university lab assignment.

---

## Build verification status

**The project builds, its tests pass, and it runs on a device.** It was originally written
in an environment with no Android SDK and no access to Google's Maven repository, so none of
that could be checked at the time of writing. It has since been verified on Windows with
Android Studio.

| Checked | How |
| --- | --- |
| Compiles | `assembleDebug` and `assembleRelease` both succeed on AGP 8.7.3 / Kotlin 2.0.21 / JDK 21, with no errors and no warnings |
| Dependency set resolves | The pinned version matrix resolves, and Hilt's KSP processor generates the full component graph — which only happens if every injected dependency has a binding |
| Unit tests | `./gradlew test` — 34 tests green across the JSON wire contract, the DTO to domain mapper and the filter predicate |
| Runs on a device | Installed on an Android emulator (API 37): registration and sign-in through Firebase, a live `200` from the Eismo Info feed, markers drawn from real station data, filtering, the detail sheet and the language switcher all exercised |
| API response schema | Compared field by field against a live response from the endpoint |
| Localisation | `python3 tools/check_strings.py` — en/lt key parity, placeholder consistency, no unused and no undeclared string resources, locale list matches shipped translations |
| XML well-formedness | All resource files and the manifest parse |

Not yet checked: any API level below 33 (see Known issues), and any physical device — all
device testing so far has been on an emulator.

Dependency versions are pinned to a combination known to work together rather than to the
newest releases. If Android Studio's Upgrade Assistant offers newer versions, accept them
**as a complete set** (AGP, Kotlin, KSP, Hilt and the Compose compiler are version-locked to
each other) rather than one line at a time.

---

## Setup

The repository deliberately does not contain two files. Both are git-ignored because they
carry project-specific identifiers. Without them the project still builds, but the app does
not work.

### Prerequisites

- Android Studio (Ladybug or newer) or a standalone Android SDK with API 35
- JDK 17
- A device or emulator on API 26+ with Google Play services (the Maps SDK needs it)

### 1. `app/google-services.json` — Firebase Authentication

1. Open the [Firebase console](https://console.firebase.google.com/) and create a project.
2. Add an Android app to it with the package name **exactly** `lt.roadweather`. A mismatch
   here is the usual cause of sign-in failing with no obvious reason.
3. Under **Authentication → Sign-in method**, enable the **Email/Password** provider.
4. Download `google-services.json` and put it in `app/`.

The `com.google.gms.google-services` Gradle plugin hard-fails when the file is absent, so
`app/build.gradle.kts` applies it conditionally. A fresh clone therefore compiles and runs
without the file — but `FirebaseApp.initializeApp` returns `null`, `AuthRepository.isConfigured`
is `false`, and the login screen shows a "Firebase is not configured" message instead of
letting anyone sign in.

### 2. `secrets.properties` — Google Maps

1. In the [Google Cloud Console](https://console.cloud.google.com/), enable **Maps SDK for
   Android** and create an API key.
2. Create `secrets.properties` in the project root:

   ```properties
   MAPS_API_KEY=AIza...your-key...
   ```

The key is read at configuration time and injected into the manifest as the
`com.google.android.geo.API_KEY` metadata value. A committed `local.defaults.properties`
supplies a placeholder so a fresh clone still builds; with the placeholder in force the map
renders as **blank grey tiles** and logcat carries an authorisation failure from the Maps
SDK.

#### About keeping the key out of git

An API key shipped inside an APK is extractable — anyone can unzip the package and read the
manifest. Keeping it out of version control is housekeeping, not a security control: it
stops the key leaking into forks, CI logs and screenshots, and nothing more. The control
that actually matters is **restricting the key in Cloud Console** to the Android package
name `lt.roadweather` plus your signing certificate's SHA-1 fingerprint, so a copied key is
useless to anyone else. Do that before you share a build.

### 3. Build and run

```bash
./gradlew assembleDebug
./gradlew installDebug
```

Register an account on first launch, or create one in the Firebase console under
**Authentication → Users**.

---

## Tests and checks

Unit tests (JVM, no device needed):

```bash
./gradlew test
```

Three suites, all driven by `app/src/test/resources/weather-conditions-service.json` — a
ten-record fixture that reproduces the real feed's awkward cases:

- `JsonContractTest` — the payload decodes; unknown fields are ignored; an absent
  `perspejimai` key and an explicit `"perspejimai": null` both yield an empty list; null
  sensors survive as nulls; numbers really do arrive quoted.
- `StationMapperTest` — quoted numbers become numbers, `"6,2"` parses as 6.2, null readings
  stay null rather than becoming a plausible-looking zero, Lithuanian surface and
  precipitation wording maps to enum constants, unrecognised wording falls back to the raw
  text, records without an id or without usable coordinates are dropped without discarding
  the rest.
- `FilterLogicTest` — each criterion in isolation, criteria combining as a conjunction,
  inclusive range bounds, and the deliberate rule that stations with no temperature reading
  are hidden while a temperature range is set.

Localisation checker:

```bash
python3 tools/check_strings.py
```

It verifies that both `strings.xml` files are well-formed and declare the same keys, that
translated strings use the same format placeholders as their English originals (a dropped
`%1$s` is a crash, not a cosmetic bug), that every `R.string.*` referenced from Kotlin
exists, that no string resource is unused, and that `res/xml/locales_config.xml` matches the
shipped translations. It exits non-zero on failure, so it is usable as a CI step. Current
state: 106 keys in each language, all checks passing.

To re-check the wire contract against today's feed, replace the fixture and re-run the
tests:

```bash
curl -s https://eismoinfo.lt/weather-conditions-service \
  -o app/src/test/resources/weather-conditions-service.json
```

---

## Data source

`GET https://eismoinfo.lt/weather-conditions-service` — Via Lietuva's open road weather
feed, roughly 170–200 stations in a single JSON array of about 160 KB. The endpoint takes no
parameters and needs no key.

Two properties of the feed shape the whole data layer:

- **Every value is a quoted string or `null`**, numbers included. Every DTO field is
  therefore a nullable `String` with a default; conversion happens in `StationMapper`, where
  it is unit-testable. Typing a field as `Double` would let one malformed reading fail the
  entire response.
- **Sensors report independently**, so any field can be missing — as `null`, as an empty
  string, or by the key being absent altogether. All three collapse to `null` in the domain
  model, and the UI omits the row rather than inventing a zero.

Fields the app consumes:

| Field | Meaning | What the app does with it |
| --- | --- | --- |
| `id` | Station id | Marker key; fallback display name. Records without it are dropped |
| `lat`, `lng` | WGS84 coordinates | Marker position. Rejected if non-finite, out of range, or (0, 0) |
| `pavadinimas` | Station name | Sheet title; blank becomes `null` so the UI can localise a fallback |
| `irenginys` | Road code, e.g. `A01` | Road filter chips; part of the name fallback |
| `kilometras` | Kilometre marker | Shown with the road code |
| `surinkimo_data_unix` | Observation time, Unix **seconds** | Multiplied to millis, formatted in the user's locale and time zone |
| `surinkimo_data` | Pre-formatted timestamp | Fallback when the Unix value is absent |
| `oro_temperatura` | Air temperature °C | Detail sheet; the temperature range filter |
| `dangos_temperatura` | Road surface temperature °C | Detail sheet |
| `rasos_taskas`, `uzsalimo_taskas` | Dew point, freezing point °C | Detail sheet |
| `vejo_greitis_vidut`, `vejo_greitis_maks` | Mean and gust wind speed m/s | Detail sheet |
| `vejo_kryptis` | Wind direction, degrees | Detail sheet |
| `matomumas` | Visibility, metres | Detail sheet; switches to km past 1000 m |
| `sukibimo_koeficientas` | Friction coefficient | Detail sheet |
| `kelio_danga` | Surface state, Lithuanian free text | Normalised to `RoadSurface` by keyword; drives marker colour and the surface filter |
| `krituliu_tipas` | Precipitation, composed Lithuanian phrase | Normalised to a coarse `PrecipitationType`; the full phrase is kept and shown alongside |
| `krituliu_kiekis` | Precipitation amount, mm | Detail sheet |
| `perspejimai` | Warnings, `{pavadinimas, kodas}` | Red marker; warnings section; the warnings-only filter |

Ignored: the LKS94 `ilguma`/`platuma` pair and roughly twenty `konstrukcijos_temp_NNN`
bridge sensor fields. `ignoreUnknownKeys = true` discards those and means a field the
publisher adds later cannot break an installed build.

Free-text fields are matched by keyword rather than by equality, because the feed mixes bare
states (`"Šlapia"`) with qualified ones (`"Trumpalaikis lietus, silpnas"`), and an
exact-match table would silently degrade to UNKNOWN the first time the wording changed. Only
warning codes actually observed in live responses are translated (`WarningCatalog`);
anything else falls back to the feed's own Lithuanian wording, which is always present — an
unknown code degrades to untranslated-but-correct rather than to a blank row.

**Data source: Via Lietuva / eismoinfo.lt.** This attribution is shown in the app, in the
station detail sheet and on the settings screen. No licence terms are published for this
particular feed, so this project credits the source and makes no claim about the licence; if
you reuse the data, establish the terms with the publisher yourself.

---

## The authentication boundary, stated honestly

The assignment required that only authenticated users may query the API. What this app
actually does:

- **The eismoinfo.lt endpoint is public and unauthenticated.** Anyone can `curl` it.
- **The app refuses to call it while signed out.** The check lives in
  `StationRepositoryImpl.getStations`, at the single point where the request is made — not
  merely in the UI by hiding the map screen. Signed out, the repository returns an error
  without touching the network.
- **No Firebase token is ever sent to eismoinfo.lt.** Attaching a user's identity token to
  requests against an unrelated third-party host would leak it for no benefit whatsoever.

So the gate is **authorisation enforced inside this app**, not transport security on a
protected API. It satisfies the requirement as a client-side control and nothing more. A
determined user who wanted the data without signing in would skip the app and call the
endpoint directly; the gate is not, and cannot be, a defence against that.

Sign-in itself goes to Firebase over TLS, and Firebase SDK types never leave
`AuthRepositoryImpl` — the rest of the app sees only `AuthState` and an `AuthError` enum, so
raw SDK messages (English, technical, occasionally containing the email address) cannot
reach the UI.

---

## Assignment requirements

| Requirement | Where it is met |
| --- | --- |
| Only authenticated users may query the API | `StationRepositoryImpl.getStations` returns an error when `AuthRepository.currentUserId` is `null`; two separate `NavHost`s make the map unreachable while signed out |
| Authentication through an external service | Firebase Authentication, email + password, with registration in-app |
| The API exposes geographic coordinates | `lat`/`lng` on every station record; plausibility-checked in `StationMapper` |
| Data shown on a map, with filtering | Google Maps via Maps Compose, one pin per station, colour-coded by condition; filter sheet for road, surface, temperature range and warnings-only |
| No user-facing text hard-coded in source | All 106 strings in `strings.xml`; errors travel as `@StringRes` ids, never as resolved text, so they re-resolve after a language change; enforced by `tools/check_strings.py` |

---

## How it is put together

Layered, with Hilt wiring the layers at the `SingletonComponent` level.

- `core/` — `DataResult`, the feed's value-coercion helpers (`ApiValueParsing`), and
  `AppLocaleManager`.
- `data/remote/` — the Retrofit interface, the DTO mapped field for field from the feed, and
  wire-level constants kept out of `strings.xml` on purpose (a localisable endpoint URL is a
  bug waiting to happen).
- `data/mapper/` — `StationMapper`, where all of the feed's awkwardness is concentrated so
  that every case has a test instead of being scattered through the UI as defensive null
  checks.
- `data/repository/` — Firebase-backed auth, and the station repository with its in-memory
  cache and 60-second refresh floor. Pull-to-refresh passes `forceRefresh = true` to bypass
  it. The `catch` clauses are deliberately narrow: catching `Exception` would swallow
  `CancellationException` and break coroutine cancellation when the user leaves mid-request.
- `domain/` — `Station` and its enums, plus the repository interfaces. No Android or network
  types.
- `ui/` — Compose screens by feature (`auth`, `map`, `filter`, `settings`), a shared
  `common` package of components and formatters, theme, and navigation.

Two decisions worth knowing before you read the code:

**Filtering happens in the ViewModel, never in composition.** `MapViewModel` combines the
loaded stations with the current filter state and exposes the result as `PersistentList`s.
Compose treats `List` as an unstable type and compares unstable parameters by identity, so a
freshly allocated list would force recomposition of the map's subcomposition on every
emission.

**Markers are plain `Marker`s, not `MarkerComposable`.** The latter rasterises a Compose
subtree into a bitmap per marker, which is exactly what makes a few hundred pins stutter.
Around 200 native markers need no clustering. The seven `BitmapDescriptor`s are built once
and reused, and the legend's swatch colours are derived from the same hue values the Maps
SDK paints, so the legend cannot drift out of agreement with the map.

---

## Localisation

English (default) and Lithuanian, both complete. Only these two locales are packaged
(`resourceConfigurations`), which keeps library translations out of the APK.

The in-app switcher uses the AndroidX per-app locale API — a platform feature on API 33+ and
a library backport below it, which is why `MainActivity` extends `AppCompatActivity` and the
manifest carries the deliberately disabled `AppLocalesMetadataHolderService` marker.
"Follow the system language" is a first-class option rather than an absence of choice, and
language names are shown as endonyms ("Lietuvių", not "Lithuanian") so that someone who
cannot read the current interface language can still find their own.

Units live in `strings.xml` as positional templates, so a translation can place the unit
where its language expects it instead of always trailing the number.

---

## Dependency versions

| Component | Version |
| --- | --- |
| Gradle wrapper | 8.11.1 |
| Android Gradle Plugin | 8.7.3 |
| Kotlin (and the Compose compiler plugin) | 2.0.21 |
| KSP | 2.0.21-1.0.28 |
| compileSdk / targetSdk / minSdk | 35 / 35 / 26 |
| Java / JVM target | 17 |
| Compose BOM | 2024.12.01 |
| Hilt | 2.52 |
| Firebase BOM | 33.7.0 |
| google-services plugin | 4.4.2 |
| Maps Compose | 6.4.1 |
| Retrofit | 2.11.0 |
| kotlinx.serialization | 1.7.3 |
| OkHttp (logging interceptor) | 4.12.0 |
| kotlinx.collections.immutable | 0.3.8 |
| AndroidX Navigation Compose | 2.8.4 |
| AndroidX Lifecycle | 2.8.7 |
| JUnit 4 / kotlinx-coroutines-test | 4.13.2 / 1.9.0 |

Maps Compose deliberately does not pin `play-services-maps`; it resolves a compatible Maps
SDK transitively.

---

## Known issues

Found by an independent review of this codebase. The two highest-priority findings were
fixed at review time; four more were fixed after the first run on a device, once their
effect could actually be observed. What remains is listed below, roughly by user impact.

1. **The sign-in spinner is effectively invisible.** In `AuthForm`, the
   `CircularProgressIndicator` inside the submit button is drawn in the theme's primary
   colour on top of a primary-coloured button, and is given only a height constraint, so the
   arc is clipped as well. During sign-in the button simply looks inert. A two-line fix
   (`color = MaterialTheme.colorScheme.onPrimary` and `Modifier.size(20.dp)`).
2. **The station cache is not cleared on sign-out.** A second user signing in within the
   60-second refresh window is served the first user's snapshot. The payload is identical
   public data for every user, so this is hygiene rather than a leak.
3. **Exception handling is narrower than it should be.** `AuthViewModel.submit` catches only
   `AuthException`, and the repository's fetch catches only `IOException`, `HttpException`
   and `SerializationException`. Anything else escapes the coroutine and crashes the app,
   leaving the form stuck in its submitting state on the way out.
4. **The filter sheet is internally inconsistent.** "Reset" applies immediately, while
   "Apply" is the documented commit point for every other control in the sheet.
5. **Bottom sheets do not animate out.** Both the filter and detail sheets are removed from
   composition directly, so their exit animations never play.

One item is still unsettled: whether `AppCompatDelegate.setApplicationLocales` updates the
JVM default locale on API 26–32. If it does not, `Locale.getDefault()` in `Formatters` would
keep following the system language, so numbers and dates would be formatted in the system's
language rather than the chosen app language. Device testing so far has been on API 37 only.

### Fixed after first device testing

- Map zoom controls were disabled and tapping a marker forced the camera to zoom 11, which
  left no way back out to a country view. The controls are enabled and selecting a station
  now only re-centres.
- `StationMarkers` took a plain `Map`, an unstable type to the Compose compiler, so the
  ~200-marker loop re-ran on every recomposition. It now takes an `@Immutable` holder.
- `MapViewModel` re-filtered every station and rebuilt three lists whenever the selected
  station changed. Filtering now depends only on the data and the criteria.
- `Icons.Filled.Logout` replaced with the auto-mirrored variant, and
  `android:enableOnBackInvokedCallback="true"` added for the predictive-back API.

---

## Attribution

Road weather data: **Via Lietuva / eismoinfo.lt**. Maps: Google Maps SDK for Android.
Authentication: Firebase Authentication.
