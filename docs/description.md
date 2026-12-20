**English** · [Deutsch](https://github.com/Marcel1853/TouchDeck_Bridge_Minecraft/blob/main/README.de.md)

A NeoForge mod that shows your Minecraft game on **[TouchDeck](https://github.com/Marcel1853/touchdeck)** –
a free macro remote for your PC that turns a phone or tablet into a control panel. FPS, RAM, CPU, TPS,
ping, durability and more appear live on the buttons, and buttons send chat messages or commands.

> [!IMPORTANT]
> **Server owners:** install the same JAR on your server to **switch off features** for players who use this
> mod – chat, commands, ping, TPS, player count or gear. → [For server owners](https://github.com/Marcel1853/TouchDeck_Bridge_Minecraft#for-server-owners)

![TouchDeck page "Minecraft" with graphs for FPS, CPU and RAM](https://raw.githubusercontent.com/Marcel1853/TouchDeck_Bridge_Minecraft/main/docs/screenshots/main.png)

| Performance | Gear |
| --- | --- |
| ![Graphs for FPS, CPU, RAM, TPS, ping and players](https://raw.githubusercontent.com/Marcel1853/TouchDeck_Bridge_Minecraft/main/docs/screenshots/performance.png) | ![Held item, armor and free slots](https://raw.githubusercontent.com/Marcel1853/TouchDeck_Bridge_Minecraft/main/docs/screenshots/gear.png) |

*The pictures show the ready-made pages with example values.*

## What you need

| | Where |
| --- | --- |
| **This mod** | [Releases](https://github.com/Marcel1853/TouchDeck_Bridge_Minecraft/releases/latest) – `touchdeck_mc-….jar` |
| **Minecraft 26.3** with **NeoForge 26.3.0.113** or newer | [neoforged.net](https://neoforged.net) |
| **TouchDeck** for the PC, with an Android app | [TouchDeck releases](https://github.com/Marcel1853/touchdeck/releases) |
| **The TouchDeck plugin "Minecraft"** with ready-made pages | in TouchDeck: *Plugins › Marketplace*, source: [touchdeck-plugins › plugins/minecraft](https://github.com/Marcel1853/touchdeck-plugins/tree/main/plugins/minecraft) |

## Installation

1. Put the JAR into the `mods` folder of your Minecraft profile.
2. In TouchDeck, switch on advanced mode (*Plugins › Advanced*) and install **Minecraft** from the marketplace.
3. On the plugin card, import the ready-made pages **Minecraft (English)** or **Minecraft (Deutsch)**.
4. Start Minecraft. The status button turns green. With everything on one PC there is nothing to configure.

## For server owners

**The same JAR works on the server and lets you decide what players with this mod may use.** It is
optional on both sides:

- **Players without this mod can still join** a server that has it. They do not notice anything.
- **Players with this mod can join servers without it.** Then only their own settings apply.

1. Put the JAR into the `mods` folder of your NeoForge server and start the server once.
2. Open `config/touchdeck_mc-common.toml` and set what you do not want to `false`:

| Setting | Default | `false` switches off |
| --- | --- | --- |
| `allowChat` | `true` | chat messages from buttons |
| `allowCommands` | `true` | commands from buttons |
| `showPing` | `true` | the ping display |
| `showTps` | `true` | the TPS display |
| `showPlayers` | `true` | the player count |
| `showGear` | `true` | durability and free slots |
| `minCooldown` | `1.5` | – (seconds between two messages, 1.5 to 60) |

Players get these rules when they join, and a button that is switched off answers "Switched off by the server".
The mod opens no TouchDeck connection on the server.

**Please note:** this works for players with an unmodified copy of the mod. It is not an anti-cheat, and
servers without NeoForge cannot switch anything off.

## How it works

```
Minecraft + mod (TCP server 127.0.0.1:34210) ◀── text/JSON lines ──▶ TouchDeck plugin ──▶ buttons, graphs, events
```

- The mod opens a small TCP server inside the game client. By default only programs on the same PC can reach it.
- The TouchDeck plugin connects to it and reconnects by itself. While it is connected, the mod sends the
  state of the game every 10 ticks (adjustable from 5 to 100).
- When you press a button, the plugin sends one chat message or command. The mod checks it and answers
  with "sent" or the reason for the refusal.
- **TPS** is exact in single player. On servers it is estimated from the time packets the server sends
  anyway, and shown with "≈".
- **Server address, ping and player count** are what your own client already knows. The mod requests nothing extra.

### Protocol

For your own programs: connect, send `TDMC 2` (or `TDMC 2 <password>`) as the first line, then
`<id> chat <text>` or `<id> cmd <text>`. The mod answers with JSON lines:

- `{"type":"state", …}` – the state of the game
- `{"type":"ack","id":1,"code":"ok"}` – the answer to a message. Other codes: `cooldown`, `length`,
  `slash`, `bad`, `off`, `server`, `blocked`
- `{"type":"denied"}` – wrong password

## Fair play

- The mod only shows information and sends text. It does not move, click, aim or automate anything.
- One press is one message, with a cooldown of at least 1.5 seconds. The same text is refused for 5 seconds.
- The TouchDeck plugin adds a break of 10 seconds after each message and never sends from events.
- Every server has its own rules. If you are not sure whether a mod like this is allowed, ask first.

## Settings

In the game under *Mods › TouchDeck Bridge › Config*, or in `config/touchdeck_mc-client.toml`:

| Setting | Default | Meaning |
| --- | --- | --- |
| `enabled` | on | TouchDeck connection |
| `address`, `port` | `127.0.0.1`, `34210` | where the mod listens |
| `password` | empty | required if the address is not this PC, at least 12 characters |
| `allowChat`, `allowCommands` | on | what buttons may send |
| `cooldown` | 1.5 | seconds between two messages |
| `blockedCommands` | empty | commands that are never sent, separated by commas |
| `updateTicks` | 10 | update interval |
| `show…` | on | switch single displays off |

**TouchDeck on another PC:** enter the LAN address of the gaming PC and a password in the mod, and the same
in the plugin. The connection is **not encrypted**: use it only in your home network, never through port
forwarding.

## Build it yourself

Needs JDK 25 and internet:

```
./gradlew build        # Windows: gradlew.bat build
```

The JAR is in `build/libs/`. GitHub Actions builds every push, and a tag `v…` creates a release.

## How it is made

This mod and the plugin are written with AI (Claude by Anthropic): the code and most of the texts. I decide
what they should do. Linux is the system in use here; **Windows is untested**. Bug reports and ideas
are welcome under [Issues](https://github.com/Marcel1853/TouchDeck_Bridge_Minecraft/issues).

License: [MIT](https://github.com/Marcel1853/TouchDeck_Bridge_Minecraft/blob/main/LICENSE). Not an official Minecraft product, and not approved by or associated with Mojang or Microsoft.
