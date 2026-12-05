# Art-study history cleanup: first rehearsal

Status: **rehearsal only; no shared history rewritten and no production files deleted.**
The normal policy/documentation commit can be pushed without rewriting history.

## Retention decision

Keep production assets, source models and textures, generators, prompts, geometry
and effect-anchor metadata, provenance/licenses, approved references, compact
accepted-design previews, and written lessons from rejected approaches. Do not
retain every generated material sheet, turntable, contact sheet, preview movie or
superseded candidate as permanent source. Use ignored `out/` or `build/` for these.
The enforceable working instructions are in [AGENTS.md](../../AGENTS.md).

Do not delete `docs/art-studies` wholesale. Current generators/tests read source
textures and model-anchor metadata from it. This first pass preserves those, and
also preserves the v3/v6 tug lit sheets used by comparison generators. Current
v7 tug and v6 barge study families are outside this first-pass scope. Future input
migration should move required source files into documented source directories.

## Exact first-pass scope and measurements

Baseline main: `7bb01f3f732f66697c3f7dd0421682e4f1134957`.
The [71-path manifest](history-cleanup-candidates.txt) removes only generated PNG
sheets from tug model v1–v6 and barge model v1–v5. It uses exact paths, not a blanket
binary-size threshold or a directory-wide deletion. Source models, texture inputs,
references, notes, anchors and compact comparison/proof images are retained.

| Measurement | Before | After |
| --- | ---: | ---: |
| Main-only packed Git history | 627.7 MiB | 537.0 MiB |
| Candidate paths at the main tip | 71 | 0 |
| Retained main-tip files | 7,050 | 7,050, identical |

Savings: **90.7 MiB packed history (14.5%)**; **94.1 MiB** of current exported files.
The rehearsal rewrote 459 commits. Resulting rehearsal tip:
`d7690f224a93557d627c0174b2127665163c47d0`.
These measurements are specific to this baseline and manifest, not a prediction
of GitHub's storage or a promise that existing clones shrink after a normal pull.

## Backup and verification

On this development checkout, the ignored backup is
`.private/history-cleanup/before-cleanup-2026-12-04.bundle`, with a SHA-256 sidecar.
`git bundle verify` passed. This preserves all locally available refs/history,
not uncommitted files, ignored artwork, unreachable objects or GitHub-only refs.
Do not delete this backup or rely on `out/` as its permanent location. Copy it to
an independent storage location before any real shared-history rewrite.

The isolated bare candidate is `out/history-cleanup/rehearsal.git`.
`git fsck --full` passed. The read-only audit verifies every retained tip file's
mode/type/blob is unchanged, all manifest paths are absent from rewritten history,
and no explicit current code/tool source references a removed path. This does not
prove historical scripts or dynamically composed paths can regenerate old studies.
No game rebuild is needed to assess byte-identical retained production files.

```sh
python3 tools/history-cleanup-audit.py \
  --ref 7bb01f3f732f66697c3f7dd0421682e4f1134957 \
  --candidate out/history-cleanup/rehearsal.git
```

Detailed audit, pack counts, commit mapping and logs remain under ignored
`out/history-cleanup/`. The rehearsal used git-filter-repo 2.47.0 installed locally
there; no global tooling or live refs were changed.

## Before requesting approval to replace shared history

1. Review the exact manifest and finish archival-viewer handling. Old study HTML
   previews refer to the full sheets; they will not function in the candidate.
   Replace those viewers with an archive notice/retained comparison preview, and
   document historical references before publishing the cleaned tip.
2. Reconcile all GitHub refs. The captured inventory has 20 branch refs; three
   tips were not present locally: `codex/montrose-wake-patrol`, `codex/tug-handoff`,
   and `codex/tug-selection`. Fetch/back up and inspect those before choosing
   which branches to rewrite or retire. This rehearsal covers **main only**.
3. Coordinate a brief push freeze with other developers/agents, take a fresh
   remote-ref snapshot and an independently stored complete backup, and rerun
   the rehearsal against the then-current tips. Review dependent branches/PRs,
   tags, CI references and any release consumers of old commit IDs.
4. Verify protected files and required build/asset checks on the final candidate.
   Obtain explicit approval for the exact branches/tags being replaced. Use
   explicit expected-old-SHA leases, never an unreviewed force-push of all refs.
5. After approval/push, use fresh clones and migrate outstanding work carefully;
   do not merge old branches back into the rewritten history. Keep the backup.
   GitHub PR refs/caches may retain old objects and require separate support or
   retention handling; do not promise immediate server-side garbage collection.

No force-push, branch deletion or historical cleanup has been applied to GitHub.
