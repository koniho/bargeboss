# Radio Workshop: event-based dialogue authoring

Run `./tools/dialogue-editor.sh`, then open **http://127.0.0.1:8767** on the same
phone or computer. No account or network service is required. The server binds
only to loopback. Stop its foreground process with Ctrl-C.

Select a message, edit its event, locations, speaker and text, then **Save to
game**. Saving validates the complete script and replaces the JSON and shared-Java
export using atomic file writes with rollback. **Build and install the game to play the changes.** This is
an authoring tool, not a runtime hot-reload service. The default examples for new
event conversations are disabled so installing the tool does not add surprise
modal interruptions.

The preview uses the real portrait sheets and lets you click through branches.
It is an authoring preview, not a replacement for reviewing the shared game
renderer on the actual display. Change the preview captain, location, delivery
count and tow count to check supported substitutions.

## Current hooks

| Event | Behavior |
| --- | --- |
| `harbor.welcome` | Existing arrival greeting for Calumet, Indiana, Chicago, Tag Circuit and Thousand Islands. No choices. Montrose still has its mission-owned arrival. |
| `instructor.driving_question` | First training question. Three answers retain the existing actions: first lesson, refresher, experienced. Disabling the override restores built-in text. |
| `montrose.wake_patrol` | Montrose beach patrol dispatch. One acknowledgement retains mission progression. |
| `montrose.fireworks` | Two lighthouse barges, then a 60-second show scored per volley. One acknowledgement retains mission progression. |
| `montrose.loose_boats` | Windstorm dispatch. One Gavin acknowledgement retains mission progression; tow and drag each boat’s line to its pedestal. |
| `montrose.loose_boats.search` | Two-sentence instruction-panel copy after all four boats are tied; aim and hold the searchlight on three dockside culprits. |
| `montrose.loose_boats.complete` | Debrief copy after all boats and identifications are complete; retains the mission-owned acknowledgement. |
| `tow.connected` | A successful tow connection, including scripted attachments. Failed attempts emit nothing. |
| `cargo.delivered` | A load newly finishes the existing unloading operation. |
| `tug.damaged` | Actual tug hull damage from a hard impact or tow slam. |
| no event | Follow-up reached by a reply. It never starts independently. |

The last three hooks support new optional conversations outside training. They
wait until controls are released, lasso activity ends, and no mission dialogue
owns the channel. They do not grant rewards, alter objectives or run scripts.
The scheduler drops queued messages if their job changes or their expiry passes.
Multiple copies of the same pending event coalesce. Once-per-visit and cooldown
settings prevent repeated announcements. A chosen follow-up has its own reserved
slot and runs before unrelated queued events.

Replies can end the conversation or point to a follow-up ID. Cycles, missing
references, disabled destinations of enabled messages, chains longer than 16,
and incompatible location scopes fail validation. The editor supports at most
128 messages, four choices per authored prompt, eight queued event messages and
one reserved continuation. More events are dropped and counted rather than
allocating an unbounded queue. Dialogue interruptions themselves have eight
slots; over-nesting raises an error before changing the current prompt.

Supported text substitutions: `{captain}`, `{location}`, `{delivered}` and
`{tow_count}`. They are plain text replacement, never executable expressions.
Stable IDs use lowercase letters, digits, periods, hyphens and underscores.
Renaming an ID requires updating its reply references before saving.

## Files and cross-platform behavior

- `assets/dialogue/dialogue.json`: editable source of truth.
- `tools/dialogue_catalog.py`: registry, validation and deterministic Java export.
- `core/com/bargeboss/game/DialogueScript.java`: generated, checked-in data.
- `DialogueBook`: shared lookup, substitutions, portrait preparation and overrides.
- `EventDialogue`: shared fixed-step event scheduler and conversation ownership.
- `Dialogue`: shared modal prompt, input, queue and result lifecycle.

All platforms compile the same generated Java. Native hosts do not parse story
files or choose different dialogue. After hand-editing JSON, run
`python3 tools/dialogue_catalog.py`. `./check.sh` rejects stale generated data.
Enabled speakers for the selected location are added to its existing bounded
asset preparation; the editor does not request the whole portrait catalog.

Save uses a revision hash. If another agent/editor changes the source, a stale
save is rejected rather than overwriting their work. Export your draft, reload,
then merge/import intentionally. Unsaved drafts stay in this browser's local
storage. The last ten successful source versions are backed up under ignored
`out/dialogue-editor/backups/`. Save rollback restores both source and generated
Java if either write fails. The HTTP API checks the host, origin and session
write token, only serves fixed routes, and accepts at most 1 MiB per request.

## Adding an event

1. Add a stable key and description to `EVENTS` in `tools/dialogue_catalog.py`.
   Declare its mode and supported locations; don't repurpose existing IDs.
2. Emit it once at the real shared-Java state transition with
   `g.eventDialogue.emit(g, "your.event")`. Never emit from rendering or every
   tick of a condition. Use a constant for production callers.
3. Add a regression proving the real transition emits it and failed/repeated
   transitions do not. Exercise held controls, active mission dialogue, expiry,
   cooldown and scene reset with representative messages.
4. Create a disabled example in the editor, validate, then enable deliberately.
   Check the actual rendered conversation and the appropriate device build.

A new actor must register in `SPEAKERS` with its existing atlas and semantic radio
kind, regenerate Java, and include the same pose/registration validation as other
portraits. A new mission-controlled prompt needs an explicit override hook with
fixed choice-slot semantics. Keep mission actions in its controller; arbitrary
JSON must not be able to change gameplay or execute code.

### Title convoy tug exchange

`title.tug.request`, `title.tug.takeover` and `title.tug.released` remain nonmodal
copy hooks owned by TitleHandoff. They emit the existing crew radio chirp/arcs;
the title screen no longer displays transmission headings or captions. The
incoming tug announces its approach before line release. The takeover call fires
once the replacement occupies the towing position and its whipped line connects.
The outgoing reply follows after 98 fixed ticks, independently of motion speed.
Title motion runs nine substeps per fixed tick and retains an approximately
1.5-second exchange. Reselecting cancels a pending obsolete reply. These hooks
never open Dialogue or consume title selection input. The camera remains fixed
throughout the exchange.

Player radio messages retain the incoming heading size (19), wrapping instead
of shrinking. Wrapped lines are prepared and cached at their drawing size.

The outgoing tug only turns into the passing lane after the other hull clears
its forward route. Selection changes during an exchange queue until a safe
handover beat; selecting a retiring tug resumes from its current pose.

### Thousand Islands event series

`islands.race`, `islands.showdown`, `islands.slalom`, `islands.courier`,
`islands.cove`, `islands.rescue`, `islands.rematch` and `islands.sweep` are mission-owned overrides
spoken by Nell. Each has exactly one acknowledgement in slot zero; that reply
releases the event's start countdown. `IslandMissions` retains the prompt token,
freezes the field and event clock until the owning acknowledgement, and carries
the actual race opponents into the post-win showdown. These hooks do not support
authored branches. Retries create fresh ownership and restart the current event.
