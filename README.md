# ObstacleRacer

ObstacleRacer is an Android arcade game in which the player avoids incoming fighter jets on a three-lane course.

## How to play

- Use the left and right buttons to move between the three lanes on a five-row board.
- Obstacles appear at random and move down the board.
- You start with three lives. A collision costs one life and triggers vibration feedback on supported devices.
- When all lives are lost, the game ends. Select **Play Again** to restart.

## Technologies

The game uses Kotlin, the Android SDK, XML Views, and a `GridLayout`. It does not use Canvas or absolute X/Y positioning.

## Run the project

1. Clone the repository:
   ```bash
   git clone https://github.com/dvir789/ObstacleRacer.git
   ```
2. Open the cloned project in Android Studio and allow Gradle to sync.
3. Select an emulator or Android device running **API 37 or higher** and run the `app` configuration.
