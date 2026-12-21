# Calculator App (Kotlin + Jetpack Compose)

यह एक आधुनिक Android Calculator app है, जो **Kotlin**, **Jetpack Compose**, और **Material 3** से बनाया गया है।
APK बनाने के लिए **GitHub Actions (Cloud Build)** setup है — फोन पर भारी Android Studio की ज़रूरत नहीं!

## Features
- जोड़ (`+`), घटाव (`−`), गुणा (`×`), भाग (`÷`), और प्रतिशत (`%`)
- `AC` (All Clear) और `⌫` (Backspace)
- Live result preview (टाइप करते समय ही जवाब दिखेगा)
- `BigDecimal` से exact हिसाब (`0.1 + 0.2 = 0.3`)
- Division by zero error protection
- Modern dark theme + haptic feedback (button दबाने पर हल्का vibration)

## Project Structure
- `app/src/main/java/com/example/calculator/MainActivity.kt` — App की screen और buttons (UI)
- `app/src/main/java/com/example/calculator/CalculatorEngine.kt` — गणना करने का मुख्य Kotlin logic
- `.github/workflows/build-apk.yml` — GitHub पर अपने आप APK बनाने की फ़ाइल

## APK कैसे बनाएं?
1. इस project को अपने GitHub repository पर push करें (`main` branch)।
2. GitHub पर **Actions** tab खोलें और **"Build Android APK"** workflow पूरा होने दें (~2–3 मिनट)।
3. Workflow के नीचे **Artifacts** से **`CalculatorApp-debug-apk`** download करें।
4. ZIP extract करके **`app-debug.apk`** अपने फोन में install करें!
