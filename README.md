# BSB Calculator App (Kotlin + Jetpack Compose)

यह एक आधुनिक Android Scientific Calculator app है, जो **Kotlin**, **Jetpack Compose**, और **Material 3** से बनाया गया है।
APK बनाने के लिए **GitHub Actions (Cloud Build)** setup है।

## Features
- **BSB Logo** — App के top bar और Launcher Icon दोनों में
- **Basic Math:** जोड़ (`+`), घटाव (`−`), गुणा (`×`), भाग (`÷`), प्रतिशत (`%`), `AC`, `⌫`
- **Scientific Mode (`Sci` बटन):** `(`, `)`, `√`, `x²`, `^`, `π`, `sin`, `cos`, `tan` (degrees), `log`, `ln`, `!`
- **Saved History (`History` बटन):** पिछले 50 हिसाब फोन में save रहते हैं (`SharedPreferences`); किसी पर भी tap करके result दोबारा इस्तेमाल करें
- Live result preview और `BigDecimal` से exact हिसाब (`0.1 + 0.2 = 0.3`)
- Modern dark theme + haptic feedback

## Project Structure
- `app/src/main/java/com/example/calculator/MainActivity.kt` — BSB logo, display, Scientific & History UI
- `app/src/main/java/com/example/calculator/CalculatorEngine.kt` — Basic + Scientific Kotlin logic
- `app/src/main/java/com/example/calculator/HistoryStorage.kt` — SharedPreferences में History save/load
- `app/src/main/res/drawable/ic_launcher_foreground.xml` — BSB vector app icon
- `.github/workflows/build-apk.yml` — GitHub पर अपने आप APK बनाने की फ़ाइल

## APK कैसे बनाएं?
1. बदलाव GitHub (`main` branch) पर push करें।
2. GitHub पर **Actions** tab खोलें और **"Build Android APK"** पूरा होने दें (~2–3 मिनट)।
3. **Artifacts** से **`CalculatorApp-debug-apk`** download करके **`app-debug.apk`** install करें!
