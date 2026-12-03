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

`title.tug.request`, `title.tug.takeover` and `title.tug.released` are nonmodal copy hooks owned by
TitleHandoff. They display the authored body text under the actual SHORT TUG or
LONG TUG source label and emit the existing crew radio chirp/arcs. The catalog's
host speaker placeholder does not select a harbor-master portrait for these hooks.
The incoming tug announces its approach at the beginning, before line release.
The takeover call fires only after the replacement occupies the towing position
and its whipped line connects. The old tug first retracts its line, accelerates
ahead and clears to starboard, then waits there until takeover. The outgoing reply
follows after 98 fixed ticks (about 1.63 seconds), independently of motion speed.
Title motion runs ten physics substeps per fixed tick with tighter steering
targets; the normal handoff takes 1.5 seconds. Retraction retains a 0.15-second beat and the throw 0.25 seconds, and captions last 1.5 seconds.
Reselecting cancels a pending obsolete reply.
These hooks never open Dialogue or consume title selection input.

Title entry prepares both radio headers and all three captions at their exact draw
scales before use, avoiding first-transmission text rasterization stalls.

Player and title radio messages use the incoming heading size (19), wrapping
instead of shrinking. Player status badges/subtitles are omitted. Wrapped
lines are cached and prepared at the same size used for drawing.

The outgoing tug only turns into the passing lane after the other hull clears
its forward route. Selection changes during an exchange queue until a safe
handover beat; selecting a retiring tug resumes from its current pose.
