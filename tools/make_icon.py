#!/usr/bin/env python3
"""Genera el icono original de Prisma Glass (sin recursos de terceros)."""
import math, os
from PIL import Image, ImageDraw, ImageFilter

BASE = os.path.join(os.path.dirname(__file__), "..", "res")
SIZES = {"mipmap-mdpi":48,"mipmap-hdpi":72,"mipmap-xhdpi":96,"mipmap-xxhdpi":144,"mipmap-xxxhdpi":192}

def lerp(a,b,t): return tuple(int(a[i]+(b[i]-a[i])*t) for i in range(3))

def make(size):
    S = size*4
    img = Image.new("RGBA",(S,S),(0,0,0,0))
    # fondo degradado diagonal
    grad = Image.new("RGB",(S,S))
    px = grad.load()
    stops=[(11,16,38),(23,58,94),(91,42,134),(15,118,110)]
    for y in range(S):
        for x in range(0,S,4):
            t=(x+y)/(2*S)* (len(stops)-1)
            i=min(int(t),len(stops)-2); c=lerp(stops[i],stops[i+1],t-i)
            for dx in range(4):
                if x+dx<S: px[x+dx,y]=c
    mask=Image.new("L",(S,S),0)
    ImageDraw.Draw(mask).rounded_rectangle([0,0,S-1,S-1],radius=int(S*0.24),fill=255)
    img.paste(grad,(0,0),mask)
    d=ImageDraw.Draw(img,"RGBA")
    # orbes de color
    d.ellipse([-S*0.25,-S*0.35,S*0.55,S*0.45],fill=(56,189,248,110))
    d.ellipse([S*0.45,S*0.55,S*1.25,S*1.35],fill=(217,70,239,100))
    img=img.filter(ImageFilter.GaussianBlur(S*0.01))
    # capa translucida aparte: ImageDraw no mezcla alfa sobre la base
    overlay=Image.new("RGBA",(S,S),(0,0,0,0))
    d=ImageDraw.Draw(overlay,"RGBA")
    # prisma / gota de cristal
    cx,cy=S*0.5,S*0.52; r=S*0.30
    pts=[(cx,cy-r),(cx+r*0.92,cy+r*0.72),(cx-r*0.92,cy+r*0.72)]
    d.polygon(pts,fill=(255,255,255,70),outline=(255,255,255,235),width=max(2,int(S*0.018)))
    d.polygon([pts[0],(cx,cy+r*0.72),pts[2]],fill=(125,211,252,90))
    d.polygon([pts[0],pts[1],(cx,cy+r*0.72)],fill=(240,171,252,80))
    d.line([pts[0],(cx,cy+r*0.72)],fill=(255,255,255,200),width=max(2,int(S*0.012)))
    # brillo superior tipo liquid glass
    d.rounded_rectangle([S*0.10,S*0.06,S*0.90,S*0.30],radius=int(S*0.11),fill=(255,255,255,40))
    d.ellipse([S*0.32,S*0.20,S*0.40,S*0.28],fill=(255,255,255,165))
    # barra inferior de cristal con tres controles (sin emojis ni logos)
    d.rounded_rectangle([S*0.14,S*0.78,S*0.86,S*0.92],radius=int(S*0.055),
                        fill=(255,255,255,58),outline=(255,255,255,190),width=max(2,int(S*0.010)))
    for fx in (0.30,0.50,0.70):
        d.ellipse([S*(fx-0.035),S*0.815,S*(fx+0.035),S*0.885],outline=(255,255,255,225),width=max(2,int(S*0.011)))
    # borde luminoso
    d.rounded_rectangle([S*0.015,S*0.015,S*0.985,S*0.985],radius=int(S*0.23),outline=(255,255,255,150),width=max(2,int(S*0.012)))
    img.alpha_composite(overlay)
    # recorta las esquinas fuera de la mascara redondeada
    img.putalpha(mask)
    return img.resize((size,size),Image.LANCZOS)

for folder,size in SIZES.items():
    out=os.path.join(BASE,folder,"ic_launcher.png")
    os.makedirs(os.path.dirname(out),exist_ok=True)
    make(size).save(out)
    print(out,size)
