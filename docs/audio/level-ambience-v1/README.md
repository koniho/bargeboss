# Level ambience v1

Eight distinct environmental mixes, each a 36-second stereo PCM16 WAV at
22,050 Hz. Source recordings are combined with original, gently modulated
filtered wind noise; the storm also includes an original rain-like wash. There
is no music, gameplay impact cue, synthesized beep, or added reverb. Source
previews are lossy MP3 renditions, not pristine original WAVs.

| Runtime asset | Distinguishing layers |
| --- | --- |
| ambience-training-v1.wav | Sheltered water, narrow stereo, very distant workshop and yard |
| ambience-calumet-v1.wav | Broader river wash, industrial exterior, faint low machinery |
| ambience-montrose-v1.wav | Brighter open lake wash, air movement, faint distant wildlife/traffic |
| ambience-indiana-v1.wav | Water with a stronger distant mechanical rumble and factory exterior |
| ambience-chicago-v1.wav | Open water plus wider distant road traffic |
| ambience-canal-v1.wav | Narrow water channel, subdued mechanical hum and industrial surroundings |
| ambience-islands-v1.wav | Ontario river/distant wildlife field recording with softer lake movement |
| ambience-montrose-storm-v1.wav | Two distinct wave excerpts, broader wind and fine rain-like noise |

These are designed setting impressions, not location-authentic documentary
recordings. Actual field-recording locations include Northumberland, Ontario,
Tucson, Brooklyn and Santa Cruz de Tenerife. The natural sources retain their
own environmental details. No geographic authenticity or listening approval is
claimed. Sources, full offsets and layer gains are recorded in the JSON files.

Production RMS targets are -25 dBFS for training, -24 for canal/islands, -23
for the other normal locations and -22 for storm. A smooth soft-knee -8 dBFS crest ceiling restrains unusually close splashes or
wildlife calls; level and crest control are balanced in five offline passes.
No hard clipping is used. The
shared 0.35 bus gain supplies an additional approximately 9 dB attenuation.
Native playback, phone audibility and perceptual balance require listening
review; numeric checks do not prove that background wildlife or machinery is
appropriately subtle on every speaker.

## Loop construction and validation

Each long-source bed uses a 40-second excerpt with four seconds of cosine
crossfade overlap to produce 36 seconds. At the file boundary, the last segment
continues into the sample following the original overlap segment, rather than
fading to silence. The short traffic source uses its own two-second overlap and
is tiled before the final four-second transition. Wind and rain textures are
periodic frequency-domain noise with integer-cycle slow modulation. All filtering
and composition is offline. Runtime hosts only transport a selected finished WAV.

Manifest metrics include peak/RMS, the final-to-first sample difference relative
to ordinary sample deltas, 100 ms RMS across the seam, lowest 100 ms RMS anywhere,
file hash and complete mix configuration. Source offsets are seconds before
loop construction. Level mixes use separate excerpts, bands, widths and relative
layer levels; they are not differently pitched copies of a single track.

Review audio remains outside the repository:
/private/tmp/BargeBoss-level-ambience-review-v1/

- 00-location-comparison.wav: seven seconds per location, in table order, with gaps.
- 01-location-comparison-plus6dB.wav: same comparison raised 6 dB for easier audition.
- <location>-wrap-check.wav: last three seconds followed by first three seconds.

No perceptual audition is asserted. Source licenses, PCM formatting, clipping,
finite samples and boundary metrics are checked programmatically.

## Reproduce

Use Python 3 with NumPy/SciPy and ffmpeg, ideally in an isolated environment.
`python3 docs/audio/level-ambience-v1/prepare.py --sources /path/to/sources`
expects lake.mp3, islands.mp3, industrial.mp3, traffic.mp3, machine.mp3 and
sources.json (metadata is preserved beside this README). Source preview URLs
are in sources.json. Raw downloads are retained only in
/private/tmp/BargeBoss-level-ambience-sources/, not in this repository.
`--review DIR` changes the local audition output directory.

Environment note: the pre-existing /private/tmp/bargeboss-audio-venv executable
was not isolated as expected; pip installed NumPy 2.0.2 and SciPy 1.13.1 into
/Users/akho/Library/Python/3.9/. No further global dependency modifications were
made. This is a development-machine side effect, not a game dependency.

## Final measured outputs

Each runtime WAV is 3,175,244 bytes (3,175,200 bytes PCM); all eight total
25,401,952 bytes. Every loop has exactly 793,800 stereo frames. All format,
length, RMS, peak, wrap, non-silence and SHA-256 checks passed.

| Location | RMS dBFS | Peak dBFS | Wrap sample delta FS | 100 ms seam RMS change dB |
| --- | ---: | ---: | ---: | ---: |
| training | -25.17 | -13.97 | 0.021820 | -0.13 |
| calumet | -23.24 | -13.62 | 0.020721 | +0.21 |
| montrose | -23.24 | -13.48 | 0.012726 | +0.45 |
| indiana | -23.23 | -13.63 | 0.001862 | +1.02 |
| chicago | -23.24 | -13.31 | 0.030060 | -0.96 |
| canal | -24.20 | -13.85 | 0.003235 | -1.16 |
| islands | -24.35 | -12.68 | 0.024841 | +1.36 |
| montrose-storm | -22.27 | -13.44 | 0.016998 | -0.43 |

## Runtime integration

AmbienceAudio owns track selection for all six location entries and nested
training. Jobs at a location share its setting; swimmer rescue and loose boats
select the dedicated Montrose storm mix. The environmental bus follows Sound
volume/mute, independently of Music, and is reduced to 25% during radio. It is
silent on title, pause, settings and finish screens, and on native focus loss.

Android uses one asynchronously prepared MediaPlayer; iOS prepares one AVAudioPlayer
on a worker with stale-result rejection and coalesced level changes. Desktop
streams through an 8 KiB transfer buffer and 16 KiB line buffer. Hosts never
select geography themselves. No ambience is loaded into SoundPool or the engine
PCM arrays. Only the current loop is retained, rather than all eight decoded
tracks. Actual native memory overhead depends on the platform decoder.
