#!/usr/bin/env python3
"""Check Educates clickable actions (```terminal:execute, ```dashboard:..., ```editor:... ) in workshop content.

Why: the body of each action block is YAML. If it is not valid YAML, Educates shows the block as plain
text ("command: ...") - and ALL action blocks after it on the same page stop working too.
Typical cause: a colon in a plain value, e.g. `key.separator=:` at the end of a line or `a: b` inside
the command. Fix: use the block form
    command: |-
      the command, any characters allowed
Usage: scripts/check-workshop-blocks.py [workshops-dir]   (exit code 1 on error)
"""
import glob, os, re, sys
import yaml

root = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'workshops')
block = re.compile(r'^```((?:terminal|dashboard|editor|section|examiner|files|workshop|clipboard)[:a-z-]*)\n(.*?)^```', re.S | re.M)
total = bad = 0
for f in sorted(glob.glob(os.path.join(root, '*', 'workshop', 'content', '**', '*.md'), recursive=True)):
    text = open(f, encoding='utf-8').read()
    for m in block.finditer(text):
        total += 1
        kind, body = m.group(1), m.group(2)
        line = text[:m.start()].count('\n') + 1
        why = ''
        try:
            data = yaml.safe_load(body) if body.strip() else {}
            if data is not None and not isinstance(data, dict):
                why = f'body is not a YAML mapping ({type(data).__name__})'
            elif kind.startswith('terminal:execute') and not isinstance((data or {}).get('command'), str):
                why = 'missing or non-text "command"'
        except yaml.YAMLError as e:
            why = 'invalid YAML: ' + str(e).splitlines()[0]
        if why:
            bad += 1
            print(f'{os.path.relpath(f)}:{line} [{kind}] {why}\n    {body.splitlines()[0][:140] if body else ""}')
# resources/workshop.yaml: the Educates CRD accepts only spec.duration matching ^\d+(s|m|h)$ (e.g. 150m, not 2h30m)
for f in sorted(glob.glob(os.path.join(root, '*', 'resources', 'workshop.yaml'))):
    for doc in yaml.safe_load_all(open(f, encoding='utf-8')):
        d = ((doc or {}).get('spec') or {}).get('duration') if isinstance(doc, dict) and doc.get('kind') == 'Workshop' else None
        if d is not None and not re.fullmatch(r'\d+(s|m|h)', str(d)):
            bad += 1
            print(f'{os.path.relpath(f)}: spec.duration "{d}" – Educates accepts only one unit, e.g. 150m')
print(f'{total} action blocks checked, {bad} broken')
sys.exit(1 if bad else 0)
