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

## Compat: вызовы выше API 9

Всё, чего нет на API 9, вынесено в один маленький шов `src/xyz/objecthub/android/Compat.java` (ActionBar, тема DeviceDefault,
стиль кнопки buttonBar, setAllCaps, разделители LinearLayout, finishAffinity, часть StrictMode). В основной сборке он делает ровно то,
что код делал раньше. В LEGACYDROID=1 его заменяет `legacy/src/.../Compat.java` с теми же сигнатурами:

- тема: android.R.style.Theme / Theme_Light
- subtitle ActionBar: адрес джейла идёт в заголовок окна (setTitle), без адреса там имя приложения
- кнопка нижнего ряда: обычный Button
- разделитель между детьми LinearLayout: нет (косметика)
- finishAffinity: finish() (Activity в приложении одна)
- StrictMode VmPolicy (detectActivityLeaks и др., API 11-16): пусто

Вне шва API-нейтрально исправлены: `setBackgroundDrawable` вместо `setBackground` (PageMyProfile) и LinkedHashMap-кеш вместо
android.util.LruCache (ImageLoader, как и Http.cache).

Правило: новый вызов выше API 9 клади в Compat и добавляй его в legacy-версию. Проверка: код из src/ + legacy/src/ должен компилироваться
против android.jar API 10 (так и собирает LEGACYDROID=1).

Вдобавок на 2.3: нет TLS 1.1/1.2 (Tls.java не поможет), нет системного декодера WebP до API 14 (lossless/alpha до 18).
