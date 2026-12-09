#!/usr/bin/env python3
"""Run from quran/. Line breaks: QUL QPC V1. Words: Tanzil only."""
import json,re,sqlite3,collections
A=json.load(open('data/assets/quran/ayahs.json'));M=json.load(open('data/assets/quran/meta.json'))
W=sorted(json.load(open('tools/source/qpc-v1-glyph-codes-wbw.json')).values(),key=lambda x:x['id'])
letter=re.compile('[\u0621-\u064A\u0671]')
per=collections.Counter((int(w['surah']),int(w['ayah'])) for w in W)
words={}; bas={}
for a in A:
    k=(a['s'],a['a']); out=[]; pre=''
    for t in a['t'].split(' '):
        if letter.search(t): out.append(pre+t); pre=''
        elif out and t!='\u06DE': out[-1]+=' '+t
        else: pre+=t+' '
    if k==(37,130): out[-2:]=[' '.join(out[-2:])]  # one word in QUL
    assert not pre and len(out)==per[k]-1 and ' '.join(out)==a['t'],k
    words[k]=out+['\u06DD'+''.join(chr(0x660+int(c)) for c in str(a['a']))]
    if 'b' in a: bas[a['s']]=a['b']
flat=[]; keys=[]
for k in words: flat+=words[k]; keys+=[k]*len(words[k])
assert len(flat)==len(W)==83668
assert keys==[(int(w['surah']),int(w['ayah'])) for w in W]
pages=[[] for _ in range(604)]; nxt=1; sura=0
for p,l,t,c,f,z,s in sqlite3.connect('tools/source/qpc-v1-15-lines.db').execute('select * from pages order by page_number,line_number'):
    if t=='surah_name': sura=int(s); text='سورة '+M['suras'][sura-1]['n']
    elif t=='ayah': assert f==nxt,(p,l); nxt=z+1; text=' '.join(flat[f-1:z])
    else: assert t=='basmallah',t; text=bas.get(sura) or A[0]['t']
    pages[p-1].append({"k":t,"c":c,"t":text,**({"w":list(keys[f-1])} if t=='ayah' else {})})
assert nxt==83669
diff=[i+1 for i,pg in enumerate(pages) if next(x['w'] for x in pg if 'w' in x)!=M['pages'][i]]
json.dump(pages,open('data/assets/quran/pages.json','w'),ensure_ascii=False,separators=(',',':'))
print('pages ok; start differs from Tanzil on',len(diff),diff[:10])
