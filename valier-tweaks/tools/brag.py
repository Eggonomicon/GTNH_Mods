"""Lists sentences for players that hold our output or speed against another mod's machine: we don't write those.
python -X utf8 -I tools/brag.py"""
import glob, json, os, re
O = r"(GregTech|GT\+\+|Railcraft|EnderIO|Ender IO|Forestry|CropsNH|Botania|Thaumcraft|Witchery|Blood Magic|Blood Arsenal|Tinkerer|\boriginals?\b|AE2|Applied Energistics|Draconic|Galacticraft|Gendustry|GTNH|TecTech|the plain one|a normal|an ordinary|OpenBlocks|usual)"
C = r"(better|faster|\bfast\b|quick|cheaper|as much|\bhalf\b|twice|\btimes\b|tenth|quarter|\bless\b|\bbeats?\b|ahead of|slower|\bmore\b|\d ?%|outdo|a third|clearly|advantage)"


def sentences(t):
    return re.split(r'(?<=[.!?])\s+|\n+|(?<=\|)', t)


def texts():
    for f in glob.glob('src/main/resources/assets/**/*.md', recursive=True):
        yield os.path.basename(f), open(f, encoding='utf8').read()
    for f in glob.glob('quests/*.json'):
        d = json.load(open(f, encoding='utf8'))
        for q in d.get('quests', []) if isinstance(d, dict) else []:
            yield 'Q ' + q['key'], q.get('desc', '')
    for f in ['README.md'] + [f for f in glob.glob('docs/wiki/**/*', recursive=True) if f.endswith(('.md', '.txt', '.json'))]:
        yield f, open(f, encoding='utf8').read()


if __name__ == '__main__':
    for name, t in texts():
        for s in sentences(t):
            if re.search(O, s) and re.search(C, s, re.I):
                print(name + '\t' + s.strip())
