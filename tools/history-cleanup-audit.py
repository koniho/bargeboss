#!/usr/bin/env python3
"""Read-only audit of an exact-path history-cleanup rehearsal; never rewrites refs."""
import argparse
import json
import subprocess
from pathlib import Path


def git(repo, *args):
    return subprocess.check_output(['git', '-C', str(repo), *args])


def tree(repo, ref):
    result = {}
    for row in git(repo, 'ls-tree', '-rlz', ref).split(b'\0'):
        if not row:
            continue
        meta, name = row.split(b'\t', 1)
        mode, kind, oid, size = meta.decode().split()
        result[name.decode()] = (mode, kind, oid, int(size) if size != '-' else 0)
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', default='.')
    parser.add_argument('--ref', default='HEAD')
    parser.add_argument('--candidate', required=True)
    parser.add_argument('--paths', default='docs/repository/history-cleanup-candidates.txt')
    args = parser.parse_args()
    paths = Path(args.paths).read_text().splitlines()
    assert len(paths) == len(set(paths)), 'Duplicate manifest paths'
    assert all(p.startswith('docs/art-studies/') and p.endswith('.png') and '..' not in p.split('/') for p in paths), 'Manifest exceeds first-pass scope'
    before = tree(args.source, args.ref)
    after = tree(args.candidate, 'HEAD')
    assert all(p in before for p in paths), 'Candidate is not present in the source tip'
    removed = set(paths)
    assert after == {p: v for p, v in before.items() if p not in removed}, 'Noncandidate files changed or a candidate survived'
    history = git(args.candidate, 'log', '--all', '--format=%H', '--', *paths)
    assert not history.strip(), 'Candidate paths remain reachable in rewritten history'
    # Protect explicit current code/tool inputs, even if they were accidentally
    # added to the manifest. Documentation viewer links are reviewed separately.
    refs = []
    for path in before:
        if not path.startswith(('core/', 'android/', 'ios/', 'desktop/', 'tools/', 'tests/', 'models/')):
            continue
        if not path.endswith(('.java', '.py', '.sh', '.m', '.h', '.json', '.properties')):
            continue
        content = git(args.source, 'show', f'{args.ref}:{path}').decode(errors='replace')
        refs.extend((path, p) for p in paths if p in content)
    assert not refs, f'Live source references removed paths: {refs}'
    print(json.dumps({
        'source_commit': git(args.source, 'rev-parse', args.ref).decode().strip(),
        'candidate_commit': git(args.candidate, 'rev-parse', 'HEAD').decode().strip(),
        'removed_paths': len(paths),
        'removed_tip_bytes': sum(before[p][3] for p in paths),
        'preserved_tip_files': len(after),
        'protected_tip_identical': True,
        'removed_paths_absent_from_history': True,
        'explicit_live_source_references': refs,
    }, indent=2))


if __name__ == '__main__':
    main()
