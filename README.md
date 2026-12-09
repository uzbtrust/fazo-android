# Fazo — Android ilovasi

Fazo (vazifalar tizimi) uchun Android ilovasi. Ilova [fazo-task.vercel.app](https://fazo-task.vercel.app) saytini
o‘z oynasida ochadi va unga telefon imkoniyatlarini qo‘shadi: fayllarni «Yuklanmalar»ga saqlash, kamera va fayl
tanlash, ovozli xabar uchun mikrofon, Telegram’dagi vazifa havolalarini ilovada ochish, o‘z-o‘zini yangilash.

Saytdagi o‘zgarishlar ilovada darhol ko‘rinadi (ilova jonli saytni ochadi). Faqat ilova qobig‘i o‘zgarganda yangi
versiya chiqariladi. Kompyuter uchun ilova: [fazo-desktop](https://github.com/uzbtrust/fazo-desktop).

## Yuklab olish

**[Fazo.apk](https://github.com/uzbtrust/fazo-android/releases/latest/download/Fazo.apk)** — Android 8.0 va undan
yangi telefonlar uchun. Bu havola doim eng so‘nggi versiyani beradi. Barcha versiyalar:
[Releases](https://github.com/uzbtrust/fazo-android/releases).

## Telefonga o‘rnatish (bir marta)

Ilova Google Play’da emas, shuning uchun telefon bir necha marta so‘raydi — bu odatiy holat. Tugma nomlari telefon
tiliga qarab o‘zbekcha, inglizcha yoki ruscha bo‘ladi; qavs ichida ikkalasi ham yozilgan.

1. Telefonda (Chrome’da) yuqoridagi **Fazo.apk** havolasini oching. Chrome «Fayl zararli bo‘lishi mumkin» deb so‘rasa,
   **Baribir yuklab olish** (Download anyway / Всё равно скачать) ni bosing.
2. Yuklab olingach, pastda chiqqan **Ochish** (Open / Открыть) ni bosing. Agar o‘tkazib yuborsangiz: bildirishnomalar
   panelidagi «Fazo.apk» yoki **Fayllar → Yuklanmalar** (Files → Downloads / Файлы → Загрузки).
3. «Bu manbadan ilova o‘rnatish taqiqlangan» oynasi chiqsa: **Sozlamalar** (Settings / Настройки) → **Shu manbadan
   ruxsat berish** (Allow from this source / Разрешить установку из этого источника) ni yoqing va orqaga qayting.
4. **O‘rnatish** (Install / Установить) ni bosing.
5. Google Play Protect oynasi chiqishi mumkin:
   - «Ilovani xavfsizlik tekshiruviga yuborasizmi?» (Send app for a security scan? / Отправить приложение на
     проверку?) — **Tekshirish** (Scan app / Проверить) ni bosing, tekshiruvdan keyin **O‘rnatish** (Install).
   - «Noma’lum dasturchi» yoki «Xavfli ilova bloklandi» (Unknown developer / Unsafe app blocked / Приложение
     заблокировано) — **Batafsil** (More details / Подробнее) → **Baribir o‘rnatish** (Install anyway / Всё равно
     установить).
6. **Ochish** (Open). Telefon ekranida ko‘k «Fazo» belgisi paydo bo‘ladi. Rahbar bergan login va parol bilan kiring —
   keyingi safar ilova sizni eslab qoladi.

## Yangilanish

Ilova kuniga bir marta yangi versiya bor-yo‘qligini tekshiradi. Bo‘lsa, **«Yangi versiya bor»** oynasi chiqadi:
**Yuklab olish** brauzerda yangi `Fazo.apk` ni yuklaydi — uni ochib **O‘rnatish** ni bosing (eski ilova ustidan
o‘rnatiladi, kirish holati va sozlamalar saqlanadi). **Keyinroq** — ertaga yana eslatadi. Saytdagi yangiliklar
uchun ilovani yangilash shart emas.

## Ruxsatlar va nima uchun

| Ruxsat | Nima uchun |
| --- | --- |
| Mikrofon | Ovozli xabar va ovozli TZ. Birinchi marta ovoz yozilganda so‘raladi va faqat Fazo saytiga beriladi. |
| Kamera | So‘ralmaydi: «Rasmga olish» telefonning kamera ilovasini ochadi, rasm Fazo’ga qaytadi. |
| Bildirishnomalar | So‘ralmaydi: fayl yuklab olinganda xabarni tizimning «Yuklanmalar» xizmati ko‘rsatadi. |
| Xotira | Faqat Android 8–9 da, birinchi fayl yuklab olinganda («Yuklanmalar» papkasiga yozish uchun). |
| Internet, tarmoq holati | Saytni ochish; internet qaytganda sahifani o‘zi qayta ochish. |

Kirish holati (cookie) faqat telefonda saqlanadi: zaxira nusxaga ham, yangi telefonga ko‘chirishga ham tushmaydi
(yangi telefonda qayta kiriladi).

## Nimalar bor

- Ochilishda Fazo belgisi (sayt mavzusi rangida); sayt ochilmasa — «Internetga ulanib bo‘lmadi» va **Qayta urinish**,
  internet qaytganda sahifa o‘zi ochiladi.
- Faqat Fazo sayti ilova ichida ochiladi. Boshqa saytlar brauzerda; `mailto:`, `tel:`, `tg:`, `t.me` — o‘z
  ilovalarida. Google Calendar’ni ulash brauzerda ochiladi (Google ilova ichidagi oynada kirishga ruxsat bermaydi).
- Fazo’ning «yangi oynada ochish» havolalari (masalan, biriktirilgan rasm) ilova ichidagi alohida sahifada, yuqorida
  ✕ tugmasi bilan; Orqaga tugmasi ham yopadi.
- Fayllar «Yuklanmalar» (Downloads) papkasiga o‘zbekcha nomi bilan saqlanadi, tugaganda bildirishnoma chiqadi.
- Fayl tanlash (bir yoki bir nechta), kamera bilan rasmga olish, ovozli xabar.
- Klaviatura yozish maydonini yopmaydi; tizim panellari va ekran «chuqurchasi» sahifani to‘smaydi.
- Yorug‘/qorong‘u: sahifa telefon mavzusiga ergashadi; yuqori va pastki panel rangi sayt mavzusiga moslashadi.
- **Orqaga**: avval ochiq oyna yoki menyu yopiladi (vazifa varag‘i, «Yangi vazifa», hisob oynasi, «…» menyusi —
  klaviaturadagi Escape bilan bir xil tartibda), keyin sahifa tarixida orqaga, tarix tugasa ilova fonga o‘tadi
  (yopilmaydi). Klaviatura ochiq bo‘lsa, birinchi bosish uni yopadi. Ekranni burish, mavzuni almashtirish yoki
  klaviatura sahifani qayta yuklamaydi; tizim ilovani xotiradan chiqarsa, oxirgi sahifa qaytadi.
- Sahifa eng tepasida pastga tortilsa — qayta yuklash (ro‘yxat yoki chat aylantirilayotganda ishlamaydi).
- Telegram’dagi vazifa havolalari (`https://fazo-task.vercel.app/#vazifa=…`) ilovada ochiladi (pastda «App Links»).

## App Links (havolalar ilovada ochilishi)

Ilova `https://fazo-task.vercel.app` ning `/`, `/api/google/callback` va `/oauth/authorize` manzillarini o‘ziga
oladi. Android buni sayt tasdiqlagandan keyingina qiladi — saytda `/.well-known/assetlinks.json`
(`Content-Type: application/json`, yo‘naltirishsiz) quyidagicha bo‘lishi kerak:

```json
[
  {
    "relation": ["delegate_permission/common.handle_all_urls"],
    "target": {
      "namespace": "android_app",
      "package_name": "uz.fazo.task",
      "sha256_cert_fingerprints": [
        "C1:DE:48:03:50:52:4A:90:C6:50:25:FC:51:4A:05:81:8A:B7:D5:5F:60:6C:7F:57:93:72:5B:EB:26:E0:6E:78"
      ]
    }
  }
]
```

Fayl chiqmaguncha (yoki tasdiq kelmaguncha) Android 12+ havolalarni brauzerda ochadi. Qo‘lda yoqish:
**Sozlamalar → Ilovalar → Fazo → Standart bo‘yicha ochish → Havola qo‘shish** (Open by default → Add link).

## Reliz chiqarish

```sh
scripts/bump.sh 1.0.1                       # version.properties: versionName 1.0.1, versionCode +1; commit va v1.0.1 tegi
git push && git push origin v1.0.1
```

Teg GitHub Actions’dagi `release` jarayonini ishga tushiradi: unit testlar, lint, imzolangan release APK, imzo
tekshiruvi (sertifikat yuqoridagi SHA-256 bilan bir xil bo‘lishi shart), keyin relizga `Fazo.apk`,
`Fazo-1.0.1.apk` va `version.json` yuklanadi va «Latest» qilinadi; oxirida doimiy havolalar shu versiyani
berayotgani tekshiriladi. Har push’da `ci` jarayoni debug build, lint va testlarni bajaradi.

**Imzo kaliti repoda yo‘q.** U egasining kompyuterida (`~/.fazo-keys/fazo-android.jks`, parollar
`~/.fazo-keys/fazo-android.properties`) va GitHub Actions secret’larida: `FAZO_KEYSTORE_BASE64`,
`FAZO_KEYSTORE_PASSWORD`, `FAZO_KEY_PASSWORD` (kalit nomi — `fazo` — sir emas, `release.yml` da yozilgan). Kalit yo‘qolsa, o‘rnatilgan ilovalar yangilanishni
qabul qilmaydi (o‘chirib qayta o‘rnatish kerak bo‘ladi) va App Links tasdig‘i buziladi — `~/.fazo-keys` papkasining
zaxira nusxasini xavfsiz joyda saqlang. Secret’larni qayta yozish:

```sh
base64 -i ~/.fazo-keys/fazo-android.jks | gh secret set FAZO_KEYSTORE_BASE64
sed -n 's/^storePassword=//p' ~/.fazo-keys/fazo-android.properties | gh secret set FAZO_KEYSTORE_PASSWORD
sed -n 's/^keyPassword=//p'   ~/.fazo-keys/fazo-android.properties | gh secret set FAZO_KEY_PASSWORD
```

Ilova belgisi `assets/icon-source.svg` (sayt belgisi) dan: adaptiv belgi va «themed icon» qatlami
`app/src/main/res/drawable/` da (vektor), eski PNG’lar `java scripts/IconGen.java app/src/main/res` bilan yasaladi.

## Ishlab chiqish

Kerak: JDK 17+ (21 tavsiya), Android SDK (platform 37, build-tools 36). Android Studio shart emas.

```sh
./gradlew assembleDebug                        # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest lintDebug          # CI ham shuni qiladi
```

### Sayt jamoasi uchun: lokal serverda sinash

Debug build («Fazo Dev», `uz.fazo.task.debug`) release ilova yonida o‘rnatiladi, HTTP’ga ruxsat beradi va
`chrome://inspect` da ko‘rinadi. Faqat debug build’da `dev_url` sayt manzilini almashtiradi (eslab qoladi) va bridge
o‘sha origin’ga ham beriladi; release build buni e’tiborsiz qoldiradi va faqat HTTPS’ga ruxsat beradi:

```sh
node test/serve.mjs                                            # sinov sahifasi :3400
adb reverse tcp:3400 tcp:3400
adb shell am start -n uz.fazo.task.debug/uz.fazo.task.MainActivity --es dev_url http://127.0.0.1:3400/
adb shell am start -n uz.fazo.task.debug/uz.fazo.task.MainActivity --es dev_url prod   # yana production
```

Emulator Mac’ni `http://10.0.2.2:<port>` da ham ko‘radi, lekin Android 17 da bu «lokal tarmoq» hisoblanadi: ilova
ruxsat so‘raydi, tizimning DownloadManager’i esa unga ulana olmaydi — shuning uchun `adb reverse` + `127.0.0.1`
qulayroq. `test/` sahifasida bridge’ning har bir metodi, havolalar va oynalar, fayl tanlash (bitta, bir nechta,
kamera), yuklab olish, mikrofon, uzun ro‘yxat va pastdagi yozish maydoni bor; natijalar server konsoliga yoziladi.

---

## English summary

Fazo for Android is a thin native shell (Kotlin, one Activity, a WebView) around https://fazo-task.vercel.app. It is
distributed as a signed APK from this repository's GitHub Releases (sideloaded, not on Google Play) and updates itself
through `releases/latest/download/version.json`. Download: https://github.com/uzbtrust/fazo-android/releases/latest/download/Fazo.apk
(Android 8.0+, API 26; targets Android 17, API 37).

Release: `scripts/bump.sh X.Y.Z && git push && git push origin vX.Y.Z`. The `release` workflow builds and signs the
APK (key from Actions secrets), verifies the certificate digest, publishes `Fazo.apk`, `Fazo-X.Y.Z.apk` and
`version.json` (`{"version":"X.Y.Z","versionCode":N,"url":"…/releases/latest/download/Fazo.apk"}`) and checks that
the stable links serve the new build.

### Bridge contract (`window.fazoDesktop`)

The same contract as the desktop shell; the site tells platforms apart by `platform`.

```ts
window.fazoDesktop = {
  version: string,                 // shell version, e.g. "1.0.0"
  platform: "android",
  fullscreen: false,               // always false on phones
  badge(count: number): void,      // accepted and ignored
  notify(title: string, body: string): void, // accepted and ignored
  theme(mode: "light" | "dark"): void,       // status/navigation bars, app backgrounds and the next splash follow it
  autostart(): Promise<boolean>,             // resolves false
  setAutostart(on: boolean): Promise<boolean>, // resolves false
  checkUpdate(): Promise<{ available: boolean; version?: string }>,
}
```

- Defined by a document-start script (`WebViewCompat.addDocumentStartJavaScript`, origin-scoped) in main-frame
  documents of `https://fazo-task.vercel.app` only (plus the `dev_url` origin in debug builds). Iframes, the in-app
  viewer and other origins get nothing. The object is frozen; it exists before the page's own head scripts run.
- `window.dispatchEvent(new Event("fazo-desktop"))` fires once, after `DOMContentLoaded`.
- Methods never throw, promises never reject; invalid arguments are ignored. Transport: one origin-scoped
  `WebViewCompat.addWebMessageListener` channel (taken off `window` by the bridge script); the app answers only
  `theme` and `checkUpdate`, only from the main frame of the allowed origins. No `addJavascriptInterface`.
- `checkUpdate()` fetches `version.json` now; if its `versionCode` is higher it shows the native «Yangi versiya bor»
  dialog and resolves `{ available: true, version }`; otherwise or on any failure `{ available: false }` (20 s cap).
  Independently the shell checks at start, at most once a day.
- `theme(mode)` never changes `prefers-color-scheme`, which follows the system theme. On Android 13+ the next launch's
  splash screen uses the site's theme too.
- User agent: the WebView's normal user agent + ` FazoMobile/<version>`.
- Links and windows: other origins (`<a target="_blank">`, same-tab navigation, server redirects, `window.open(url,
  "_blank", "noopener")` also after an `await`, `window.open("")` followed by `tab.location = url`) open in the system
  browser and the page stays as it was; `mailto:`, `tel:`, `tg:`, `t.me` in their apps. Fazo-origin windows open in an
  in-app viewer (✕ / Back closes it, no bridge). Downloads need `Content-Disposition: attachment` (or a response the
  WebView cannot display); they go to the system DownloadManager with the session cookie.
- Layout: the WebView sits inside the system bars, display cutouts and the keyboard (the shell pads for them and
  passes zero insets on), so `env(safe-area-inset-*)` is 0 and the layout viewport shrinks while the keyboard is open.
- Back: an open modal `<dialog>` (sheet, form, account window) or an open popup menu
  (`[aria-haspopup][aria-expanded="true"]`) is closed first: the shell presses a real Escape key in the WebView, so the
  site's own Escape order applies (a «…» menu before its sheet); if that key never reaches the page, the topmost dialog
  gets `requestClose()`. Then page history; then the app goes to the background (never finished). An open keyboard is
  hidden by the system before any of this.
