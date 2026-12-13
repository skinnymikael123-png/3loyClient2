# 3loyClient (Fabric, Minecraft 1.21.11)

Визуальный мод: меню в тёмно-красной теме, модули HUD, конфиги.
Меню — правый Shift (меняется в Управлении → 3loyClient).

## Что работает
FPS, Coordinates, CPS, Clock, Ping, Keystrokes, настройки (Show HUD, Text shadow), Save/Load config.
Карточки с SOON — заготовки (Potion Effects, Armor Status, Zoom, Crosshair, Motion Blur, Custom Sky).

## Как собрать .jar
### Вариант 1 — без установки (GitHub)
1. Создай репозиторий на github.com, залей туда содержимое этой папки.
2. Вкладка Actions → build → Run workflow.
3. Скачай артефакт 3loyClient — внутри jar (не `-sources`).

### Вариант 2 — локально
Нужны JDK 21 и Gradle 8.14: `gradle build` → `build/libs/3loyClient-1.0.0.jar`.

Положи jar в `.minecraft/mods` вместе с Fabric API для 1.21.11.

## Если сборка ругается
Проект не компилировался в песочнице (там нет сети). Сначала сверь версии в gradle.properties
с https://fabricmc.net/develop. Если будет ошибка в коде — пришли её текст, поправлю.
