"""Generate original 32x32 Hefner sword textures and exact three-part color masks."""
from pathlib import Path
from PIL import Image, ImageDraw
ROOT=Path(__file__).resolve().parents[1]/"src/main/resources"
VAR=ROOT/"variants"
CARDS=ROOT/"assets/texturemenu/textures/gui/skins"
MASK=ROOT/"color-masks"
# Each silhouette has a distinct blade profile and guard; coordinates run bottom-left to top-right.
SHAPES=[
 ("Vector",[(10,19),(24,4),(30,1),(28,8),(15,23)],[(7,16),(16,25)],3),
 ("Glacier",[(9,19),(18,7),(29,2),(26,12),(14,23)],[(6,17),(17,26)],4),
 ("Orbit",[(10,19),(20,6),(30,4),(26,8),(23,10),(26,12),(15,23)],[(7,16),(17,25)],4),
 ("Warden",[(8,18),(20,4),(30,1),(29,12),(17,24),(12,24)],[(5,16),(17,28)],5),
 ("Spectre",[(10,19),(24,5),(27,0),(28,7),(15,23)],[(9,16),(17,24)],2),
 ("Rift",[(9,19),(17,10),(16,6),(28,1),(26,9),(29,10),(15,24)],[(6,17),(17,27)],4),
 ("Apex",[(10,19),(23,4),(30,3),(28,10),(14,23)],[(8,17),(16,25)],3),
 ("Nova",[(9,18),(19,10),(24,3),(30,1),(29,10),(20,16),(15,24)],[(5,17),(17,27)],5),
 ("Vortex",[(10,19),(17,8),(23,3),(30,4),(26,7),(22,9),(21,13),(15,23)],[(7,15),(18,26)],4),
 ("Titan",[(7,17),(18,6),(26,1),(30,1),(30,6),(26,11),(17,23),(12,24)],[(5,15),(17,27)],5),
]
PALETTES=[
 ("Ash", "#a5aebd","#404251"),("Ice","#48b9ff","#253f74"),("Ruby","#f14a62","#68313a"),
 ("Mint","#36e6bc","#235954"),("Void","#af69ff","#4b2f74"),("Gold","#ffca55","#734a2d"),
 ("Rose","#ff77c4","#573457"),("Jade","#91ed55","#38603a")
]
def rgb(s): return tuple(int(s[i:i+2],16) for i in (1,3,5))
def mul(c,f): return tuple(min(255,round(v*f)) for v in c)
def blend(a,b,t): return tuple(round(x*(1-t)+y*t) for x,y in zip(a,b))
def sprite(shape,palette):
    _, blade, guard, thick=shape
    _, b,h=palette; b,h=rgb(b),rgb(h)
    im=Image.new("RGBA",(32,32)); mask=Image.new("RGB",(32,32))
    d=ImageDraw.Draw(im); m=ImageDraw.Draw(mask)
    # Masks encode blade=red, grip=green, shadow=blue.
    def polygon(points,col,part):
        d.polygon(points,fill=(*col,255)); m.polygon(points,fill=part)
    def line(points,col,part,width):
        d.line(points,fill=(*col,255),width=width); m.line(points,fill=part,width=width)
    def diamond(x,y,r,col,part): polygon([(x,y-r),(x+r,y),(x,y+r),(x-r,y)],col,part)
    R,G,B=(255,0,0),(0,255,0),(0,0,255)
    dark=blend(mul(b,.24),(13,15,24),.4)
    polygon(blade,dark,B)
    # Inset blade pixels by eroding original silhouette; crisp bevel, highlight and groove.
    bm=Image.new("L",(32,32)); ImageDraw.Draw(bm).polygon(blade,fill=255)
    for y in range(1,31):
        for x in range(1,31):
            if not bm.getpixel((x,y)):continue
            if not all(bm.getpixel((x+dx,y+dy)) for dx,dy in [(1,0),(-1,0),(0,1),(0,-1)]):continue
            cross=x+y
            col=blend(b,(250,251,255),.52) if cross<30 else mul(b,.62) if cross>32 else b
            im.putpixel((x,y),(*col,255)); mask.putpixel((x,y),R if cross<=32 else B)
    line([(5,27),(12,20)],dark,B,6)
    line([(5,27),(12,20)],h,G,3)
    for k in (0,3,6):
        x,y=5+k,27-k
        line([(x-1,y-1),(x+1,y+1)],blend(h,b,.35),G,1)
    line(guard,dark,B,thick+2); line(guard,mul(h,1.45),G,thick)
    diamond(12,21,3,dark,B); diamond(12,21,2,b,G)
    diamond(4,28,3,dark,B); diamond(4,28,1,blend(h,b,.65),G)
    return im,mask
def main():
    index=VAR/"index.txt"
    lines=index.read_text(encoding="utf-8").splitlines()
    existing={(int(line.split("|",2)[0]),line.split("|",2)[2]):int(line.split("|",2)[1]) for line in lines}
    # Keep stable IDs even when the catalog is sparse. Only regenerate retained
    # original designs; the full 240-variant collection is intentionally retired.
    items={0:["diamond_sword"],1:["netherite_sword"],8:["iron_sword","golden_sword","stone_sword","wooden_sword"]}
    for s in (0,1,8):
        for a,shape in enumerate(SHAPES):
            for p,palette in enumerate(PALETTES):
                name=f"{shape[0]} {palette[0]}"
                if (s,name) in existing:
                    i=existing[s,name]
                else:
                    continue
                im,mask=sprite(shape,palette)
                dest=VAR/str(s)/str(i); paths=[]
                for item in items[s]:
                    rel=f"assets/minecraft/textures/item/{item}.png"; path=dest/rel
                    path.parent.mkdir(parents=True,exist_ok=True); im.save(path); paths.append(rel)
                (VAR/str(s)/f"{i}.txt").write_text("\n".join(paths)+"\n",encoding="utf-8")
                im.save(CARDS/f"{s}_{i}.png")
                md=MASK/str(s); md.mkdir(parents=True,exist_ok=True); mask.save(md/f"{i}.png")
    index.write_text("\n".join(lines)+"\n",encoding="utf-8")
if __name__=="__main__": main()
