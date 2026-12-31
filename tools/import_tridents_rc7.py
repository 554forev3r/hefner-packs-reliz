"""Import the user-supplied trident packs; no external assets or code are fetched.
CEM-only packs get a static Java 1.21.11 item model, retaining CEM for projectiles.
Run once on RC6 sources: python tools/import_tridents_rc7.py <archives-directory>
"""
from pathlib import Path
from zipfile import ZipFile
from PIL import Image, ImageDraw
import io, json, math, sys, numpy as np

ROOT=Path(__file__).resolve().parents[1]/'src/main/resources'
VAR=ROOT/'variants/27'
CARDS=ROOT/'assets/texturemenu/textures/gui/skins'
MASK=ROOT/'color-masks/27'
PICKS=[
('hornets tride- I mean Needle.zip','Hornet Needle','needle'),
('Crimson_Trident.zip','Crimson Lance','crimson'),
('Trident Revamp.zip','Trident Revamp','revamp'),
('Christmas_Sugarcane_Trident_v0.2.zip','Christmas Cane','cane'),
('Heavenly_Trident.zip','Heavenly Partisan','heavenly'),
('Torrezx-Brezee_trident.zip','Breeze Trident','breeze'),
('Ocean-Trident.zip','Ocean Polar','ocean'),
('Phantomguard_Trident.zip','Phantomguard','phantomguard'),
('Harpoon Over Trident.zip','Harpoon','harpoon'),
('evaspear-1-6.zip','Eva Spear','eva')]
FACES=('down','up','north','south','west','east')
RED=(255,0,0);GREEN=(0,255,0);BLUE=(0,0,255)

def jread(z,name):return json.loads(z.read(name).decode('utf-8-sig'))
def jb(j):return (json.dumps(j,ensure_ascii=False,separators=(',',':'))+'\n').encode()
def img(data):return Image.open(io.BytesIO(data)).convert('RGBA')
def png(i):b=io.BytesIO();i.save(b,format='PNG');return b.getvalue()
def rmatrix(angles):
    x,y,z=np.radians(angles);cx,sx=np.cos(x),np.sin(x);cy,sy=np.cos(y),np.sin(y);cz,sz=np.cos(z),np.sin(z)
    return np.array([[cz,-sz,0],[sz,cz,0],[0,0,1]])@np.array([[cy,0,sy],[0,1,0],[-sy,0,cy]])@np.array([[1,0,0],[0,cx,-sx],[0,sx,cx]])
def euler(r):
    sy=float(np.clip(-r[2,0],-1,1));y=math.asin(sy)
    if abs(math.cos(y))>1e-7:x=math.atan2(r[2,1],r[2,2]);z=math.atan2(r[1,0],r[0,0])
    else:x=0;z=math.atan2(-r[0,1],r[1,1])
    return np.degrees([x,y,z])

def rounded(a):return [round(float(x),5) for x in a]
def uv_faces(box,texsize,mirror=''):
    if 'textureOffset' in box:
        u,v=box['textureOffset'];_,_,_,w,h,d=box['coordinates']
        uvs={'down':[u+d+w,v,u+d+2*w,v+d],
             'up':[u+d,v,u+d+w,v+d],
             'north':[u+d,v+d,u+d+w,v+d+h],
             'south':[u+2*d+w,v+d,u+2*d+2*w,v+d+h],
             'west':[u,v+d,u+d,v+d+h],
             'east':[u+d+w,v+d,u+2*d+w,v+d+h]}
    else:uvs={face:box['uv'+face.title()] for face in FACES if 'uv'+face.title() in box}
    result={}
    for face,vals in uvs.items():
        a,b,c,d=vals
        if 'u' in mirror:a,c=c,a
        if 'v' in mirror:b,d=d,b
        if abs(a-c)<1e-7 or abs(b-d)<1e-7:continue
        result[face]={'uv':rounded([a*16/texsize[0],b*16/texsize[1],c*16/texsize[0],d*16/texsize[1]]),'texture':'#0'}
    return result

def convert_cem(j,texture):
    # These six packs export from Blockbench with the same 'xy' convention.
    # Work in author Y-up coordinates. Flatten nested cuboids into independent
    # rotated elements. Java 1.21.11 supports x/y/z element rotations.
    boxes=[]
    def walk(node,p,R,mirror):
        if node.get('invertAxis','') not in ('xy',''):raise ValueError('Unexpected CEM coordinate convention')
        pos=p+R@np.array(node.get('translate',[0,0,0]),dtype=float)
        rot=R@rmatrix(node.get('rotate',[0,0,0]))
        mirror=node.get('mirrorTexture',mirror)
        for b in node.get('boxes',[]):
            low=np.array(b['coordinates'][:3],dtype=float);size=np.array(b['coordinates'][3:],dtype=float)
            if np.any(size<0):raise ValueError('Negative box size')
            center=pos+rot@(low+size/2)
            uv=uv_faces(b,j['textureSize'],mirror)
            if uv:boxes.append((center,size,rot,uv))
        for child in node.get('submodels',[]):walk(child,pos,rot,mirror)
    for part in j['models']:walk(part,np.zeros(3),np.eye(3) if part.get('invertAxis')=='xy' else np.diag([-1,-1,1]),'')
    corners=np.concatenate([np.array([center+rot@(size/2*np.array([i,k,l])) for i in [-1,1] for k in [-1,1] for l in [-1,1]]) for center,size,rot,_ in boxes])
    lo=corners.min(axis=0);hi=corners.max(axis=0);pivot=(lo+hi)/2
    # Models are normalized around the display centre, not the original entity pivot.
    factor=23/max(hi-lo)
    elements=[]
    for center,size,rot,uv in boxes:
        pos=(center-pivot)*factor+8
        # Thin planes are retained; Minecraft accepts zero-thickness elements.
        size=size*factor
        e={'from':rounded(pos-size/2),'to':rounded(pos+size/2),'faces':uv}
        if not np.allclose(rot,np.eye(3),atol=1e-5):
            x,y,z=euler(rot);e['rotation']={'origin':rounded(pos),'x':round(float(x),5),'y':round(float(y),5),'z':round(float(z),5)}
        assert all(-16<=x<=32 for x in e['from']+e['to'])
        elements.append(e)
    display={
      'firstperson_righthand':{'rotation':[0,-90,25],'translation':[1.5,1.5,1],'scale':[.95,.95,.95]},
      'firstperson_lefthand':{'rotation':[0,90,-25],'translation':[1.5,1.5,1],'scale':[.95,.95,.95]},
      'thirdperson_righthand':{'rotation':[0,90,0],'translation':[0,3,0],'scale':[1,1,1]},
      'thirdperson_lefthand':{'rotation':[0,-90,0],'translation':[0,3,0],'scale':[1,1,1]},
      'gui':{'rotation':[0,0,-40],'scale':[.6,.6,.6]},
      'ground':{'rotation':[0,0,-35],'translation':[0,3,0],'scale':[.45,.45,.45]},
      'fixed':{'rotation':[0,0,-40],'scale':[.7,.7,.7]}}
    return {'textures':{'0':texture,'particle':texture},'elements':elements,'gui_light':'front','display':display}

def refpath(ref):
    ns,path=ref.split(':',1) if ':' in ref else ('minecraft',ref)
    return f'assets/{ns}/textures/{path}.png'
def texname(model,key):
    ref=model['textures'][key]
    while ref.startswith('#'):ref=model['textures'][ref[1:]]
    return refpath(ref)

def region_color(y,relative):
    return RED if relative>.45 else GREEN

def model_masks(model,images):
    """Mark real UV rectangles by their position along the model. Shared UVs vote
    for one region; very dark texels become shadows. This is approximate, not
    an artist-provided semantic mask."""
    es=model['elements'];lo=min(e['from'][1] for e in es);hi=max(e['to'][1] for e in es)
    votes={p:np.zeros((im.height if im.height<=im.width or im.height%im.width else im.width,im.width,2),dtype=np.float32) for p,im in images.items()}
    for e in es:
        for face in e['faces'].values():
            key=face.get('texture','#0');p=texname(model,key[1:]);v=votes.get(p)
            if v is None:continue
            h,w,_=v.shape
            a,b,c,d=face.get('uv',[0,0,16,16])
            x1=max(0,math.floor(min(a,c)*w/16));x2=min(w,math.ceil(max(a,c)*w/16))
            y1=max(0,math.floor(min(b,d)*h/16));y2=min(h,math.ceil(max(b,d)*h/16))
            # Long shaft cubes should be grip even if extending into the head.
            height=e['to'][1]-e['from'][1];r=((e['from'][1]+e['to'][1])/2-lo)/max(.001,hi-lo)
            part=1 if height>(hi-lo)*.40 or r<.45 else 0
            v[y1:y2,x1:x2,part]+=1
    out={}
    for p,im in images.items():
        v=votes[p];h,w,_=v.shape;arr=np.array(im)[:h]
        mask=np.zeros((h,w,3),dtype=np.uint8)
        mask[:,:,0]=np.where(v[:,:,0]>=v[:,:,1],255,0)
        mask[:,:,1]=np.where(v[:,:,1]>v[:,:,0],255,0)
        dark=np.max(arr[:,:,:3],axis=2)<70;mask[dark]=BLUE
        out[p]=Image.fromarray(mask)
    return out

def icon_mask(source):
    a=np.array(source.convert('RGBA'));h,w=a.shape[:2]
    ys,xs=np.indices((h,w));progress=(xs/max(1,w-1)+1-ys/max(1,h-1))/2
    result=np.zeros((h,w,3),dtype=np.uint8);result[progress>=.54]=RED;result[progress<.54]=GREEN
    result[np.max(a[:,:,:3],axis=2)<70]=BLUE
    return Image.fromarray(result)

def square(im,size=32):
    im=im.convert('RGBA');im.thumbnail((size,size),Image.Resampling.NEAREST)
    # Upscale tiny sprites to the same 32x32 coordinate system, retaining pixels.
    if max(im.size)<size:
        scale=size/max(im.size);im=im.resize((max(1,round(im.width*scale)),max(1,round(im.height*scale))),Image.Resampling.NEAREST)
    dest=Image.new('RGBA',(size,size));dest.alpha_composite(im,((size-im.width)//2,(size-im.height)//2));return dest

def render_model(model,images,masks):
    """Orthographic textured cube projection, using the provided model geometry.
    The same per-pixel region mask is projected alongside the visible texels."""
    # Long vertical weapon tilted from bottom-left to top-right. Rotate a little
    # about Y to show its thickness, then diagonally in the preview.
    view=rmatrix([8,18,-36]);polys=[]
    for e in model['elements']:
        a=np.array(e['from']);b=np.array(e['to']);x,y,z=a;X,Y,Z=b
        faceverts={
          'north':[(X,Y,z),(x,Y,z),(x,y,z),(X,y,z)],
          'south':[(x,Y,Z),(X,Y,Z),(X,y,Z),(x,y,Z)],
          'west':[(x,Y,z),(x,Y,Z),(x,y,Z),(x,y,z)],
          'east':[(X,Y,Z),(X,Y,z),(X,y,z),(X,y,Z)],
          'up':[(x,Y,z),(X,Y,z),(X,Y,Z),(x,Y,Z)],
          'down':[(x,y,Z),(X,y,Z),(X,y,z),(x,y,z)]}
        rot=e.get('rotation');R=np.eye(3);pivot=np.zeros(3)
        if rot:
            ang=[rot.get(k,0) for k in 'xyz']
            if 'axis' in rot:ang['xyz'.index(rot['axis'])]=rot.get('angle',0)
            R=rmatrix(ang);pivot=np.array(rot.get('origin',[8,8,8]))
        for face,props in e['faces'].items():
            if face not in faceverts:continue
            pts=(view@((R@(np.array(faceverts[face])-pivot).T).T+pivot).T).T
            p=texname(model,props['texture'][1:])
            if p not in images:continue
            uv=props.get('uv',[0,0,16,16]);u,v,U,V=uv;uvs=np.array([[u,v],[U,v],[U,V],[u,V]],dtype=float)
            if props.get('rotation',0):uvs=np.roll(uvs,props['rotation']//90,axis=0)
            polys.append((pts,p,uvs))
    pts=np.concatenate([p[0] for p in polys]);lo=pts[:,:2].min(0);hi=pts[:,:2].max(0)
    # Draw 128px then sample to 32, the existing UI texture size.
    N=128;factor=(N-12)/max(hi-lo);center=(lo+hi)/2
    rgba=np.zeros((N,N,4),dtype=np.uint8);role=np.zeros((N,N,3),dtype=np.uint8);depth=np.full((N,N),-np.inf)
    tex={p:np.array(im) for p,im in images.items()};ms={p:np.array(i) for p,i in masks.items()}
    for pts,p,uvs in polys:
        xy=(pts[:,:2]-center)*factor;xy[:,0]+=N/2;xy[:,1]=N/2-xy[:,1]
        uvh,uvw=ms[p].shape[:2];texel=tex[p]
        for ids in [(0,1,2),(0,2,3)]:
            tri=xy[list(ids)];uv=uvs[list(ids)];zz=pts[list(ids),2]
            mat=np.stack([tri[1]-tri[0],tri[2]-tri[0]],axis=1);det=np.linalg.det(mat)
            if abs(det)<1e-7:continue
            x0=max(0,int(np.floor(tri[:,0].min())));x1=min(N-1,int(np.ceil(tri[:,0].max())))
            y0=max(0,int(np.floor(tri[:,1].min())));y1=min(N-1,int(np.ceil(tri[:,1].max())))
            if x1<x0 or y1<y0:continue
            YY,XX=np.mgrid[y0:y1+1,x0:x1+1]
            coords=np.stack([XX+.5-tri[0,0],YY+.5-tri[0,1]],axis=-1)@np.linalg.inv(mat).T
            a,b=coords[:,:,0],coords[:,:,1];inside=(a>=-1e-5)&(b>=-1e-5)&(a+b<=1.00001)
            Z=zz[0]+a*(zz[1]-zz[0])+b*(zz[2]-zz[0]);U=uv[0,0]+a*(uv[1,0]-uv[0,0])+b*(uv[2,0]-uv[0,0]);V=uv[0,1]+a*(uv[1,1]-uv[0,1])+b*(uv[2,1]-uv[0,1])
            X=np.clip(np.floor(U*uvw/16).astype(int),0,uvw-1);Y=np.clip(np.floor(V*uvh/16).astype(int),0,uvh-1)
            pixels=texel[Y,X];dep=depth[y0:y1+1,x0:x1+1]
            visible=inside&(pixels[:,:,3]>0)&(Z>=dep)
            rgba[y0:y1+1,x0:x1+1][visible]=pixels[visible]
            role[y0:y1+1,x0:x1+1][visible]=ms[p][Y,X][visible]
            dep[visible]=Z[visible]
    card=Image.fromarray(rgba).resize((32,32),Image.Resampling.NEAREST)
    cardmask=Image.fromarray(role).resize((32,32),Image.Resampling.NEAREST)
    return card,cardmask

def import_pack(archive,name,key,index):
    with ZipFile(archive) as z:
        files={};masks={};cem_path='assets/minecraft/optifine/cem/trident.jem';cem=jread(z,cem_path)
        source=cem['texture'];source=source if source.endswith('.png') else source+'.png'
        ctex='assets/minecraft/'+source if source.startswith('textures/') else 'assets/minecraft/optifine/cem/'+source
        atlas=img(z.read(ctex))
        # Keep any CEM atlas separate from vanilla entity/trident.png so the
        # thrown vanilla trident does not receive an incompatible custom UV.
        cem_dest=f'assets/minecraft/optifine/cem/hefner_{key}.png'
        cem['texture']=f'hefner_{key}.png'
        files[cem_path]=jb(cem);files[cem_dest]=z.read(ctex)
        if ctex+'.mcmeta' in z.namelist():files[cem_dest+'.mcmeta']=z.read(ctex+'.mcmeta')
        emissive=ctex[:-4]+'_e.png'
        if emissive in z.namelist():files[cem_dest[:-4]+'_e.png']=z.read(emissive)
        # Preserve original emissive suffix config, which ETF understands.
        if 'assets/minecraft/optifine/emissive.properties' in z.namelist():files['assets/minecraft/optifine/emissive.properties']=z.read('assets/minecraft/optifine/emissive.properties')
        itemmodel='assets/minecraft/models/item/trident.json'
        icon='assets/minecraft/textures/item/trident.png'
        converted=itemmodel not in z.namelist() and key!='ocean'
        if key=='ocean':
            for n in z.namelist():
                if not z.getinfo(n).is_dir() and (n.startswith('assets/soulsword/') or n.startswith('assets/minecraft/punchy/')):files[n]=z.read(n)
            files['assets/minecraft/items/trident.json']=z.read('assets/minecraft/items/trident.json')
            model=jread(z,'assets/soulsword/models/item/ocean-polar-soul-sword.json')
        elif not converted:
            model=jread(z,itemmodel);files[itemmodel]=jb(model)
            files['assets/minecraft/items/trident.json']=jb({'model':{'type':'minecraft:model','model':'minecraft:item/trident'}})
            for k in model['textures']:
                p=texname(model,k);files[p]=z.read(p)
                ep=p[:-4]+'_e.png'
                if ep in z.namelist():files[ep]=z.read(ep)
        else:
            # Reuse all original cuboids and UVs, flattening their hierarchy.
            atlas_id=f'texturemenu:item/tridents/{key}_atlas';atlas_path=refpath(atlas_id)
            files[atlas_path]=z.read(ctex)
            if emissive in z.namelist():files[atlas_path[:-4]+'_e.png']=z.read(emissive)
            if ctex+'.mcmeta' in z.namelist():files[atlas_path+'.mcmeta']=z.read(ctex+'.mcmeta')
            model=convert_cem(cem,atlas_id)
            model_id=f'texturemenu:item/tridents/{key}'
            files[f'assets/texturemenu/models/item/tridents/{key}.json']=jb(model)
            files[icon]=z.read(icon)
            if icon[:-4]+'_e.png' in z.namelist():files[icon[:-4]+'_e.png']=z.read(icon[:-4]+'_e.png')
            icon_id=f'texturemenu:item/tridents/{key}_icon'
            files[f'assets/texturemenu/models/item/tridents/{key}_icon.json']=jb({'parent':'minecraft:item/generated','textures':{'layer0':'minecraft:item/trident'}})
            files['assets/minecraft/items/trident.json']=jb({'model':{'type':'minecraft:select','property':'minecraft:display_context','cases':[{'when':'gui','model':{'type':'minecraft:model','model':icon_id}}],'fallback':{'type':'minecraft:model','model':model_id}}})
        textures={texname(model,k) for k in model['textures']}
        images={p:img(files[p]) for p in textures}
        mm=model_masks(model,images);masks.update(mm)
        # CEM and Java atlases are identical for most packs. Match the exact
        # decoded PNG where possible. Ocean's generated CEM atlas is separate.
        for p,im in images.items():
            if im.size==atlas.size and im.tobytes()==atlas.tobytes():
                masks[cem_dest]=mm[p];break
        else:
            # Convert CEM UV mapping for the separate atlas; texture is static
            # (a wide atlas, not the 24-frame Java item animation).
            if key=='ocean':
                # Separate wide CEM atlas: project its original box UVs into
                # an independent head/shaft/shadow mask.
                masks[cem_dest]=model_masks(convert_cem(cem,'minecraft:optifine/cem/hefner_ocean'),{'assets/minecraft/textures/optifine/cem/hefner_ocean.png':atlas})['assets/minecraft/textures/optifine/cem/hefner_ocean.png']
            else:masks[cem_dest]=icon_mask(atlas)
        if converted:
            card=square(img(files[icon]))
            card_mask=icon_mask(card)
            masks[icon]=icon_mask(img(files[icon]))
        else:card,card_mask=render_model(model,images,mm)
        if card.getbbox() is None:raise ValueError(f'Empty preview {key}')
        # Keep the visible icon and projected model masks separate; emissive
        # layers inherit the corresponding source mask.
        for p in list(files):
            if p.endswith('_e.png'):
                primary=p[:-6]+'.png'
                if primary in masks:masks[p]=masks[primary]
            if p.endswith('.png') and p not in masks:masks[p]=icon_mask(img(files[p]))
        # Preserve the Eva riptide effect textures only (not its sound overrides).
        if key=='eva':
            for n in ['assets/minecraft/textures/entity/trident_riptide.png','assets/minecraft/textures/entity/trident_riptide_e.png']:
                files[n]=z.read(n);masks[n]=icon_mask(img(files[n]))
        dest=VAR/str(index)
        for path,data in files.items():
            p=dest/path;p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(data)
        (VAR/f'{index}.txt').write_text('\n'.join(sorted(files))+'\n',encoding='utf-8')
        CARDS.mkdir(parents=True,exist_ok=True);card.save(CARDS/f'27_{index}.png')
        MASK.mkdir(parents=True,exist_ok=True);card_mask.save(MASK/f'{index}.png')
        for p,ma in masks.items():
            d=MASK/str(index)/p;d.parent.mkdir(parents=True,exist_ok=True);ma.save(d)
        print(index,name,'baked CEM' if converted else 'existing Java model',len(model['elements']),'elements',len(files),'assets')
        return {'id':index,'name':name,'source':archive.name,'converted_cem':converted,'elements':len(model['elements']),'item_model':True,'thrown_requires_emf':True}

def main(directory):
    index=ROOT/'variants/index.txt';lines=index.read_text(encoding='utf-8').splitlines()
    assert sum(line.startswith('27|') for line in lines)==4,'Run on RC6 only'
    records=[]
    for i,(filename,name,key) in enumerate(PICKS,4):
        records.append(import_pack(directory/filename,name,key,i));lines.append(f'27|{i}|{name}')
    index.write_text('\n'.join(lines)+'\n',encoding='utf-8')
    docs=ROOT.parents[2]/'docs';(docs/'tridents-rc7.json').write_text(json.dumps(records,ensure_ascii=False,indent=2)+'\n')
    with ZipFile(directory/'Ocean-Trident.zip') as z:(docs/'Ocean-Trident-CREDITS.txt').write_bytes(z.read('CREDITS.txt'))
if __name__=='__main__':main(Path(sys.argv[1]))
