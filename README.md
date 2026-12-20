Frontier Defense
A native Android tower-defense game targeting Android 10 (API 29) and newer.

Features
A 50,000 x 40,000 world with pan and pinch-to-zoom controls.
30 randomized tower emplacement pads and a configurable tower cap.
Build and upgrade towers, defend against moving enemy waves, and earn coins for kills.
In-game settings for tower count/cost/upgrade/power/fire rate/resilience and enemy health/spawn pace/speed/wave size; valid changes are saved immediately and restored on the next launch.
Tower placement requires confirmation. Game progress—including map position, towers, resources, score, wave schedule, and surviving enemies—is auto-saved and restored when the game is reopened.
Four enemies in each group of 20 have distinct, randomized resilience between 1.2x and 2.0x the configured enemy resilience.
Each game uses a saved randomized, smoothly curved enemy route and 30 randomized tower pads. Towers are randomly assigned an M1 homing missile launcher (96% of enemy speed, 4-14 second randomized lifetime, loitering/intercept behavior, 25%-90% of configured enemy resilience damage) or a T1 purple laser cannon (closest-enemy targeting within a randomized 700-10,000-unit range, randomized 0.75x-1.6x tower power).
M1 missile damage uses the configured base enemy resilience; the separate 1.2x-2.0x enemy resilience multipliers still determine each special enemy's health.
Each new wave permanently increases the saved Enemy Resilience setting by 12% and Enemy Speed by 19%. Enemies make seven randomized route stops (1.2-4.4 seconds each), then stagger their departures; randomized spawn intervals further vary spacing.
Wave-scaled Enemy Resilience and Enemy Speed retain fractional precision in Game Settings and are saved with the game.
A confirmed RESET clears the current wave and towers and restores 20 lives without changing settings, coins, or score. Release APK filenames include their version (for example, Frontier-Defense-v1.08.apk).
Build
Run gradle assembleDebug with Gradle 8.9 and Android SDK platform 35 installed. The installable debug APK is written to app/build/outputs/apk/debug/app-debug.apk; GitHub releases publish it with the version in the filename.

Pushing a v* tag builds the APK and attaches it to a GitHub release. The Build and release APK workflow can also be run manually with a release_tag input to build and publish a release.
