# Handmade Jewellery Manager

A simple offline-first Android app for small handmade jewellery businesses. Built with Kotlin and Jetpack Compose.

## Features
- Dashboard with product count, stock, sales revenue and estimated profit
- Add and remove jewellery products
- Track category, material, quantity, cost price and selling price
- Record sales and automatically reduce available stock
- Record business expenses
- Local persistence using Android SharedPreferences and JSON (no account or internet required)

## Requirements
- Android Studio Ladybug or newer
- JDK 17
- Android SDK 35

## Open and run
1. Download or clone this repository.
2. Open the project folder in Android Studio.
3. Allow Gradle to sync and install the required Android SDK.
4. Run the `app` configuration on an emulator or Android device (minimum Android 6.0 / API 23).

## Build an APK
In Android Studio choose **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
Or run:

```bash
./gradlew assembleDebug
```

The APK will be created at `app/build/outputs/apk/debug/app-debug.apk`.

## Upload to GitHub
Create a new GitHub repository, then from this project folder run:

```bash
git init
git add .
git commit -m "Initial handmade jewellery manager app"
git branch -M main
git remote add origin https://github.com/YOUR_USERNAME/YOUR_REPOSITORY.git
git push -u origin main
```

## Notes
- Data is stored locally on the device and is not synced to the cloud.
- This starter version supports adding and deleting products; editing products and customer/order workflows can be added in a future iteration.
- Profit is an estimate based on recorded sale totals, current product cost values and recorded expenses. Keep product cost values accurate for better estimates.
