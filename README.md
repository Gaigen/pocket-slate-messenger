# Pocket Slate Messenger

Pocket Slate Messenger adds the **Phone** and **Messages** apps to Pocket Slate. It uses Minecraft's language setting and includes English and Russian. [Русская версия](#русская-версия)

- Save contacts, rename them, copy phone numbers, and start a chat or call from a contact or the keypad.
- Send text and photos from the Pocket Slate gallery. Messages sent while the recipient is offline arrive on their next login. Select a message or its reply arrow to quote it. Tapping the quote takes you back to the original message when it is still in the visible history.
- Unread messages and missed calls have separate badges. The server stores numbers, contacts, and history with the world. The phone shows up to 48 recent messages per chat and 50 recent calls.
- With Pocket Slate Delivery on Minecraft 1.21.1, use **Message author** on a listing to open that conversation in Messages.

## Installation

Use the same Minecraft version, mod loader, and Messenger version on the client and server. Install the matching Pocket Slate build on both sides.

| Minecraft | Loader | Java | Loader requirements |
|---|---|---|---|
| 1.20.1 | Fabric | 17 | Fabric Loader 0.16.14+, Fabric API 0.92.2+ for 1.20.1, Pocket Slate 0.1.0-chromium.35+ |
| 1.20.1 | Forge | 17 | Forge 47.4.0+, Pocket Slate 0.1.0-chromium.36+ |
| 1.21.1 | Fabric | 21 | Fabric Loader 0.16.14+, Fabric API 0.116.12+ for 1.21.1, Pocket Slate 0.1.0-chromium.35+ |
| 1.21.1 | NeoForge | 21 | NeoForge 21.1.215+, Pocket Slate 0.1.0-chromium.35+ |

For Forge 1.20.1, replace any older Pocket Slate JAR on both the client and server with the `0.1.0-chromium.36+1.20.1-forge` build from Pocket Slate's own release. [Download Pocket Slate](https://github.com/Gaigen/pocket-slate/releases/tag/v0.1.0-chromium.36-mc1.20.1)

Install the matching Inlay Web 0.1.0-probe.24 or later with Chromium on clients for the full phone UI, photos, and voice calls. A client without Chromium can still send and receive plain text using the native Minecraft interface.

Back up the server world before updating. Replace the previous Messenger JAR on the server and each client.

## Calls

The incoming call appears on the Pocket Slate screen. The phone can ring from another slot in your inventory. Once answered, a call stays full screen until you minimize it. Select the caller or timer in the minimized bar to reopen the call. **Audio devices** lets you choose the microphone and the outputs for handset and speaker modes.

With menus closed, press `J` to answer, `K` to decline or hang up, and `U` to toggle your microphone. You can rebind these keys in Minecraft settings. Voice travels through the game connection and microphone capture starts once the call connects. Client audio preferences are stored in `config/slate-messenger-audio.properties`.

## Numbering

The server creates `config/slate-messenger.json`. Set `prefix` to three digits and `firstNumber` and `lastNumber` to the seven-digit allocation range. Use `reservedNumbers` to assign a number to a player by username or UUID. Quote numbers with leading zeroes. Restart the server to apply changes. Changing the prefix preserves existing local numbers and history.

The defaults are prefix `999`, range `1000000`–`9999999`, and no reservations. If the config is invalid, Messenger stops server startup and logs the file path and the reason. Fix the file and start the server again.

## Build

Run from the root of this repository. For each build, pass the Pocket Slate and Inlay Web JARs matching the target Minecraft version and loader. The table shows PowerShell commands with `$phoneJar` and `$inlayJar` set to the absolute paths for that target.

| Minecraft | Loader | Build command | Output directory |
|---|---|---|---|
| 1.20.1 | Fabric | `gradle -PminecraftVersion=1.20.1 "-PphoneJar=$phoneJar" "-PinlayJar=$inlayJar" build` | `build/libs/` |
| 1.20.1 | Forge | `gradle -p ports/forge "-PphoneJar=$phoneJar" "-PinlayJar=$inlayJar" build` | `ports/forge/build/libs/` |
| 1.21.1 | Fabric | `.\gradlew.bat "-PphoneJar=$phoneJar" "-PinlayJar=$inlayJar" build` | `build/libs/` |
| 1.21.1 | NeoForge | `.\gradlew.bat -p ports/neoforge "-PphoneJar=$phoneJar" "-PinlayJar=$inlayJar" build` | `ports/neoforge/build/libs/` |

Use JDK 17 and Gradle 8.8 for 1.20.1. Use JDK 21 and the included wrapper for 1.21.1. On Linux and macOS, use `sh gradlew` in place of `.\gradlew.bat`. The builds run the storage, wire protocol, and voice checks. The source archive is in `build/distributions/` after a Fabric build. The source is licensed under GPL-3.0-or-later.

## Русская версия

Аддон связи для Pocket Slate. В меню телефона есть отдельные приложения «Телефон» и «Сообщения».

- «Телефон» показывает игровой номер, сохраняет контакты, позволяет менять имена, удалять контакты и открывать чат по номеру. Позвонить можно из контакта или с клавиатуры набора. Вкладка «Вызовы» показывает текущий звонок, до 50 последних звонков и число новых пропущенных. Попытка дозвониться до зарегистрированного игрока, который был офлайн, сохраняется у него как пропущенная.
- «Сообщения» открывает существующий диалог или начинает новый по контакту или номеру. Собеседник может получить сообщение при следующем входе. Счётчики над списком и рядом с диалогами включают текст и фото. Сервер сохраняет отметки после переподключения.
- Нажмите на сообщение или стрелку рядом с ним, чтобы ответить с цитатой. По цитате можно перейти к оригиналу, если он ещё виден в истории. Цитаты работают в полном интерфейсе Pocket Slate.
- Иконки «Телефон» и «Сообщения» на домашнем экране и в каталоге Pocket Slate показывают новые пропущенные вызовы и непрочитанные сообщения. При трёхзначном числе значок показывает «99+», а точное число видно в приложении.
- Плюс в строке сообщения открывает галерею Pocket Slate. Можно выбрать снимок или рисунок, просмотреть его, добавить подпись и отправить. Получатель открывает фото прямо из диалога.
- Номер, контакты и сообщения хранятся на сервере в данных мира. Номер выдаётся при первом подключении с аддоном. Удаление контакта сохраняет диалог.
- В текущей сборке хранятся до 512 последних сообщений на игрока, включая до 48 с фотографиями. Телефон показывает 40 последних диалогов и 48 последних сообщений выбранного диалога.
- На Minecraft 1.21.1 кнопка «Написать автору» в объявлении Pocket Slate Delivery открывает переписку в «Сообщениях».

## Установка

На клиенте и сервере нужны одна версия Minecraft и Messenger, один загрузчик и Pocket Slate 0.1.0-chromium.35 или новее. Сборка для Forge 1.20.1 требует Pocket Slate 0.1.0-chromium.36 или новее. Для 1.20.1 подходят Fabric и Forge с Java 17. Для 1.21.1 подходят Fabric и NeoForge с Java 21. Минимальные версии загрузчиков и Fabric API указаны в [таблице установки](#installation). Перед обновлением сервера сохраните копию мира.

Для Forge 1.20.1 скачайте `0.1.0-chromium.36+1.20.1-forge` из релиза Pocket Slate и замените старый JAR на клиенте и сервере. [Скачать Pocket Slate](https://github.com/Gaigen/pocket-slate/releases/tag/v0.1.0-chromium.36-mc1.20.1)

Установите Inlay Web с Chromium у обоих игроков для полного интерфейса, фотографий и звонков. На выделенном сервере достаточно обязательных модов из предыдущего абзаца. Если Chromium недоступен, аддон открывает упрощённый интерфейс Minecraft с текстовыми сообщениями.

## Звонки

Входящий звонок виден на самом Pocket Slate, поверх домашнего экрана или открытого приложения. Телефон звонит и в другом слоте инвентаря. После ответа экран разговора занимает дисплей телефона. Кнопка «Свернуть» оставляет полоску с таймером, микрофоном и отбоем. Нажмите на имя или таймер, чтобы вернуться к разговору. Если игрок офлайн или у него нет телефона, вызов сохранится в истории как пропущенный. При закрытых экранных меню `J` принимает звонок, `K` отклоняет или завершает его, `U` переключает микрофон. Клавиши можно поменять в настройках управления Minecraft.

Голос проходит через игровое соединение. После принятия вызова клиент включает микрофон, а при завершении разговора освобождает его. Во время разговора можно отключить микрофон, включить громкую связь или свернуть телефон. В разделе «Устройства звука» можно выбрать микрофон, обычный выход и выход для громкой связи. Если оба выхода совпадают, громкая связь повышает громкость. Настройки сохраняются в клиентском файле `config/slate-messenger-audio.properties`.

## Нумерация

При запуске сервер создаёт `config/slate-messenger.json`.

```json
{
  "prefix": "999",
  "firstNumber": "2471600",
  "lastNumber": "2471699",
  "reservedNumbers": {
    "SlateA": "2471608",
    "SlateB": "2471609"
  }
}
```

`prefix` задаёт три цифры после плюса. Автоматические номера выдаются из указанного диапазона, с пропуском уже занятых и зарезервированных номеров. Резерв можно указать по нику Minecraft или UUID первого владельца, в том числе за пределами автоматического диапазона. Для чисел с ведущим нулём используйте строки. После изменения файла перезапустите сервер. Диапазон и резервы применяются при первой выдаче номера. Смена префикса меняет отображение уже выданных номеров, сохраняя их семизначную часть и историю.

По умолчанию используется префикс `999`, диапазон `1000000`–`9999999` и пустой список резервов. Если файл настроен неверно, Messenger остановит запуск сервера и выведет в журнал путь к файлу и причину ошибки. Исправьте файл и запустите сервер снова.

## Сборка

Используйте Gradle 8.8 с JDK 17 для Minecraft 1.20.1 и Gradle Wrapper с JDK 21 для Minecraft 1.21.1. Передайте абсолютные пути к JAR Pocket Slate и Inlay Web для нужной версии Minecraft и загрузчика. Команды для всех четырёх вариантов и пути к готовым JAR указаны в [таблице сборки](#build). Сборка проверяет сериализацию пакетов, изоляцию диалогов и сохранение данных. Код распространяется по GPL-3.0-or-later.
