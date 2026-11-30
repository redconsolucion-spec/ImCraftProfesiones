import nbtlib
def load_nbt(path):
    f=nbtlib.load(path); pal=f['palette']
    def st(s):
        n=str(s['Name']); pr=s.get('Properties')
        return n+('['+','.join(f'{k}={v}' for k,v in pr.items())+']' if pr else '')
    names=[st(s) for s in pal]
    blocks={}; bes={}
    for b in f['blocks']:
        p=tuple(int(c) for c in b['pos']); blocks[p]=names[int(b['state'])]
        if 'nbt' in b: bes[p]=b['nbt']
    return dict(size=tuple(map(int,f['size'])), blocks=blocks, bes=bes, ents=list(f.get('entities',[])), raw=f)
