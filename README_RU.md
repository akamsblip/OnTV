# OnTV 1.0

Лёгкий Android TV launcher на нативных Android Views, без Compose и сторонних библиотек.

## Требования
- Android 10 (API 29) или новее
- JDK 17
- Android SDK Platform 35
- Android Gradle Plugin 8.7.3 / Gradle 8.9

## Сборка на Windows
1. Установите Android Studio и Android SDK Platform 35.
2. Откройте папку `OnTV` в Android Studio.
3. Дождитесь синхронизации Gradle.
4. Выберите Build -> Build Bundle(s) / APK(s) -> Build APK(s).

APK появится в `app/build/outputs/apk/debug/app-debug.apk`.

## Установка
Установите APK на Android TV. Нажмите Home и выберите OnTV как приложение главного экрана.

## Примечания
- Минимальная версия — Android 10.
- Список приложений загружается из категорий LEANBACK_LAUNCHER; если таких приложений нет, используется LAUNCHER.
- На Android 11+ видимость приложений ограничена декларациями `<queries>` в манифесте.
- Это первая сборка интерфейса: настройки, избранное и сохранение порядка приложений пока не реализованы.

## Автоматическая сборка через GitHub Actions
В архив добавлен workflow `.github/workflows/build.yml`. Загрузите содержимое проекта в GitHub-репозиторий, откройте вкладку Actions и запустите `Build OnTV APK`. Готовый `app-debug.apk` будет доступен в Artifacts успешного запуска.
