# Pitched collision hits v1

Prepared 2026-12-04 from the user's
`freesound_community-hitting-metal-31859.mp3` download. Three distinct recorded
hits were selected, not three pitch variants of one hit. Approved container
metal-on-metal assets were not changed.

| Asset in assets/audio | Original source interval | Pitch reduction | Output length |
| --- | --- | ---: | ---: |
| collision-hit-low-a-v1.wav | 0.607917–1.027917 s | 3 semitones | 0.499456 s |
| collision-hit-low-b-v1.wav | 5.790083–6.270083 s | 4 semitones | 0.604762 s |
| collision-hit-low-c-v1.wav | 14.213375–14.733375 s | 5 semitones | 0.694150 s |

A is the shortest/least pitch-lowered variant. B uses a separate middle-recording
hit with a longer retained decay. C uses the final strong isolated hit with the
deepest pitch reduction. Source transient selection used 10 ms energy rise and
sample-level onset inspection. Several other hits exist, but these three have
quiet pre-impact sections and enough separation to avoid including a second hit.

Production format: mono PCM16, 22,050 Hz. Pitch treatment is ordinary varispeed
resampling, so pitch and duration change together. It preserves the recorded
attack shape without phase-vocoder smearing; the attack is slightly lengthened
by the lower playback rate. It does not preserve original duration. No synthetic
layers, artificial reverb, distortion, compression or time-stretching are added.
Each cut begins approximately 2 ms before its detected impact, has a 1 ms entrance
fade and 85 ms exit fade, 35 Hz high-pass and 7.5 kHz low-pass. Output peak is
-2.0002 dBFS. The endpoints are zero and there are no clipped output samples.
Three production WAVs total 79,440 bytes. manifest.json records exact filter
chains, actual pitch ratios, frame counts, source/output SHA-256 and levels.

Local review reel:
/private/tmp/BargeBoss-pitched-collision-review-v1/00-pitched-hits-A-B-C.wav
The reel plays A, B, C with one-second gaps. Individual review copies are in that
same folder. Neither the raw source nor review audio is added to the repository.
Programmatic validation is complete; this does not claim a listening review or
native-device validation.

Rebuild: `python3 docs/audio/pitched-collision-v1/prepare.py`.
Requires ffmpeg and Python 3. `--source FILE` selects the local original download;
`--review DIR` changes the local audition folder. The source is read-only.

## Source and license evidence

Title: Hitting Metal. Creator credited by the asset page: APallot (Freesound).
Pixabay asset 31859, published 2022-05-28:
https://pixabay.com/sound-effects/film-special-effects-hitting-metal-31859/

The original Pixabay asset page was successfully read on 2026-12-04. It explicitly
states that the file is free for use under the Pixabay Content License and credits
APallot. This is the verified license relied on for incorporation in Barge Boss.
The short URL failed in the web fetcher, but the category-prefixed URL above worked.

License summary: https://pixabay.com/service/license-summary/
Full license: https://pixabay.com/service/terms/
Commercial use, adaptation and inclusion in an original game are allowed without
required attribution, subject to the license's prohibited uses. Standalone
redistribution is prohibited; trimming, filtering or pitching alone should not
be treated as permission to redistribute a stock sample collection. Do not add
the raw download to a public repository or distribute these excerpts separately
as downloadable sound assets. Runtime inclusion in the original game is the
intended use. Audio retains its source license, not the repository code license.
Optional credit: Hitting Metal by APallot, via Pixabay; edited and pitched for
Barge Boss.

Secondary discovery results associate APallot's recording with CC0, but an
upstream Freesound asset page was not verified in this round. Therefore this
manifest does not relabel the user-provided Pixabay file CC0. No other similarly
named recording (for example altfuture's 23-second Hitting Metal) was substituted.

## Game integration

Contacts outside the metal/metal family use these hits: fiberglass hull pairs,
mixed hull materials, soft floats and static shore contacts. A/B alternate for
closing speed 12–65; C plays at 65 or above. Below 12 remains silent. They share
the existing 18-tick contact cooldown, instructor-radio protection, boost onset
protection and six-tick stale-event limit. Offscreen NPC-only contacts stay quiet.
Metal/metal contacts keep the separately approved container recordings. All
selection happens in shared Java; native hosts preload the same WAV catalog.
