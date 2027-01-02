# AOV Map Assistant

Native Android starter project written in Kotlin.

## Current state
- Android Gradle project structure is present.
- A basic launcher activity is present.
- Live minimap recognition, hero detection, screen capture, floating overlay, and tactical alerts are not implemented yet.
- The app is informational only and does not send game inputs or control gameplay.

## Build
Open GitHub Actions and run the **Build Android APK** workflow. A successful run uploads an artifact named `AOV-Map-Assistant-APK`.


## Module settings sync
The floating HUD refreshes its module states immediately when a switch is changed in Settings. Quick Menu tabs update both the selected-tab highlight and the guidance panel.
