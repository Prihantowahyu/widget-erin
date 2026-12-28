# Membuat salinan widget.xml untuk tiap ukuran dan tema. Jalankan ulang setiap kali widget.xml diubah:
#   python3 tools/buat_layout.py
import colorsys, pathlib, re

RES = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/res"
LAYOUT, DRAWABLE = RES / "layout", RES / "drawable"
SUMBER = (LAYOUT / "widget.xml").read_text(encoding="utf-8")
# Latar yang punya versi pink (nama_p.xml)
LATAR = ("bg0", "bg1", "bg2", "blue", "tab_bar", "tab_on")

def pink(m):
    """Ubah warna kebiruan/toska menjadi pink; warna lain dibiarkan."""
    alfa, rgb = m[1][:-6], m[1][-6:]
    r, g, b = (int(rgb[i:i + 2], 16) / 255 for i in (0, 2, 4))
    h, l, s = colorsys.rgb_to_hls(r, g, b)
    if not (150 <= h * 360 <= 260 and s > 0.2):
        return m[0]
    r, g, b = colorsys.hls_to_rgb(330 / 360, l, s)
    return f"#{alfa}{round(r * 255):02X}{round(g * 255):02X}{round(b * 255):02X}"

def warnai(teks):
    return re.sub(r"#([0-9A-Fa-f]{8}|[0-9A-Fa-f]{6})\b", pink, teks)

def skala(teks, persen):
    def kali(m):
        return f'="{round(float(m[1]) * persen / 100, 2):g}{m[2]}"'
    return re.sub(r'="(\d+(?:\.\d+)?)(dp|sp)"', kali, teks)

for nama in LATAR:
    isi = (DRAWABLE / f"{nama}.xml").read_text(encoding="utf-8")
    (DRAWABLE / f"{nama}_p.xml").write_text(warnai(isi), encoding="utf-8")

tema_pink = warnai(SUMBER)
for nama in LATAR:
    tema_pink = re.sub(rf'@drawable/{nama}"', f'@drawable/{nama}_p"', tema_pink)

for persen in (70, 80, 90, 100, 110, 120, 130, 140):
    if persen != 100:
        (LAYOUT / f"widget_s{persen:03d}.xml").write_text(skala(SUMBER, persen), encoding="utf-8")
    (LAYOUT / f"widget_p{persen:03d}.xml").write_text(skala(tema_pink, persen), encoding="utf-8")
