# My Manager — Android starter project

This is the first native Android starter build for the My Manager app.

## Included in this first version
- Native Android UI built with Kotlin + Jetpack Compose
- Local Room database for tasks
- Categories: Client, Luminous, Personal
- Priority and task status
- Optional date/time deadline
- Deadline notification scheduling
- Rescheduling of pending deadlines after device reboot

## Build
1. Install Android Studio (current stable) on a computer.
2. Open this folder as an existing Android Studio project.
3. Allow Gradle sync and install the Android SDK 35 if prompted.
4. Run on an Android phone with USB debugging enabled, or create an APK using Build > Build Bundle(s) / APK(s) > Build APK(s).

## Important notes
- This is a starter source project, not a ready-to-install APK.
- Android 13+ requires notification permission.
- Exact deadline alarms may require enabling "Alarms & reminders" for My Manager in Android Settings. If unavailable, Android falls back to an inexact alarm.
- Battery optimization and some phone manufacturers' background restrictions can affect delivery. Test reminders on the target phone.
- Data is stored locally on this phone in the first version. Cloud sync and encrypted backup are not included yet.
- This source has not been built or tested on a physical Android device in this environment.
