"""Original Valier 32px artwork: native raster primitives, never an upscale.

Run this script with Python and Pillow. No source images or model outputs are
read. palette.json contains our own palette and face descriptions; label_font.py
contains our own preview-label glyphs. All face geometry is drawn here at 32px.
"""
from pathlib import Path
import hashlib
import json
import sys
from zipfile import ZipFile, ZIP_DEFLATED
from PIL import Image, ImageDraw

sys.dont_write_bytecode=True
from label_font import text

ROOT=Path(__file__).resolve().parent
THEMES=json.loads((ROOT/'palette.json').read_text(encoding='utf8'))
N=32
S=2
GREYS=[36,48,60,76,92,108]
NAMES=['barrel_front','barrel_side','barrel_top','controller_front','controller_side','controller_top']
TINT={'ARCANE':(1.30,1.04,.77),'SCI-FI':(1.,1.13,1.20),
      'WOODEN':(1.45,1.10,.70),'STEAMPUNK':(1.65,1.27,.77)}

def rgba(c):
    if isinstance(c,str): return tuple(bytes.fromhex(c[1:]))+(255,)
    if isinstance(c,int): return (c,c,c,255)
    return c
def new(): return Image.new('RGBA',(N,N),(0,0,0,0))
def rect(im,b,c): ImageDraw.Draw(im).rectangle(b,fill=rgba(c))
def line(im,points,c,width=1): ImageDraw.Draw(im).line(points,fill=rgba(c),width=width)
def poly(im,points,c): ImageDraw.Draw(im).polygon(points,fill=rgba(c))
def dot(im,x,y,c): im.putpixel((x,y),rgba(c))
def U(v): return round(v*S)
def box(im,b,c):
    # Nominal block-space coordinates are half-open, allowing native half-texel
    # details at 32px. Only integer pixels reach the rasterizer.
    x0,y0,x1,y1=b
    rect(im,(U(x0),U(y0),U(x1)-1,U(y1)-1),c)
def path(im,points,c,width=1): line(im,[(U(x),U(y)) for x,y in points],c,width)
def polygon(im,points,c): poly(im,[(U(x),U(y)) for x,y in points],c)
def frame_pixel(x,y): return x<4 or x>=28 or y<4 or y>=28

def frame(theme,face):
    im=new()
    # Native 1px bevels and narrow inset joints, not doubled 16px pixels.
    for y in range(N):
        for x in range(N):
            if not frame_pixel(x,y): continue
            if y<4: v=[48,76,92,76][y]
            elif x<4: v=[48,60,92,76][x]
            elif y>=28: v=[60,48,48,36][y-28]
            else: v=[60,48,48,36][x-28]
            dot(im,x,y,v)
    # Shoulder cuts and four slotted tier-coloured joint plates.
    for x0,y0 in [(1,1),(28,1),(1,28),(28,28)]:
        rect(im,(x0,y0,x0+2,y0+2),60 if y0<4 else 48)
        dot(im,x0,y0,108 if x0<4 and y0<4 else 76)
        dot(im,x0+1,y0+1,36)
    if face=='top':
        for x in (9,23):
            line(im,[(x,1),(x,3)],60)
    return im

def interior(p):
    im=new(); rect(im,(4,4,27,27),p['ink']); return im

def bolt(im,cx,cy,p,brass=True):
    # Four-pixel square fasteners have separate glint and screwdriver slot.
    x,y=U(cx),U(cy)
    rect(im,(x-1,y-1,x+1,y+1),p['metal' if brass else 'wood'])
    dot(im,x-1,y-1,p['shine'])
    line(im,[(x,y),(x+1,y)],p['ink'])
    dot(im,x+1,y+1,p['edge'])

def barrel_front(theme,p):
    im=interior(p)
    # Exact scaled overlay: x=6..25,y=4..21; calm and free of bright detail.
    rect(im,(6,4,25,21),p['base'])
    line(im,[(6,4),(25,4)],p['shade'])
    line(im,[(6,5),(6,20)],p['shade'])
    line(im,[(7,21),(24,21)],p['grain'])
    dot(im,25,21,p['shade'])
    rect(im,(4,4,5,21),p['wood'])
    rect(im,(26,4,27,21),p['edge'])
    # One-native-pixel inner-post bevels and short grain cuts stay outside overlay.
    line(im,[(4,5),(4,20)],p['metal'])
    line(im,[(27,5),(27,20)],p['ink'])
    for y0,y1 in [(9,11),(16,18)]: line(im,[(5,y0),(5,y1)],p['edge'])
    for x,y in [(4,6),(26,6),(4,19),(26,19)]:
        dot(im,x,y,p['shine' if x==4 else 'metal'])
        dot(im,x+1,y+1,p['ink'])
    if theme=='ARCANE':
        line(im,[(4,13),(5,14),(4,15)],p['rune'])
        dot(im,26,14,p['violet'])
    elif theme=='SCI-FI':
        line(im,[(4,13),(4,15)],p['rune'])
        dot(im,4,13,p['glow']); dot(im,26,15,p['rune'])
    elif theme=='STEAMPUNK':
        line(im,[(5,10),(5,11)],p['rune'])
        dot(im,26,17,p['metal'])
    # Exact scaled text/icon band x=4..27,y=22..27. Uniform, no painted text.
    rect(im,(4,22,27,27),p['strip'])
    return im

def boards(im,p,horizontal=False):
    rect(im,(4,4,27,27),p['wood'])
    if horizontal:
        rect(im,(6,7,25,11),p['wood'])
        rect(im,(6,13,25,19),p['edge'])
        rect(im,(6,21,25,24),p['wood'])
        for y in (12,20): line(im,[(6,y),(25,y)],p['ink'])
        for y in (11,19): line(im,[(7,y),(24,y)],p['metal'])
        # Sparse, intentionally placed grain strokes and staggered lid joints.
        for points,c in [([(8,9),(12,9),(13,10)],'edge'),
                         ([(16,16),(20,16),(21,17)],'wood'),
                         ([(10,23),(15,23)],'edge')]: line(im,points,p[c])
        line(im,[(17,7),(17,10)],p['edge'])
        line(im,[(10,14),(10,18)],p['ink'])
    else:
        rect(im,(6,7,11,24),p['wood'])
        rect(im,(13,7,19,24),p['edge'])
        rect(im,(21,7,25,24),p['wood'])
        for x in (12,20): line(im,[(x,7),(x,24)],p['ink'])
        for x in (11,19): line(im,[(x,8),(x,23)],p['metal'])
        for points,c in [([(8,8),(8,11),(9,12)],'edge'),
                         ([(16,17),(16,21),(17,22)],'wood'),
                         ([(23,9),(23,12)],'edge')]: line(im,points,p[c])
    rect(im,(4,4,27,6),p['edge'])
    line(im,[(4,4),(26,4)],p['metal'])
    line(im,[(5,6),(26,6)],p['ink'])
    rect(im,(4,25,27,27),p['edge'])
    line(im,[(5,25),(26,25)],p['wood'])
    line(im,[(4,27),(27,27)],p['ink'])
    line(im,[(4,7),(4,24)],p['metal'])
    line(im,[(27,7),(27,24)],p['ink'])

def split_v(im,p,theme):
    shade='wood' if theme in ('WOODEN','ARCANE') else 'metal'
    light='metal' if theme in ('WOODEN','ARCANE') else 'shine'
    polygon(im,[(3.2,4.6),(4.3,4.6),(7.7,8.9),(7.7,10.5),(7.1,10.1)],p['ink'])
    polygon(im,[(3.5,4.7),(4.2,4.7),(7.5,9.0),(7.5,10.0),(7.1,9.8)],p[shade])
    path(im,[(3.5,4.7),(7.2,9.3)],p[light])
    polygon(im,[(12.8,4.6),(11.7,4.6),(8.3,8.9),(8.3,10.5),(8.9,10.1)],p['ink'])
    polygon(im,[(12.5,4.7),(11.8,4.7),(8.5,9.0),(8.5,10.0),(8.9,9.8)],p[shade])
    path(im,[(12.4,4.7),(8.8,9.3)],p[light])
    # Small joinery cuts break up the struts at native 32px precision.
    path(im,[(4.3,5.7),(4.8,5.7)],p['edge'])
    path(im,[(11.3,5.7),(11.8,5.7)],p['edge'])
    if theme=='ARCANE':
        path(im,[(7,11),(7.5,11.5),(8,11),(8.5,11.5)],p['rune'])
        dot(im,15,22,p['violet'])
    elif theme=='SCI-FI':
        rect(im,(14,22,17,23),p['ink'])
        line(im,[(14,22),(16,22)],p['rune'])
        dot(im,14,22,p['glow'])
    elif theme=='STEAMPUNK':
        path(im,[(4.5,10),(4.5,11.5),(6.5,11.5)],p['rune'],2)
        path(im,[(4.5,10),(4.5,11)],p['shine'])
        line(im,[(8,22),(10,22)],p['metal'])
    else:
        # Small engraved maker chevron; it is not a painted brand logo.
        path(im,[(7,11),(7.5,11.5),(8,11)],p['metal'])

def barrel_side(theme,p):
    im=interior(p); boards(im,p); split_v(im,p,theme)
    for x,y in [(3,3),(12,3),(3,12),(12,12)]: bolt(im,x,y,p)
    return im

def barrel_top(theme,p):
    im=interior(p); boards(im,p,True)
    for x,y in [(3,2.5),(12,2.5),(3,12.5),(12,12.5)]: bolt(im,x,y,p)
    if theme=='ARCANE':
        path(im,[(10,8),(10.5,8.5),(11,8),(11.5,8.5)],p['rune'])
        dot(im,21,18,p['violet'])
    elif theme=='SCI-FI':
        rect(im,(20,15,24,18),p['ink'])
        line(im,[(21,16),(23,16)],p['rune'])
        dot(im,21,16,p['glow'])
    elif theme=='STEAMPUNK':
        path(im,[(10,8),(10,9),(11.5,9)],p['rune'],2)
        dot(im,20,16,p['shine'])
    else:
        path(im,[(10,8),(10.5,8.5),(11,8)],p['metal'])
    return im

def controller_frame(theme,p,face):
    im=frame(theme,face)
    mapping={36:'ink',48:'edge',60:'edge',76:'wood',92:'metal',108:'shine'}
    for y in range(N):
        for x in range(N):
            r,_,_,a=im.getpixel((x,y))
            if a: dot(im,x,y,p[mapping[r]])
    return im

def mini_barrel(im,p,x,y):
    x,y=U(x),U(y)
    rect(im,(x,y,x+7,y+7),p['wood'])
    line(im,[(x,y),(x+7,y)],p['metal'])
    line(im,[(x+7,y+1),(x+7,y+7)],p['ink'])
    rect(im,(x+2,y+2,x+5,y+5),p['base'])
    line(im,[(x+2,y+2),(x+5,y+2)],p['shade'])
    line(im,[(x+2,y+6),(x+5,y+6)],p['strip'])
    dot(im,x+1,y+1,p['shine']); dot(im,x+6,y+6,p['ink'])

def gauge(im,p,cx=15,cy=15):
    d=ImageDraw.Draw(im)
    d.ellipse((cx-4,cy-4,cx+4,cy+4),fill=rgba(p['ink']))
    d.ellipse((cx-3,cy-3,cx+3,cy+3),fill=rgba(p['metal']))
    d.ellipse((cx-2,cy-2,cx+2,cy+2),fill=rgba(p['base']))
    for dx,dy in [(-2,0),(0,-2),(2,0)]: dot(im,cx+dx,cy+dy,p['ink'])
    line(im,[(cx-1,cy+1),(cx+1,cy-1)],p['glow'])
    dot(im,cx-2,cy-2,p['shine'])

def controller_feature(im,p,theme):
    rect(im,(12,12,19,19),p['ink'])
    if theme=='ARCANE':
        poly(im,[(15,11),(18,15),(16,20),(13,17)],p['rune'])
        poly(im,[(15,12),(16,15),(15,18),(14,16)],p['glow'])
        poly(im,[(16,15),(18,15),(16,19)],p['violet'])
        dot(im,15,13,p['shine'])
    elif theme=='SCI-FI':
        rect(im,(13,13,18,17),p['rune'])
        line(im,[(13,13),(17,13)],p['glow'])
        line(im,[(14,15),(16,15)],p['base'])
        for x in (13,16,19): dot(im,x,19,p['rune'])
    elif theme=='STEAMPUNK': gauge(im,p)
    else:
        rect(im,(14,12,17,18),p['metal'])
        rect(im,(14,13,16,16),p['glow'])
        line(im,[(13,12),(18,12)],p['shine'])
        line(im,[(13,19),(18,19)],p['edge'])
        dot(im,17,17,p['ink'])

def controller_front(theme,p):
    im=interior(p); rect(im,(4,4,27,27),p['edge'])
    for points in [[(4,6),(4,7.5),(6,7.5)],[(11,6),(11,7.5),(9,7.5)],
                   [(4,10),(4,8.5),(6,8.5)],[(11,10),(11,8.5),(9,8.5)]]:
        path(im,points,p['rune' if theme!='WOODEN' else 'metal'])
    for x,y in [(2,2),(10,2),(2,10),(10,10)]: mini_barrel(im,p,x,y)
    controller_feature(im,p,theme)
    return Image.alpha_composite(im,controller_frame(theme,p,'front'))

def controller_side(theme,p):
    im=barrel_side(theme,p)
    if theme=='STEAMPUNK': gauge(im,p,15,14)
    elif theme=='WOODEN':
        rect(im,(14,12,17,15),p['ink']); rect(im,(14,12,16,14),p['glow'])
    else:
        path(im,[(7,6),(7,7),(8,7)],p['rune'])
        dot(im,14,12,p['glow'])
    return Image.alpha_composite(im,controller_frame(theme,p,'side'))

def controller_top(theme,p):
    im=barrel_top(theme,p)
    rect(im,(12,12,19,19),p['ink'])
    rect(im,(13,13,18,18),p['metal'])
    line(im,[(13,13),(17,13)],p['shine'])
    rect(im,(15,15,16,16),p['glow'])
    dot(im,18,18,p['edge'])
    if theme=='STEAMPUNK':
        path(im,[(10,8),(11.5,8),(11.5,10.5)],p['rune'],2)
    return Image.alpha_composite(im,controller_frame(theme,p,'top'))

def composite(body,mask,theme=None):
    im=body.copy(); tier=mask.copy()
    for y in range(N):
        for x in range(N):
            v,_,_,a=tier.getpixel((x,y))
            if a:
                c=(v,min(255,v+7),min(255,v+13),255) if theme is None else tuple(round(v*f) for f in TINT[theme])+(255,)
                tier.putpixel((x,y),c)
    return Image.alpha_composite(im,tier)

def tile(im,source,xy,multiplier):
    im.alpha_composite(source.resize((source.width*multiplier,source.height*multiplier),Image.Resampling.NEAREST),xy)

def cube(im,faces,origin,unit=2):
    cx,cy=origin; n=next(iter(faces.values())).width; draw=ImageDraw.Draw(im)
    def point(face,u,v):
        if face=='top': return cx+(u-v)*unit,cy+(u+v)*unit//2
        if face=='front': return cx-n*unit+u*unit,cy+n*unit//2+u*unit//2+v*unit
        return cx+u*unit,cy+n*unit-u*unit//2+v*unit
    for face in ('top','front','side'):
        for y in range(n):
            for x in range(n):
                draw.polygon([point(face,x,y),point(face,x+1,y),point(face,x+1,y+1),point(face,x,y+1)],fill=faces[face].getpixel((x,y)))

def preview(theme,faces):
    im=Image.new('RGBA',(1744,600),rgba('#101720'))
    text(im,(24,20),theme+' / NATIVE 32X32',scale=4)
    text(im,(24,58),'EACH FACE AT 8X / SAMPLE STEEL TIER / NEW PIXEL DETAIL',scale=2)
    for i,name in enumerate(NAMES):
        x=24+288*i
        text(im,(x,90),('B ' if i<3 else 'C ')+name.split('_')[1],scale=2)
        tile(im,faces[name],(x,112),8)
    text(im,(24,396),'BARREL',scale=2)
    text(im,(360,396),'CONTROLLER',scale=2)
    cube(im,{k:faces['barrel_'+k] for k in ('front','side','top')},(130,426),2)
    cube(im,{k:faces['controller_'+k] for k in ('front','side','top')},(470,426),2)
    text(im,(740,396),'TILED FRONT / 2X',scale=2)
    for y in range(2):
        for x in range(4): tile(im,faces['barrel_front'],(740+x*64,426+y*64),2)
    im.save(ROOT/theme/'preview.png')

def overview(all_faces):
    im=Image.new('RGBA',(1536,680),rgba('#0E151E'))
    text(im,(24,22),'VALIER TWEAKS / NATIVE 32X32',scale=4)
    text(im,(24,60),'ORIGINAL PIXELS / 4X FACES / SAMPLE THEME-TINTED TIER RAILS',scale=2)
    for i,(theme,faces) in enumerate(all_faces.items()):
        x=i*384
        rect(im,(x+12,92,x+371,657),'#151F2A')
        text(im,(x+28,110),theme,scale=3)
        for label,name,dx,dy in [('BARREL','barrel_front',28,166),('CONTROLLER','controller_front',208,166),
                                 ('SIDE','barrel_side',28,332),('TOP','barrel_top',208,332)]:
            text(im,(x+dx,dy-20),label,scale=2)
            tile(im,faces[name],(x+dx,dy),4)
        text(im,(x+28,480),'FULL CUBES',scale=2)
        for name,dx in [('barrel',108),('controller',284)]:
            cube(im,{k:faces[name+'_'+k] for k in ('front','side','top')},(x+dx,512),2)
    im.save(ROOT/'overview.png')

def notes(theme,data):
    rows='\n'.join(f'| {name} | `{value}` |' for name,value in data['palette'].items())
    desc='\n'.join(f'- `{name}`: {description}' for name,description in zip(NAMES,data['faces']))
    (ROOT/theme/'NOTES.md').write_text(f'''# {theme} / native 32x32

Nine production PNGs, each exactly **32x32 RGBA**. Same Valier crate construction,
with newly drawn one-pixel bevels, slotted fasteners, finer boards, continuous
split-V braces and detailed controller centres. These are native renders, not
enlarged 16px PNGs. No filtering or anti-aliasing is used on the artwork.

## Palette

| Role | Hex |
|---|---|
{rows}

Frame greys: {', '.join(f'`#{v:02X}{v:02X}{v:02X}`' for v in GREYS)}.
Twelve theme colours plus six neutral frame greys. Controller frames have their
finished theme colours. Preview-only tier tints are in `composite`.

## Faces

{desc}

## Pixel layout

The original 16px layout scales proportionally by two. The four-pixel outer
ring is the frame: x=0..3 or 28..31, or y=0..3 or 28..31. All those pixels are
transparent in each barrel body PNG and opaque neutral greys in its frame PNG.
The remaining body interior is opaque; the frame interior is transparent.

- Barrel item overlay: x=6..25, y=4..21. Only calm base/shade/grain colours.
- Count and lock/void overlay band: x=4..27, y=22..27. Uniform dark strip.
- Controller fronts instead have four independent 8x8 mini-barrels around a
  crystal, lamp or gauge. They intentionally do not use the item/count layout.
- Each source pixel is opaque or fully transparent; no intermediate alpha.

## Exact provenance and reproduction

All pixels are original coordinate placements in [`../make_textures.py`](../make_textures.py).
No image model, prompt, external images, textures, fonts, screenshots, noise
textures or asset packs are read by this generator. The user's earlier images
informed only the broad crate construction. Pixel geometry, joinery, split-V
signature and motifs are newly drawn. `palette.json` contains our theme colours;
`label_font.py` contains our own small preview-label alphabet.

Run `python art-incoming/codex/32x32/make_textures.py` from the workspace, or run
`python make_textures.py` inside an extracted copy of this set. Pillow is required.
All drawing primitives land on the native 32px grid. Native microdetails are
one pixel wide; larger structural dimensions keep the original UV proportions.

`preview.png` presents all six faces side by side at 8x nearest-neighbour with
steel sample frames, cube views and a tiled wall. `../overview.png` compares
the four themes at 4x using sample theme-coloured tiers. Previews intentionally
exceed 32x32. All PNGs, including previews, are RGBA.

See [`../validation.json`](../validation.json) for dimensions, palette/mask checks,
count-strip luminance, PNG hashes and optional native-detail comparison to the
previous 16px set. No game files were installed or modified.
''',encoding='utf8')

def lum(c): return .2126*c[0]+.7152*c[1]+.0722*c[2]

def comparison(all_faces):
    # Optional comparison to our own earlier artwork, never a production input.
    # Both sizes occupy 128 display pixels so extra native detail is visible.
    if not (ROOT.parent/'WOODEN'/'barrel_front_body.png').exists(): return
    im=Image.new('RGBA',(1120,916),rgba('#101720'))
    text(im,(24,22),'VALIER / 16X16 AND NATIVE 32X32',scale=4)
    text(im,(24,64),'SAME DISPLAY SIZE / BARREL FRONT - SIDE - CONTROLLER',scale=2)
    for i,(theme,data) in enumerate(THEMES.items()):
        y=112+i*196
        text(im,(24,y),theme,scale=3)
        for index,label in enumerate(('16X16','32X32')):
            x=240+index*440
            text(im,(x,y),label,scale=2)
            for j,name in enumerate(('barrel_front','barrel_side','controller_front')):
                if index==1: source=all_faces[theme][name]
                elif name.startswith('barrel'):
                    body=Image.open(ROOT.parent/theme/(name+'_body.png'))
                    layer=Image.open(ROOT.parent/theme/(name+'_frame.png')).copy()
                    for py in range(16):
                        for px in range(16):
                            v,_,_,a=layer.getpixel((px,py))
                            if a: layer.putpixel((px,py),tuple(round(v*f) for f in TINT[theme])+(255,))
                    source=Image.alpha_composite(body,layer)
                else: source=Image.open(ROOT.parent/theme/(name+'.png'))
                tile(im,source,(x+j*136,y+26),128//source.width)
    im.save(ROOT.parent/'resolution-comparison.png')

def validate():
    report={'resolution':[32,32],'production_textures':36,'preview_images':5,'themes':{}}
    for theme,data in THEMES.items():
        colors={rgba(v) for v in data['palette'].values()}
        files={}; native=0
        for name in NAMES:
            for suffix in (('_body','_frame') if name.startswith('barrel') else ('',)):
                filename=name+suffix+'.png'; file=ROOT/theme/filename
                im=Image.open(file)
                assert im.size==(32,32) and im.mode=='RGBA',file
                for y in range(32):
                    for x in range(32):
                        r,g,b,a=im.getpixel((x,y)); assert a in (0,255),file
                        if suffix=='_frame':
                            assert bool(a)==(x<4 or x>=28 or y<4 or y>=28),(file,x,y)
                            if a: assert r==g==b and r in GREYS,file
                        elif suffix=='_body':
                            assert bool(a)==(4<=x<=27 and 4<=y<=27),(file,x,y)
                            if a: assert (r,g,b,a) in colors,file
                        else: assert a==255 and (r,g,b,a) in colors,file
                # Optional independent check: every native texture differs from
                # nearest-neighbour enlargement of its matching earlier version.
                old=ROOT.parent/theme/filename
                if old.exists():
                    larger=Image.open(old).resize((32,32),Image.Resampling.NEAREST)
                    assert im.tobytes()!=larger.tobytes(),('unchanged upscale',file)
                    native+=1
                files[filename]=hashlib.sha256(file.read_bytes()).hexdigest()
        im=Image.open(ROOT/theme/'barrel_front_body.png')
        item=[lum(im.getpixel((x,y))) for y in range(4,22) for x in range(6,26)]
        strip=[lum(im.getpixel((x,y))) for y in range(22,28) for x in range(4,28)]
        assert max(strip)<min(item) and max(item)-min(item)<20,theme
        assert len(files)==9,theme
        f=Image.open(ROOT/theme/'barrel_front_frame.png')
        assert lum(f.getpixel((2,12)))>lum(f.getpixel((29,12)))
        assert lum(f.getpixel((12,2)))>lum(f.getpixel((12,29)))
        report['themes'][theme]={'passed':True,'textures':9,'native_detail_comparisons':native,
            'item_luminance_min':round(min(item),3),'item_luminance_max':round(max(item),3),
            'count_luminance_max':round(max(strip),3),'sha256':files}
    pngs=list(ROOT.rglob('*.png')); assert len(pngs)==41,len(pngs)
    for file in pngs:
        with Image.open(file) as im: assert im.mode=='RGBA',file
    (ROOT/'validation.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf8')
    return report

def main():
    all_faces={}
    for theme,data in THEMES.items():
        (ROOT/theme).mkdir(parents=True,exist_ok=True)
        p=data['palette']; steel={}; themed={}
        for face,draw in [('front',barrel_front),('side',barrel_side),('top',barrel_top)]:
            body=draw(theme,p); layer=frame(theme,face)
            body.save(ROOT/theme/f'barrel_{face}_body.png')
            layer.save(ROOT/theme/f'barrel_{face}_frame.png')
            steel['barrel_'+face]=composite(body,layer)
            themed['barrel_'+face]=composite(body,layer,theme)
        for face,draw in [('front',controller_front),('side',controller_side),('top',controller_top)]:
            im=draw(theme,p); im.save(ROOT/theme/f'controller_{face}.png')
            steel['controller_'+face]=im; themed['controller_'+face]=im
        all_faces[theme]=themed
        preview(theme,steel); notes(theme,data)
    overview(all_faces)
    comparison(all_faces)
    report=validate()
    archive=ROOT.parents[1]/'valier-tweaks-barrels-32x32.zip'
    with ZipFile(archive,'w',ZIP_DEFLATED) as z:
        for file in sorted(ROOT.rglob('*')):
            if file.is_file() and file.suffix in ('.py','.png','.md','.json'):
                z.write(file,file.relative_to(ROOT.parent))
    with ZipFile(archive) as z: assert z.testzip() is None
    print(json.dumps({'textures':36,'size':'32x32','themes':4,'all_checks_passed':True,
                      'native_detail_comparisons':sum(v['native_detail_comparisons'] for v in report['themes'].values()),
                      'overview':str(ROOT/'overview.png'),'archive':str(archive)},indent=2))

if __name__=='__main__': main()
