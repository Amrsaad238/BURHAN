#!/usr/bin/env python3
"""python build_meta.py quran-data.js -> meta.json"""
import sys,re,ast,json
src=open(sys.argv[1],encoding='utf-8-sig').read()
src=re.sub(r'/\*.*?\*/|(?m:^\s*//[^\n]*)','',src,flags=re.S)
def arr(*names):
    for n in names:
        m=re.search(r'QuranData\.%s\s*=\s*(\[.*?\])\s*;'%n,src,re.S)
        if m: return ast.literal_eval(m[1])
    raise SystemExit('missing '+names[0])
su=[x for x in arr('Sura') if len(x)>=8]
assert len(su)==114 and sum(x[1] for x in su)==6236
t=0
for x in su: assert x[0]==t; t+=x[1]
def refs(count,*names):
    r=[x for x in arr(*names) if len(x)==2]
    if len(r)==count+1: r=r[:-1]  # end marker
    assert len(r)==count,(names[0],len(r))
    k=[su[s-1][0]+a for s,a in r]
    assert k[0]==1 and k==sorted(set(k)) and all(1<=a<=su[s-1][1] for s,a in r),names[0]
    return r
json.dump({"suras":[{"n":x[4],"c":x[1],"m":x[7]=="Meccan"} for x in su],
 "juz":refs(30,'Juz'),"quarters":refs(240,'HizbQaurter','HizbQuarter'),"pages":refs(604,'Page')},
 open('meta.json','w',encoding='utf-8'),ensure_ascii=False)
print('meta.json ok')
