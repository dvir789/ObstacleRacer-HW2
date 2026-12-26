# ObstacleRacer — Homework 2

ObstacleRacer is a military aviation-themed Android arcade game. Move across a five-lane, ten-row road, avoid incoming fighter jets, and collect coins.

## How to play

Choose a mission on the main menu:

- **Slow mode:** steer with buttons; the road advances every 700 ms.
- **Fast mode:** steer with buttons; the road advances every 350 ms.
- **Sensor mode:** tilt left or right to steer. Hold the device comfortably when the game starts: that angle becomes neutral. Tilt the top forward for fast speed (250 ms), back for slow speed (700 ms), and return to neutral for normal speed (500 ms). The sensor speed indicator shows the current level. If no accelerometer is available, buttons are provided.

Each tick adds 10 game meters. Each coin is worth 100 points, and the score is distance plus coin points. You have three lives; a collision consumes one and plays a crash sound and vibration when supported. At Game Over, play again or return to the menu.

## High scores and location

The ten highest completed games are stored locally, sorted by score. The leaderboard and geographic map are separate Fragments; selecting a score centers the map on its recorded location when available. Map data © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright).

Location is optional. The app requests foreground location permission and accepts approximate location; a score is saved even if permission or location is unavailable. It uses a recent valid fix or a short location request, and does not continuously track location. A pending fix may be canceled when the app leaves the foreground.

Map tiles require internet access unless already cached. An emulator reports its simulated GPS location, which may differ from the computer's physical location; set it using the emulator location controls.

## Implementation

The app uses Kotlin, Android XML Views, a GridLayout game board, Android sensors, SoundPool, SharedPreferences with JSON, AndroidX Fragments, and [osmdroid](https://github.com/osmdroid/osmdroid) 6.1.20 for the interactive OpenStreetMap view. JUnit supplies local unit tests.

GameManager owns gameplay rules; GameActivity renders and runs the game; TiltController handles sensor input; the score repository and application-scoped location coordinator manage local scores and bounded location requests. HighScoresActivity coordinates the leaderboard and map Fragments.

## Build and run

1. Clone `https://github.com/dvir789/ObstacleRacer-HW2.git` and open the project in Android Studio.
2. Install the required Android SDK and allow Gradle to sync. The current project requires an API 26 or newer device or emulator.
3. Run the app configuration, or build and test from the project root:

   ```powershell
   .\gradlew.bat assembleDebug testDebugUnitTest
   ```
