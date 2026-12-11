import re, subprocess
from pathlib import Path
from urllib.parse import unquote
files=set(subprocess.check_output(['git','ls-files','*.md'],text=True).splitlines())|set(subprocess.check_output(['git','ls-files','--others','--exclude-standard','*.md'],text=True).splitlines())
for f in sorted(files):
    if f.startswith('.'): continue
    for i,line in enumerate(Path(f).read_text(encoding='utf-8-sig').splitlines(),1):
        for raw in re.findall(r'(?<!!)(?<!\\)\]\(([^ )]+)',line):
            if re.match(r'^\w+:',raw): continue
            path,_,frag=unquote(raw).partition('#')
            p=Path(f).parent/path if path else Path(f)
            if path and not p.exists(): print(f'{f}:{i}: {raw}')
            elif frag and p.is_file() and p.suffix=='.md':
                anchors={re.sub(r'[^\w -]','',m.lower()).replace(' ','-') for m in re.findall(r'^#{1,6} (.+)$',p.read_text(encoding='utf-8-sig'),re.M)}
                if frag not in anchors and f in ('README.md','DOCUMENTATION_INDEX.md','USER_GUIDE.md','CONTRIBUTING.md','CLAUDE.md','docs/testing/JMH_BENCHMARKING_GUIDE.md'): print(f'{f}:{i}: {raw}')

