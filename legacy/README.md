# legacy/ - вариант сборки под Android 2.3 (minSdk 9)

Включается только флагом: `LEGACYDROID=1 sh freebsdBuild.sh` (или termuxBuild.sh, build.sh).
Без флага эта папка в сборку не попадает вообще.

Что делает флаг:

- MINSDK=9, компиляция против android.jar API 10 (качается в ~/android-tools/android-2.3.3)
- в манифесте Theme.DeviceDefault (API 14) заменяется на @android:style/Theme (копия в каталоге сборки, исходный манифест не трогается)
- apk называется ojhub-dalvik-legacy-*.apk
- BuildInfo.LEGACY = true (в обычной сборке false)
- apksigner получает --min-sdk-version 9 (v1-подпись, RSA-ключ обязателен)
- если получился classes2.dex, сборка падает: на 2.3 нет multidex

Папки:

- `src/` - накладывается поверх src/. Файл по тому же пути ЗАМЕНЯЕТ основной (например src/xyz/objecthub/android/ImageLoader.java), новый файл добавляется. Сюда же: TLS и WebP-декодер для древности
- `res/` - накладывается поверх res/. Ресурс с тем же именем (расширение не важно) заменяет основной. Сейчас там ic_launcher.png вместо WebP
- `lib/` - *.jar попадают в classpath javac и целиком в dex. Шринка нет: жирный jar (BouncyCastle целиком) упрётся в 65k методов

## Что не компилируется на API 10 (проверено)

- ActionBar (JailContext, DesktopSwitcher): на API 9 его нет. Нужен свой переключатель джейлов
- android.util.LruCache (ImageLoader): API 12
- Theme_DeviceDefault (MainActivity): API 14
- setBackground (PageMyProfile): API 16; finishAffinity: API 16
- LinearLayout.setDividerDrawable/setShowDividers (Shell): API 11
- Button.setAllCaps, android.R.attr.buttonBarButtonStyle (DesktopSwitcher): API 14
- StrictMode.detectActivityLeaks (App): API 11

Вдобавок на 2.3: нет TLS 1.1/1.2 (Tls.java не поможет), нет системного декодера WebP до API 14 (lossless/alpha до 18).
