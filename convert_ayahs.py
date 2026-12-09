import json

# Load the new format ayahs
with open('/storage/emulated/0/Android/data/com.androidharness.app/files/workspace/burhan-work/app/src/main/assets/ayahs.json', 'r', encoding='utf-8') as f:
    ayahs_new = json.load(f)

# Load surahs for ayahCount
with open('/storage/emulated/0/Android/data/com.androidharness.app/files/workspace/burhan-work/app/src/main/assets/surahs.json', 'r', encoding='utf-8') as f:
    surahs = json.load(f)

# Load meta for juz data
with open('/storage/emulated/0/Android/data/com.androidharness.app/files/workspace/burhan-work/app/src/main/assets/meta.json', 'r', encoding='utf-8') as f:
    meta = json.load(f)

# Build surah info map
surah_info = {}
for s in surahs:
    surah_info[s['id']] = {
        'name': s['name'],
        'ayahCount': s['ayahCount'],
        'revelationType': s['revelationType']
    }

# Load meta for juz data
with open('/storage/emulated/0/Android/data/com.androidharness.app/files/workspace/burhan-work/app/src/main/assets/meta.json', 'r', encoding='utf-8') as f:
    meta = json.load(f)

# Convert ayahs
converted = []
for a in ayahs_new:
    if 's' in a:
        surah_id = a['s']
        ayah_num = a['a']
        text = a['t']
    else:
        surah_id = a.get('surahId', a.get('s', 1))
        ayah_num = a.get('ayahNumber', a.get('a', 1))
        text = a.get('text', a.get('t', ''))
    
    # Calculate global verse ID
    verse_id = 0
    for s_id in range(1, surah_id):
        verse_id += surah_info[s_id]['ayahCount']
    verse_id += ayah_num
    
    # Find juz from meta
    juz = 1
    for entry in meta['juz']:
        if entry[0] <= verse_id:
            juz = entry[1]
        else:
            break
    
    converted.append({
        'id': surah_id * 10000 + ayah_num,
        'surahId': surah_id,
        'ayahNumber': ayah_num,
        'text': text,
        'normalizedText': text,
        'juz': juz,
        'hizb': 1,
        'sajda': False
    })

# Save converted ayahs
with open('/storage/emulated/0/Android/data/com.androidharness.app/files/workspace/burhan-work/app/src/main/assets/ayahs.json', 'w', encoding='utf-8') as f:
    json.dump(converted, f, ensure_ascii=False, indent=2)

print(f"Converted {len(converted)} verses")
