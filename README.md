# Astraltrak

A minimalist celestial almanac for the Light Phone III: moon phases, sunrise and sunset, golden hour, eclipses, tides, and solstice/equinox dates on one screen. All celestial math runs on-device with no internet required; NOAA tide station data is used when connected.

## Features

**Moon Phases**: Current phase visualization, illumination percentage, and upcoming full, new, first quarter, and last quarter dates. Calculated from the synodic cycle (29.53 days).

**Sunrise and Sunset**: NOAA Solar Calculator algorithm. Accurate within 1-2 minutes globally. Includes solar noon and day length.

**Golden Hour**: Morning and evening windows when the sun is between 0 and 6 degrees above the horizon.

**Solstice and Equinox**: All four seasonal markers for the current year with a countdown to the next one.

**Eclipses**: Pre-computed solar and lunar eclipses through 2035. Solar eclipses are filtered by your location to show only those visible near you.

**Tides**: Hybrid online/offline. When connected and near a US coast, fetches station-accurate predictions from the NOAA Tides and Currents API. Otherwise falls back to an offline estimate based on lunar transit. About 80 NOAA stations are embedded, covering the US East Coast, Gulf Coast, West Coast, Alaska, and Hawaii.

**Location**: Searchable database of 486 cities across all continents and island regions. Manual latitude/longitude entry with custom labels. No GPS required.

**Settings**: Toggle each feature on or off. Invert colors (dark mode is the default, matching LightOS).

## Screenshots

<p align="center">
  <img src="docs/screenshots/01_moon_sun.png" width="200" />
  <img src="docs/screenshots/02_golden_hour_seasons.png" width="200" />
  <img src="docs/screenshots/03_eclipses.png" width="200" />
</p>

## Installation

### From Releases

Download the latest APK from [Releases](https://github.com/tyshi00/Astraltrak/releases) and install it over ADB:

```
adb install astraltrak-vX.Y.Z.apk
```

### From Source

Requires a GitHub token with the `read:packages` scope for the Light SDK packages. Add your credentials to `local.properties` in the project root:

```
gpr.user=YOUR_GITHUB_USERNAME
gpr.key=YOUR_GITHUB_TOKEN
```

Build and install to a connected Light Phone III:

```
./gradlew :tool:assembleDebug
adb install tool/build/outputs/apk/debug/tool-debug.apk
```

## Project Structure

```
tool/src/main/kotlin/com/tyshi00/astraltrak/
  astro/              Celestial math (pure Kotlin, no Android dependencies)
    SolarCalculator     NOAA/Meeus sunrise, sunset, solar elevation, golden hour
    MoonCalculator      Synodic cycle phase, illumination, upcoming events
    SeasonCalculator    Solstice and equinox dates (Meeus algorithm)
    EclipseData         Pre-computed eclipses 2025-2035 with visibility filtering
    TideCalculator      Offline tide estimate from lunar position
    NoaaTidesApi        NOAA CO-OPS API client with embedded station database
  data/               Room database, preferences repository, city database
  ui/                 Light SDK screens (Home, Settings, Location, City Search, Editors)
```

## Celestial Math

All astronomical calculations run offline:

- **Solar position**: Julian Day, solar declination, equation of time, and hour angle for arbitrary zenith angles.
- **Moon phase**: Synodic cycle from a known reference new moon (January 6, 2000). Illumination via cosine approximation.
- **Seasons**: Meeus Table 27.A initial estimates with periodic correction terms.
- **Eclipses**: Static dataset, not calculated. Central path coordinates allow rough location-based visibility checks for solar eclipses.
- **Tides (offline)**: Lunar transit approximation. Not accurate for local conditions, but gives a general high/low pattern.

## Credits

Built on the [Light SDK](https://github.com/lightphone/light-sdk) by The Light Phone (MIT). The original copyright notice is kept in [LICENSE](LICENSE), and the SDK's own README is kept in [README.light-sdk.md](README.light-sdk.md).

Tide data provided by the [NOAA Center for Operational Oceanographic Products and Services (CO-OPS)](https://tidesandcurrents.noaa.gov/) Tides and Currents API. No API key required.

Solar algorithms based on Jean Meeus, "Astronomical Algorithms" (Willmann-Bell), as implemented by the [NOAA Solar Calculator](https://gml.noaa.gov/grad/solcalc/).

## License

MIT. See [LICENSE](LICENSE).

## Disclaimer

Unofficial, independent open-source project — not affiliated with or endorsed by The Light Phone, Inc. Light Phone and Light OS are trademarks of The Light Phone, Inc.
