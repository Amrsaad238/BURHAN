#!/usr/bin/env python3
"""python build_ayahs.py quran-uthmani.xml -> ayahs.json + TANZIL_NOTICE.txt"""
import sys,json,re,hashlib,xml.etree.ElementTree as ET
raw=open(sys.argv[1],'rb').read(); out=[]
for i,s in enumerate(ET.fromstring(raw).findall('sura'),1):
    assert int(s.get('index'))==i
    for j,a in enumerate(s.findall('aya'),1):
        assert int(a.get('index'))==j and a.get('text').strip()
        x={"s":i,"a":j,"t":a.get('text')}
        if a.get('bismillah'): x["b"]=a.get('bismillah')
        out.append(x)
assert i==114 and len(out)==6236
assert [x["s"] for x in out if "b" in x]==[n for n in range(2,115) if n!=9]
d=json.dumps(out,ensure_ascii=False,separators=(',',':')).encode()
open('ayahs.json','wb').write(d)
open('TANZIL_NOTICE.txt','w',encoding='utf-8').write(re.search(r'<!--(.*?)-->',raw.decode('utf-8-sig'),re.S)[1])
print(hashlib.sha256(d).hexdigest())
