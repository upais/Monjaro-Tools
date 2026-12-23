# Monjaro Tools 2.2

Утилита для головного устройства Geely Monjaro. Включает ADB Shell, Local Shell, список сохранённых команд и экспорт журнала в TXT. При включённой автоактивации фоновая служба пытается восстановить настройку ADB после её отключения.

Пакет `app.monjaro.tools`, versionCode 20200, Android 8.0 и выше (API 26), target API 28.

## Сборка

Откройте терминал в корне проекта. Для сборки с готовыми DEX-файлами Android SDK не требуется. Проверено с Python 3.12. Достаточно стандартной библиотеки Python. На Windows вместо python можно использовать py -3.

```
python build.py
python verify.py
```

Сборка создаёт unsigned.apk и перезаписывает предыдущий файл с этим именем. Скрипт verify.py проверяет структуру основного DEX и манифеста. Перед установкой подпишите APK своим ключом. Пример для Android SDK Build Tools в PATH с заменой имени хранилища на своё

```
zipalign -f 4 unsigned.apk aligned.apk
apksigner sign --ks my-key.jks --out Monjaro-Tools-v2.2.apk aligned.apk
apksigner verify --verbose Monjaro-Tools-v2.2.apk
```

Пароль вводится по запросу. Для обновления поверх установленного приложения нужен тот же ключ подписи. Удаление приложения может привести к потере сохранённых команд. Ключи в репозиторий не входят.

## Состав

- build.py генерирует AndroidManifest.xml, ресурсы и classes.dex, включая Android-часть приложения и мост WebView. Это собственный сборщик без Gradle.
- ui.html содержит разметку, стили и весь JavaScript интерфейса. Изменения вносятся прямо сюда.
- icon.png — значок приложения.
- classes2.dex — готовая сторонняя библиотека AdbLib. Её Java-исходники в репозиторий не входят. Условия распространения приведены в AdbLib.txt.
- java/ — автоактивация (сервис, автозапуск, мост window.Auto). Готовый результат лежит в classes3.dex. Скрипт `build.py` берёт этот файл как есть.

## После изменений в java/

Для пересборки `classes3.dex` нужны JDK с `javac`, `android.jar` из Android SDK Platform API 28 или новее и `d8` либо `dx` в PATH. Укажите путь к своему android.jar.

```sh
python build_java.py "путь/к/android.jar"
python build.py
python verify.py
```

## Перед публикацией

Храните ключи подписи и пароли вне репозитория. Проверьте список файлов командой `git status`. Условия распространения AdbLib приведены в [AdbLib.txt](AdbLib.txt).
