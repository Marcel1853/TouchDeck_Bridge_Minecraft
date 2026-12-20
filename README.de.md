# TouchDeck Bridge für Minecraft

[English](README.md) · **Deutsch**

Eine NeoForge-Mod, die dein Minecraft auf **[TouchDeck](https://github.com/Marcel1853/touchdeck)** zeigt –
einer kostenlosen Makro-Fernbedienung für den PC, die Handy oder Tablet zum Bedienfeld macht. FPS, RAM, CPU,
TPS, Ping, Haltbarkeit und mehr stehen live auf den Buttons, und Buttons senden Chat-Nachrichten oder Befehle.

> [!IMPORTANT]
> **Server-Betreiber:** Installiere dieselbe JAR auf deinem Server, um für Spieler mit dieser Mod **Funktionen
> abzuschalten** – Chat, Befehle, Ping, TPS, Spielerzahl oder Ausrüstung. → [Für Server-Betreiber](#für-server-betreiber)

![TouchDeck-Seite „Minecraft“ mit Graphen für FPS, CPU und RAM](docs/screenshots/main.png)

| Leistung | Ausrüstung |
| --- | --- |
| ![Graphen für FPS, CPU, RAM, TPS, Ping und Spieler](docs/screenshots/performance.png) | ![Werkzeug, Rüstung und freie Plätze](docs/screenshots/gear.png) |

*Die Bilder zeigen die fertigen Seiten (englische Fassung) mit Beispielwerten.*

## Was du brauchst

| | Wo |
| --- | --- |
| **Diese Mod** | [Releases](https://github.com/Marcel1853/TouchDeck_Bridge_Minecraft/releases/latest) – `touchdeck_mc-….jar` |
| **Minecraft 26.3** mit **NeoForge 26.3.0.113** oder neuer | [neoforged.net](https://neoforged.net) |
| **TouchDeck** für den PC, mit Android-App | [TouchDeck-Releases](https://github.com/Marcel1853/touchdeck/releases) |
| **Das TouchDeck-Plugin „Minecraft“** mit fertigen Seiten | in TouchDeck: *Plugins › Marktplatz*, Quelltext: [touchdeck-plugins › plugins/minecraft](https://github.com/Marcel1853/touchdeck-plugins/tree/main/plugins/minecraft) |

## Installation

1. Die JAR in den `mods`-Ordner deines Minecraft-Profils legen.
2. In TouchDeck den erweiterten Modus einschalten (*Plugins › Erweitert*) und **Minecraft** aus dem Marktplatz installieren.
3. Auf der Plugin-Karte die fertigen Seiten **Minecraft (Deutsch)** oder **Minecraft (English)** importieren.
4. Minecraft starten. Der Status-Button wird grün. Läuft alles auf einem PC, musst du nichts einstellen.

## Für Server-Betreiber

**Dieselbe JAR läuft auch auf dem Server, und du bestimmst damit, was Spieler mit dieser Mod benutzen dürfen.**
Sie ist auf beiden Seiten freiwillig:

- **Spieler ohne diese Mod kommen trotzdem auf den Server.** Sie merken nichts davon.
- **Spieler mit dieser Mod kommen auch auf Server ohne sie.** Dann gelten nur ihre eigenen Einstellungen.

1. Die JAR in den `mods`-Ordner deines NeoForge-Servers legen und den Server einmal starten.
2. `config/touchdeck_mc-common.toml` öffnen und auf `false` setzen, was du nicht möchtest:

| Einstellung | Standard | `false` schaltet ab |
| --- | --- | --- |
| `allowChat` | `true` | Chat-Nachrichten per Button |
| `allowCommands` | `true` | Befehle per Button |
| `showPing` | `true` | die Ping-Anzeige |
| `showTps` | `true` | die TPS-Anzeige |
| `showPlayers` | `true` | die Spielerzahl |
| `showGear` | `true` | Haltbarkeit und freie Plätze |
| `minCooldown` | `1.5` | – (Sekunden zwischen zwei Nachrichten, 1,5 bis 60) |

Spieler bekommen diese Regeln beim Betreten, und ein abgeschalteter Button antwortet „Vom Server ausgeschaltet“.
Eine TouchDeck-Verbindung öffnet die Mod auf dem Server nicht.

**Bitte beachten:** Das wirkt bei Spielern mit unveränderter Mod. Es ist kein Anti-Cheat, und Server ohne
NeoForge können nichts abschalten.

## So funktioniert es

```
Minecraft + Mod (TCP-Server 127.0.0.1:34210) ◀── Text-/JSON-Zeilen ──▶ TouchDeck-Plugin ──▶ Buttons, Graphen, Events
```

- Die Mod öffnet im Spiel einen kleinen TCP-Server. Standardmäßig erreichen ihn nur Programme auf demselben PC.
- Das TouchDeck-Plugin verbindet sich damit, nach einem Abbruch auch von selbst wieder. Solange es verbunden
  ist, schickt die Mod alle 10 Ticks den Zustand des Spiels (einstellbar von 5 bis 100).
- Drückst du einen Button, schickt das Plugin eine Chat-Nachricht oder einen Befehl. Die Mod prüft das und
  antwortet mit „gesendet“ oder dem Grund der Ablehnung.
- **TPS** sind im Einzelspieler genau. Auf Servern werden sie aus den Zeitpaketen geschätzt, die der Server
  ohnehin schickt, und mit „≈“ angezeigt.
- **Server-Adresse, Ping und Spielerzahl** kennt dein Spiel ohnehin. Die Mod fragt nichts zusätzlich ab.

### Protokoll

Für eigene Programme: verbinden, als erste Zeile `TDMC 2` (oder `TDMC 2 <Passwort>`) senden, danach
`<id> chat <Text>` oder `<id> cmd <Text>`. Die Mod antwortet mit JSON-Zeilen:

- `{"type":"state", …}` – der Zustand des Spiels
- `{"type":"ack","id":1,"code":"ok"}` – die Antwort auf eine Nachricht. Andere Codes: `cooldown`, `length`,
  `slash`, `bad`, `off`, `server`, `blocked`
- `{"type":"denied"}` – falsches Passwort

## Fairplay

- Die Mod zeigt nur Informationen und sendet Text. Sie bewegt, klickt, zielt und automatisiert nichts.
- Ein Druck ist eine Nachricht, mit mindestens 1,5 Sekunden Abklingzeit. Derselbe Text wird 5 Sekunden lang abgelehnt.
- Das TouchDeck-Plugin macht nach jeder Nachricht zusätzlich 10 Sekunden Pause und sendet nie aus Events.
- Jeder Server hat eigene Regeln. Wenn du nicht sicher bist, ob so eine Mod erlaubt ist, frag vorher nach.

## Einstellungen

Im Spiel unter *Mods › TouchDeck Bridge › Konfiguration* oder in `config/touchdeck_mc-client.toml`:

| Einstellung | Standard | Bedeutung |
| --- | --- | --- |
| `enabled` | an | TouchDeck-Verbindung |
| `address`, `port` | `127.0.0.1`, `34210` | wo die Mod erreichbar ist |
| `password` | leer | Pflicht, wenn die Adresse nicht dieser PC ist, mindestens 12 Zeichen |
| `allowChat`, `allowCommands` | an | was Buttons senden dürfen |
| `cooldown` | 1.5 | Sekunden zwischen zwei Nachrichten |
| `blockedCommands` | leer | Befehle, die nie gesendet werden, mit Komma getrennt |
| `updateTicks` | 10 | Abstand der Aktualisierung |
| `show…` | an | einzelne Anzeigen abschalten |

**TouchDeck auf einem anderen PC:** in der Mod die LAN-Adresse des Spiele-PCs und ein Passwort eintragen, im
Plugin dasselbe. Die Verbindung ist **nicht verschlüsselt**: nur im Heimnetz benutzen, nie über eine
Portfreigabe.

## Selbst bauen

Braucht JDK 25 und Internet:

```
./gradlew build        # Windows: gradlew.bat build
```

Die JAR liegt in `build/libs/`. GitHub Actions baut jeden Push, ein Tag `v…` erzeugt ein Release.

## Wie sie entsteht

Diese Mod und das Plugin sind mit KI geschrieben (Claude von Anthropic): der Code und die meisten Texte. Ich
lege fest, was sie können sollen. Benutzt wird das Ganze hier unter Linux; **Windows ist ungetestet**.
Fehlerberichte und Ideen sind willkommen unter
[Issues](https://github.com/Marcel1853/TouchDeck_Bridge_Minecraft/issues).

Lizenz: [MIT](LICENSE). Kein offizielles Minecraft-Produkt, nicht von Mojang oder Microsoft genehmigt oder mit ihnen verbunden.
