# Pocket Slate Messenger

Call players and send messages from the Pocket Slate phone. Messenger adds **Phone** and **Messages** with in-game numbers, contacts, gallery photos and offline delivery. It follows Minecraft's language setting and includes English and Russian.

[Download Messenger 0.1.1](https://github.com/Gaigen/pocket-slate-messenger/releases/tag/v0.1.1) · [Installation](#installation) · [Set up Inlay Web](#set-up-inlay-web) · [Calls](#calls) · [Add-on map](https://github.com/Gaigen/pocket-slate/blob/main/docs/add-ons/README.md#add-on-map)

![Messages on the Pocket Slate phone with a Bank payment request in the conversation](docs/messenger.png)

## Phone and Messages

- Save contacts, rename them, copy phone numbers, and start a chat or call from a contact or the keypad.
- Send text and choose photos or drawings from the Pocket Slate gallery with **+** in a chat. Messages sent while the recipient is offline arrive on their next login. Select a message or its reply arrow to quote it. Tapping the quote takes you back to the original message when it is still in the visible history.
- Unread messages and missed calls have separate badges. The server assigns a number on your first join and saves numbers, contacts and history with the world. Removing a contact keeps the conversation. The phone shows up to 48 recent messages per chat and 50 recent calls.

On Minecraft **1.21.1**, [Bank](https://github.com/Gaigen/pocket-slate-bank/releases/tag/v0.1.0) can send a payment request to a conversation. The recipient uses **Open payment request** to open and review it in Bank. In [Delivery](https://github.com/Gaigen/pocket-slate-delivery/releases), **Message author** opens a conversation from a listing.

## Installation

Use the same Minecraft version, mod loader and Messenger version on the client and server. Install the matching Pocket Slate build on both sides. The Messenger release download requires access to its private GitHub repository.

| Minecraft | Loader | Java | Minimum requirements |
| --- | --- | --- | --- |
| 1.20.1 | Fabric | 17 | Fabric Loader 0.16.14, Fabric API 0.92.2 for 1.20.1, Pocket Slate 0.1.0-chromium.35 |
| 1.20.1 | Forge | 17 | Forge 47.4.0, Pocket Slate 0.1.0-chromium.36 |
| 1.21.1 | Fabric | 21 | Fabric Loader 0.16.14, Fabric API 0.116.12 for 1.21.1, Pocket Slate 0.1.0-chromium.35 |
| 1.21.1 | NeoForge | 21 | NeoForge 21.1.215, Pocket Slate 0.1.0-chromium.35 |

Use the official [Pocket Slate .36 release for 1.20.1](https://github.com/Gaigen/pocket-slate/releases/tag/v0.1.0-chromium.36-mc1.20.1) or [Pocket Slate .35 release for 1.21.1](https://github.com/Gaigen/pocket-slate/releases/tag/v0.1.0-chromium.35).

Back up the server world before updating. Replace the previous Messenger JAR on the server and each client.

### Set up Inlay Web

1. Put the matching Inlay Web 0.1.0-probe.24+ JAR in each player's client `mods` folder. It supplies the full phone interface for photos and calls. [Inlay Web for 1.20.1](https://github.com/Gaigen/inlay-web/releases/tag/v0.1.0-probe.24-mc1.20.1) · [Inlay Web for 1.21.1](https://github.com/Gaigen/inlay-web/releases/tag/v0.1.0-probe.24)
2. On Windows x64, open the Pocket Slate phone and select **Download Chromium** if prompted. Reopen the phone once setup finishes. Plain-text messages are available in the basic phone interface while Chromium is unavailable. [Manual setup and other platforms](https://github.com/Gaigen/inlay-web#native-runtime-distribution)

## Calls

The incoming call appears on the Pocket Slate screen. The phone can ring from another slot in your inventory. Once answered, a call stays full screen until you minimize it. Select the caller or timer in the minimized bar to reopen the call. **Audio devices** lets you choose the microphone and the outputs for handset and speaker modes.

With menus closed, press `J` to answer, `K` to decline or hang up, and `U` to toggle your microphone. You can rebind these keys in Minecraft settings. Voice travels through the game connection and microphone capture starts once the call connects. Client audio preferences are stored in `config/slate-messenger-audio.properties`.

## Numbering

The server creates `config/slate-messenger.json`. Set `prefix` to three digits and `firstNumber` and `lastNumber` to the seven-digit allocation range. Use `reservedNumbers` to assign a number to a player by username or UUID. Quote numbers with leading zeroes. Restart the server to apply changes. Changing the prefix preserves existing local numbers and history.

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
