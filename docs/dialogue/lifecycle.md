# Shared dialogue lifecycle contract

A prompt owns its text, copied answers, radio kind, optional portrait, source
vessel and stable ID. `showFrom` replaces the conversation and clears suspended
prompts. Reasserting identical active content is idempotent: it does not replay
audio, restart the panel, clear a selected result or steal input again.

`interject` suspends only an unanswered prompt. Nested interruptions resume LIFO
through `showQueued`, and retain their original prompt IDs. Already-answered
questions never return. Resuming cannot overwrite a live prompt. Invalid content
and queue overflow are rejected before input, radio or queue state changes.

Future controllers should retain `promptId()` and use `owns(id)` and
`resultFor(id)`, not consume whatever answer happens to be globally current.
`close` keeps its last result for its owning controller. `reset` is the hard scene
boundary: no choices, result, pending input or suspended conversation survives.
IDs are not recycled by reset. Replacing or closing a prompt cancels the delayed
menu pulse, so a release belonging to an older question cannot answer a new one.

Commit on the original pointer's release, once, after opening. Duplicate releases,
other fingers, drag-out and cancelled/backgrounded gestures must not commit.
Every accepted reply emits exactly one semantic radio event and one haptic tick.
Incoming speaker kinds are validated; police calls must use police radio routing.

Outgoing text is captured with `RadioAudio.reply(text)` at the event source.
Never read `Dialogue.chosen()` to caption a generic radio sound: the selected
answer may belong to a different conversation. The player's panel holds one
caption through opening, sent and closing phases. It never falls back through
old acknowledgement/reaction timers. Impact bursts coalesce. Reset clears all
portrait timers and ignores the old radio sequence. Optional acknowledgements
are discarded while busy, and cancelled modal questions never create one later.

InstructionPanel is a presentation state machine, not a transmission trigger.
Feed it the currently desired content each fixed step. It can close and reopen
without resetting at the call site. Content changes during a wipe coalesce to the
latest desired content. Neither painting a panel nor changing its opacity emits
radio or mutates gameplay.

Regression coverage lives in `DialogueLifecycleTest`, `PlayerTransmissionTest`,
`EventDialogueTest`, `CaptainTest`, the existing real-input radio/mission tests,
and `tools/test_dialogue_editor.py`. Run `./check.sh` and review actual shared
renderer output after changes. Native rendering, touch/lifecycle and performance
still require device verification; JVM correctness alone is not platform parity.

## Ambient harbor radio

Do not schedule recurring harbor-master idle banter during missions. Travel
notices and landmarks are one-shot per harbor visit, not rearmed by each job or
boundary crossing. Clear queued travel advice when the job changes so obsolete
hints cannot play later. Keep mission briefings, objective transitions and safety
warnings tied to actual events; use explicit once/cooldown rules for new hooks.

Ambient calls must use `receiveAmbientDockmaster()` or `receiveAmbientCrew(boat)`.
These mark the transmission as listen-only: the player portrait must not schedule
an automatic acknowledgement. The classification belongs to each radio event and
resets on the next transmission. Explicit dialogue selections still own their
outgoing reply; mission calls retain their normal acknowledgement behavior.
