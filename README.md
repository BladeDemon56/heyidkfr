# Beam Method

Beam Method is a Fabric client mod for sending a user-configured sequence of starter messages to a nearby player. It does not generate replies, use an AI service, or control your movement: the mod sends only the messages you configure.

## Quick start

Set up the message sequence with `/methodset`. A message is wrapped in angle brackets; an optional delay after it controls the gap before the next message:

```text
/methodset hey 1s, wsp 2s, i have a question 1s, can you be my teammate for a mctier's events?
```

The first message is sent immediately when you start. It targets the nearest other player within 50 blocks, and keeps that same target for the sequence. Each configured delay is the gap after its message. A message without an explicit delay uses the default gap of two seconds.

The trigger key defaults to **F** and can be remapped in **Options → Controls → Beam Method**. Press it once to start the sequence. It only starts when connected to a server and another player is within 50 blocks; otherwise Beam Method reports why it could not start. Press it again while the sequence is running to skip the current wait and send the next message immediately. If there is no sequence running, pressing it again starts a fresh sequence and picks the nearest player again. Use `/method` as a command fallback or `/method status` to check the state.

## Commands

- `/methodset <items>` replaces and saves the sequence. Write messages normally, separated by commas; put an optional delay after a message. Example: `/methodset hello 1s, how are you? 2s`. Angle brackets remain optional for compatibility.
- `/methodset add <items>` appends messages.
- `/methodset list` shows saved messages and their delays.
- `/methodset remove <index>` removes a message (list positions start at 1).
- `/methodset gap <duration>` changes the default gap for entries without an explicit delay when they are next configured.
- `/methodset clear` removes the saved sequence and stops a running one.
- `/method` or **F** starts the sequence, or sends the next line immediately if one is already running.
- `/method stop` cancels the running sequence.
- `/method status` shows whether a sequence is running.

Durations accept milliseconds, seconds, or minutes (`500ms`, `2s`, `1m`); a number without a unit means seconds. Delays are limited to 50 milliseconds through 10 minutes, and the list can contain up to 50 messages. The message list and default gap persist in `config/beam-mod/methods.properties`; key remapping is saved by Minecraft's normal controls settings.

## Build

Requires Java 21. Run `./gradlew build` to build against Minecraft 1.21.5, Yarn mappings, Fabric Loader, and Fabric API.
