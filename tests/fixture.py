import json, re, subprocess,concurrent.futures,os
from pathlib import Path
os.chdir(Path(__file__).resolve().parent)
os.makedirs('art',exist_ok=True)
a=json.load(open('../out/pt.json'))
ids={}
for i in a:
 if i['status']!='AVAILABLE':continue
 s=i.get('steamUrl') or ''
 g=ids.setdefault(i['title'],dict(title=i['title'],pub=i.get('publisher'),genres=i.get('genres'),variants=[],id=str(i['id'])))
 g['variants'].append(dict(label=i.get('store'),id=str(i['id'])))
 if (m:=re.search(r'/app/(\d+)',s)):
  base='https://cdn.cloudflare.steamstatic.com/steam/apps/'+m.group(1)+'/'
  g.update(hero=base+'library_hero.jpg',cover=base+'header.jpg')
games=list(ids.values())
genres=sorted(set(x for g in games for x in g['genres']),key=lambda x:-sum(x in g['genres'] for g in games))
rows=[dict(title=x,games=sorted([g for g in games if x in g['genres']],key=lambda g:'cover' not in g)[:18]) for x in genres]
hero=sorted([g for g in games if 'hero' in g],key=lambda g:-len(g['variants']))[:6]
print([g['title'] for g in hero],flush=True)
json.dump(dict(rows=rows,lib=[],genres=genres,hero=hero),open('catalog.json','w'))
def fetch(u):
 f='art/'+u.split('/')[-2]+u.split('/')[-1]
 if not os.path.exists(f) and os.getenv('FETCH_ART'):subprocess.call(['curl','-fsSL','--max-time','14',u,'-o',f])
list(concurrent.futures.ThreadPoolExecutor(8).map(fetch,set([g['hero'] for g in hero]+[g['cover'] for row in rows[:4] for g in row['games'][:8] if 'cover' in g])))
