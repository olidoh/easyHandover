import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont
rng=np.random.default_rng(7)
W,H=1200,900
def rauschen(h,w,s,blur=0):
    n=rng.normal(0,s,(h,w)).astype(np.float32)
    if blur:
        im=Image.fromarray(np.clip(n*8+128,0,255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(blur))
        n=(np.asarray(im).astype(np.float32)-128)/8
    return n
def licht(h,w,cx,cy,stark):
    y,x=np.mgrid[0:h,0:w]
    d=np.sqrt(((x-cx)/w)**2+((y-cy)/h)**2)
    return 1-stark*d
def bild(arr): return Image.fromarray(np.clip(arr,0,255).astype(np.uint8))
def vignette(im,s=0.35):
    a=np.asarray(im).astype(np.float32); L=licht(a.shape[0],a.shape[1],a.shape[1]*0.5,a.shape[0]*0.45,s)
    return bild(a*L[...,None])

# 1 Wand mit Dübellöchern neben Fensterrahmen
base=np.array([236,230,218],np.float32)
a=np.ones((H,W,3),np.float32)*base
a+= (rauschen(H,W,1.2,1.5)*6)[...,None] + rng.normal(0,2.2,(H,W,1))
a*=licht(H,W,W*0.8,H*0.2,0.25)[...,None]
im=bild(a); d=ImageDraw.Draw(im)
# Fensterrahmen links
d.rectangle([0,0,250,H],fill=(246,246,244)); d.rectangle([250,0,262,H],fill=(215,213,208))
d.rectangle([0,0,170,H],fill=(170,190,205)); d.rectangle([170,0,190,H],fill=(236,236,233))
im=im.filter(ImageFilter.GaussianBlur(0.6)); d=ImageDraw.Draw(im)
for (x,y,r) in [(560,330,15),(820,355,13),(700,560,16)]:
    for k in range(40):
        ang=rng.uniform(0,6.28); rr=r+rng.uniform(2,14)
        px,py=x+np.cos(ang)*rr,y+np.sin(ang)*rr*0.9
        d.ellipse([px-2,py-2,px+2,py+2],fill=(200,192,178))
    d.ellipse([x-r-6,y-r-5,x+r+6,y+r+5],fill=(214,206,192))
    d.ellipse([x-r,y-r,x+r,y+r],fill=(70,62,55))
    d.ellipse([x-r+4,y-r+5,x+r-2,y+r-1],fill=(40,35,32))
im=vignette(im.filter(ImageFilter.GaussianBlur(0.8)),0.3)
im.save('wand_duebel.jpg',quality=86)

# 2 Fliese mit Riss
a=np.ones((H,W,3),np.float32)*np.array([240,242,240],np.float32)
a+=rng.normal(0,1.8,(H,W,1)); a*=licht(H,W,W*0.3,H*0.1,0.35)[...,None]
im=bild(a); d=ImageDraw.Draw(im)
t=300
for x in range(-40,W,t): d.rectangle([x,0,x+6,H],fill=(185,182,175))
for y in range(-60,H,t): d.rectangle([0,y,W,y+6],fill=(185,182,175))
# Glanzlicht
gl=Image.new('L',(W,H),0); ImageDraw.Draw(gl).ellipse([150,40,700,300],fill=60); gl=gl.filter(ImageFilter.GaussianBlur(80))
im=Image.composite(Image.new('RGB',(W,H),(255,255,255)),im,gl)
d=ImageDraw.Draw(im)
pts=[(270,250)]; x,y=270,250
while x<540:
    x+=rng.uniform(15,35); y+=rng.uniform(-6,22); pts.append((x,y))
d.line(pts,fill=(70,70,72),width=4)
br=[(pts[5][0],pts[5][1])]; bx,by=br[0]
for i in range(6): bx+=rng.uniform(8,20); by+=rng.uniform(10,25); br.append((bx,by))
d.line(br,fill=(95,95,98),width=2)
d.line([(p[0]+2,p[1]+3) for p in pts],fill=(200,200,198),width=2)
# Waschbecken-Kante unten
d.rectangle([0,760,W,H],fill=(250,250,252)); d.rectangle([0,752,W,762],fill=(205,208,212))
im=vignette(im.filter(ImageFilter.GaussianBlur(0.7)),0.3); im.save('fliese_riss.jpg',quality=86)

# 3 Stromzaehler
a=np.ones((H,W,3),np.float32)*np.array([120,124,128],np.float32)
a+=rng.normal(0,2,(H,W,1)); im=bild(a); d=ImageDraw.Draw(im)
d.rounded_rectangle([170,80,1030,840],radius=40,fill=(222,224,222))
d.rounded_rectangle([175,85,1025,835],radius=38,outline=(200,202,200),width=6)
d.rounded_rectangle([290,230,910,400],radius=14,fill=(60,64,58))
d.rounded_rectangle([305,245,895,385],radius=8,fill=(168,184,150))
fo=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSansMono.ttf',104)
fs=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSansMono.ttf',38)
fl=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',40)
fk=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',30)
d.text((330,258),"12345.6",font=fo,fill=(30,36,28)); d.text((790,330),"kWh",font=fs,fill=(30,36,28))
d.text((290,130),"1.8.0",font=fs,fill=(60,60,60))
d.text((290,450),"Nr. 1ESY1160123456",font=fl,fill=(40,40,40))
d.text((290,520),"230 V  5(60) A  50 Hz",font=fk,fill=(70,70,70))
d.text((290,565),"10 000 imp/kWh   Kl. A",font=fk,fill=(70,70,70))
d.ellipse([820,480,860,520],fill=(180,30,30)); d.ellipse([200,700,250,750],fill=(150,150,150)); d.ellipse([950,700,1000,750],fill=(150,150,150))
for x in range(330,880,60): d.rectangle([x,640,x+40,660],fill=(190,192,190))
im=vignette(im.filter(ImageFilter.GaussianBlur(0.8)),0.35); im.save('stromzaehler.jpg',quality=86)

# 4 Schluessel auf Holztisch
y,x=np.mgrid[0:H,0:W]
holz=(np.sin((y+30*np.sin(x/180.0))/7.0)*0.5+0.5)
a=np.stack([150+45*holz,100+30*holz,60+18*holz],-1).astype(np.float32)
a+=(rauschen(H,W,1,2)*5)[...,None]; a*=licht(H,W,W*0.5,H*0.3,0.4)[...,None]
im=bild(a)
def schluessel(cx,cy,winkel,farbe,laenge=520):
    k=Image.new('RGBA',(900,400),(0,0,0,0)); d=ImageDraw.Draw(k)
    d.ellipse([20,90,230,300],fill=farbe); d.ellipse([60,170,110,220],fill=(0,0,0,0))
    d.rectangle([210,175,210+laenge-150,225],fill=farbe)
    zx=260
    for i in range(7):
        h=rng.integers(18,45); d.rectangle([zx+i*42,225,zx+i*42+30,225+h],fill=farbe)
    d.rectangle([210,182,210+laenge-150,190],fill=tuple(min(255,c+40) for c in farbe[:3])+(255,))
    k=k.rotate(winkel,resample=Image.BICUBIC,expand=True)
    sch=Image.new('RGBA',k.size,(0,0,0,0)); sch.putalpha(k.getchannel('A').point(lambda v:int(v*0.45)))
    sch=Image.merge('RGBA',[Image.new('L',k.size,20)]*3+[sch.getchannel('A')]).filter(ImageFilter.GaussianBlur(10))
    im.paste(sch,(cx+14,cy+18),sch); im.paste(k,(cx,cy),k)
schluessel(120,180,-12,(196,160,70,255))
schluessel(260,420,8,(190,192,196,255))
schluessel(520,120,-35,(205,170,85,255),460)
d=ImageDraw.Draw(im); d.ellipse([60,600,260,800],outline=(170,172,176),width=12)
im=vignette(im.filter(ImageFilter.GaussianBlur(0.6)),0.35); im.save('schluessel.jpg',quality=86)
