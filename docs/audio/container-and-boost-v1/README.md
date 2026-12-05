# Container impacts and diesel boost v1

Prepared 2026-12-04. The user approved the three container edits previously
reviewed as stereo auditions. These production derivatives keep the approved
source intervals and fades, downmix to mono, and resample to 22,050 Hz PCM16.
Peak normalization is repeated after downmix/resampling to retain 2 dB headroom.
Container cues have no pitch changes. The boost rev is lowered three semitones
using baked varispeed from the original download. No synthesized layers,
time-stretching or added reverb are used.

| Production asset in assets/audio | Length | Source interval | Purpose |
| --- | ---: | --- | --- |
| container-impact-short-v1.wav | 0.780 s | skips #2: 1.445–2.225 s | Compact steel contact |
| container-shunt-heavy-v1.wav | 1.120 s | skips #3: 72.105–73.225 s | Heavy shunt contact |
| container-steel-clang-v1.wav | 0.950 s | skips #3: 43.695–44.645 s | Alternate steel contact |
| boost-diesel-rev-v1.wav | 1.903 s | truck rev: 0.320–1.920 s | Boost activation |

All four assets together occupy 209,770 bytes. Exact sample counts, source and
output SHA-256 hashes, filter chains and measured levels are in manifest.json.
Output peaks are -2.0002 dBFS, with no clipped output samples. No native playback
or perceptual listening validation is claimed by this preparation step.

## Diesel classification

The 6.456-second user download contains two rev gestures separated by a quiet
trough. Classification is based on 100 ms RMS envelope analysis and source
metadata, not a claimed listening review or measured engine RPM.

| Source interval | Classification | Review export |
| --- | --- | --- |
| 0.00–0.28 s | Quiet lead-in; omitted | None |
| 0.28–2.40 s | Brief rise, peak around 0.9 s, fall after 1.4 s | 01-brief-rev-full.wav |
| 2.40–3.30 s | Quiet gap; omitted | None |
| 3.30–5.95 s | Longer sustained rev; strongest around 4.0–4.2 s, falling after 4.9 s | 02-long-rev-full.wav |
| 5.95–6.456 s | Quiet residual tail; omitted | None |
| 0.32–1.92 s | Selected brief boost trim, retaining rise and initial natural decay | 03-selected-boost-trim.wav |

Review files are outside the repository in
/private/tmp/BargeBoss-diesel-rev-review-v1/.
00-revs-and-selected-boost.wav plays both full revs, then the original selected trim and the lowered selected boost,
with one-second gaps. The lowered version is 04-selected-boost-low.wav. The shorter first gesture was selected so a boost cue
finishes sooner and occupies less of the engine/radio mix. It remains a single
real recorded rev, with 4 ms onset fade and 190 ms terminal fade.
The requested -3 semitones use a 24,000 to 20,182 Hz rate reinterpretation
(actual -2.999583 semitones), followed by 22,050 Hz resampling. The original
0.320–1.920 s excerpt therefore lasts 1.902721 s (41,955 samples). The final
boost WAV is 83,954 bytes. Its attack shape is retained with the modest duration
change inherent in varispeed; no phase-vocoder processing is applied.

## Reproduction

Run `python3 docs/audio/container-and-boost-v1/prepare.py` from the repository.
Requires Python 3 and ffmpeg. `--sources DIR` selects the local original-download
folder; `--review DIR` selects the untracked audition output directory. Originals
are read only, remain outside the repository, and are not included in this commit.
Production files are excerpts with 35 Hz high-pass, 10.5 kHz low-pass for impacts
or 8 kHz for revs, short entrance/exit fades, mono downmix and peak normalization.

See LICENSES.md before distribution. This folder does not relicense the audio
under the code repository's license.

## Shared game routing

`VehicleCatalog.contactMaterial` classifies tug/barge and police aluminum hulls
as metal; recreational hulls are fiberglass. Floating steel navigation marks
are metal; yielding soft mooring floats are rubber. Lock doors supply their
steel material explicitly. Unspecified static shore contacts are nonmetal.
Cargo contents and painted render materials do not override hull construction.

Only pairs of metal contact surfaces play the container cuts. Closing speed
below 12 world units/second is silent; impacts at 65 or above use the heavy shunt.
Lighter impacts alternate short/clang deterministically. Existing pair suppression,
an 18-tick audio cooldown, and visibility/player relevance bound chatter. Cues
protect instructor radio, duck the engine briefly, and expire after six ticks
if the host misses their onset. Original nonmetal contact behavior stays silent.

A successful bidirectional Montrose chevron activation emits the selected rev
once. Speed, approach tolerance and spent-marker rearm remain the existing rules.
Native hosts preload these four cues through the existing shared audio catalog;
there is no per-contact decode or new audio cache. Total PCM payload is 209,594
bytes (about 205 KiB), excluding native mixer/conversion overhead.

Update: the later [pitched collision family](../pitched-collision-v1/README.md)
now supplies the previously silent nonmetal-pair contacts described above.
Container and boost cue routing remain unchanged.
