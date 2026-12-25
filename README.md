# आवाज़ बूस्ट (Awaaz Boost)

**आवाज़ बूस्ट** एक Android वॉल्यूम बूस्टर, बास बूस्ट, 3D सराउंड और 5-बैंड इक्वलाइज़र ऐप है।

## मुख्य फ़ीचर
- **रोटरी वॉल्यूम बूस्ट डायल:** 100% से 200% तक वॉल्यूम बूस्ट (`LoudnessEnhancer`, `+0.0 dB` से `+15.0 dB` अतिरिक्त गेन)।
- **तुरंत आवाज़ टेस्ट करें:** इन-बिल्ट `AudioTrack` सैंपल प्लेयर व लाइव स्पेक्ट्रम विज़ुअलाइज़र जिससे आप बूस्ट और EQ का फ़र्क़ तुरंत सुन सकें।
- **बास बूस्ट और 3D सराउंड:** अलग-अलग आर्क गेज व स्लाइडर कंट्रोल।
- **5-बैंड ग्राफ़िक इक्वलाइज़र:** लाइव फ़्रीक्वेंसी रिस्पॉन्स कर्व और 6 साउंड प्रीसेट (सामान्य, म्यूज़िक, मूवी, वॉइस, बास, मैक्स)।
- **सभी वॉल्यूम चैनल मिक्सर:** मीडिया, रिंगटोन, अलार्म, नोटिफिकेशन और कॉल वॉल्यूम + रिंगर मोड (सामान्य / वाइब्रेट / साइलेंट)।
- **सुरक्षा और सेटिंग्स:** अधिकतम बूस्ट सुरक्षा सीमा (120%–200%), 140% से ऊपर चेतावनी डायलॉग, हेडफ़ोन जुड़ने पर ऑटो-सेफ़, बैकग्राउंड बूस्ट सेवा (नोटिफिकेशन के साथ), डार्क/लाइट थीम और हिन्दी/English भाषा।

## डाउनलोड और इंस्टॉल (APK)
GitHub Actions बिल्ड पूरा होने के बाद सीधे APK डाउनलोड करें:
- **सीधा APK डाउनलोड:** `https://github.com/Sinusinu1299/Ok/releases/download/latest/AwaazBoost.apk`
- **रिलीज़ पेज:** `https://github.com/Sinusinu1299/Ok/releases/tag/latest`
- **बिल्ड स्टेटस (Actions):** `https://github.com/Sinusinu1299/Ok/actions`

### इंस्टॉल करने के स्टेप्स
1. Android 7.0 (API 24) या उससे नए फ़ोन पर `AwaazBoost.apk` डाउनलोड करें।
2. अगर फ़ोन में पहले से कोई पुराना संस्करण है, तो पहले उसे अनइंस्टॉल करें।
3. डाउनलोड की गई APK पर टैप करें, **Install unknown apps** की अनुमति दें और **Install** दबाएँ।

## बिल्ड जानकारी
- **Application ID:** `com.aistudio.awaazboost.vqrmkp`
- **Min SDK:** `24` (Android 7.0)
- **Target / Compile SDK:** `37` (`android-37.0`)
- **Language / UI:** Kotlin + Jetpack Compose + Material 3
- **JDK:** `21`
- **Gradle:** `9.3.1`

### लोकल कमांड
```bash
# डिबग APK बनाएँ
gradle :app:assembleDebug

# यूनिट / Robolectric टेस्ट चलाएँ
gradle :app:testDebugUnitTest
```

### ऑटोमैटिक APK रिलीज़ (GitHub Actions)
`.github/workflows/build-apk.yml` हर पुश पर स्वचालित रूप से:
1. JDK 21 और Android SDK (`platforms;android-37.0`, `build-tools;37.0.0`) सेटअप करता है।
2. अगर `debug.keystore` मौजूद नहीं है, तो `keytool` से नया डिबग कीस्टोर बनाता है।
3. `AwaazBoost.apk` बिल्ड और `apksigner` से वेरिफ़ाई करता है।
4. APK को Actions Artifact और **Releases → `latest`** में अपलोड करता है।
