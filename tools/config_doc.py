"""Writes docs/config.md: every switch in vbparity-common.toml with its section, default and comment, read from
shared/ParityConfig.java. Run from the project root: python -I tools/config_doc.py"""
import re

SRC = 'src/main/java/com/coolfreeze23/vbparity/shared/ParityConfig.java'
STRING = re.compile(r'"((?:[^"\\]|\\.)*)"')

s = open(SRC, encoding='utf-8').read()
body = s[s.index('static {'):s.index('SPEC = b.build();')]
rows, section = [], None
for stmt in re.split(r';\s*\n', body):
    m = re.search(r'\.push\("([^"]+)"\)', stmt)
    if m:
        section = m.group(1)
    d = re.search(r'\.define\("([^"]+)",\s*(true|false)\)', stmt)
    if not d:
        continue
    comment = ' '.join(STRING.findall(stmt.split('.define(')[0]))
    comment = re.sub(r'\s+', ' ', comment.replace('\\"', '"')).strip()
    rows.append((section, d.group(1), d.group(2), comment))

out = ['# Config: `vbparity-common.toml`', '',
       f'Every switch, generated from the code ({len(rows)} switches). Unless the table says otherwise, a switch defaults to',
       '`true`: exactly like the current game. Set one to `false` to keep 1.21.1 behaviour for that part.',
       'Sections are the TOML tables.', '']
cur = None
for sec, key, default, comment in rows:
    if sec != cur:
        out += ['', f'## `[{sec}]`', '', '| Switch | Default | What it does |', '|---|---|---|']
        cur = sec
    out.append('| `{}` | `{}` | {} |'.format(key, default, comment.replace('|', '\\|')))
with open('docs/config.md', 'w', encoding='utf-8', newline='\n') as f:
    f.write('\n'.join(out) + '\n')
print(len(rows), 'switches')
