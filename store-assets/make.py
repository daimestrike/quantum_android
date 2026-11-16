#!/usr/bin/env python3
"""
Картинки для Google Play в стиле приложения «К | КЛУБ».

Скриншоты экранов лежат в raw/ (сняты с эмулятора, 1080×2424). Скрипт
собирает HTML-макеты и отрисовывает их в PNG через Chrome без окна:

  python3 make.py           → play/*.png

Размеры — по требованиям Google Play: скриншоты 1080×1920 (9:16),
баннер 1024×500, иконка 512×512.
"""
import base64, pathlib, subprocess, tempfile

HERE = pathlib.Path(__file__).resolve().parent
RAW = HERE / "raw"
OUT = HERE / "play"
APP = HERE.parent / "app/src/main"
FONT = APP / "res/font"
PHOTOS = APP / "res/drawable-nodpi"
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"

ORANGE = "#EE8A5B"
ORANGE_INK = "#CC6534"
INK = "#141414"
BG = "#F5F5F7"
LETTER = "#E3E3E8"


def data_uri(path: pathlib.Path) -> str:
    mime = {"png": "image/png", "jpg": "image/jpeg", "ttf": "font/ttf"}[path.suffix[1:]]
    return f"data:{mime};base64," + base64.b64encode(path.read_bytes()).decode()


FONTS = "\n".join(
    f"@font-face{{font-family:M;font-weight:{w};src:url({data_uri(FONT / f'montserrat_{n}.ttf')})}}"
    for n, w in [("regular", 400), ("medium", 500), ("semibold", 600), ("bold", 700)]
)

# Буквы «К» с фона приложения (макет 1295×2000), см. ui/Background.kt
LETTERS = [
    [(0, 0), (118, 0), (118, 648), (0, 648)],
    [(418, 0), (546, 0), (325, 314), (554, 648), (418, 648), (202, 314)],
    [(540, 1118), (701, 1118), (701, 2000), (540, 2000)],
    [(1110, 1118), (1283, 1118), (983, 1545), (1295, 2000), (1110, 2000), (815, 1545)],
]


def pattern(width: int, height: int, shift_y: int = 0) -> str:
    """Фон экрана: #F5F5F7 и крупные «К», повторённые по вертикали"""
    k = width / 1295
    tile = 2000 * k
    polys, y = [], -shift_y
    while y < height:
        for poly in LETTERS:
            pts = " ".join(f"{x * k:.1f},{py * k + y:.1f}" for x, py in poly)
            polys.append(f'<polygon points="{pts}"/>')
        y += tile
    return (f'<svg class="pattern" width="{width}" height="{height}" viewBox="0 0 {width} {height}">'
            f'<rect width="100%" height="100%" fill="{BG}"/><g fill="{LETTER}">{"".join(polys)}</g></svg>')


def wordmark(size: int, color: str) -> str:
    return (f'<div class="wm" style="font-size:{size * 0.8}px;color:{color}">'
            f'<span>К</span><i style="height:{size * 0.78}px;margin:0 {size * 0.32}px;background:{color}"></i><span>КЛУБ</span></div>')


BASE_CSS = f"""
{FONTS}
*{{margin:0;padding:0;box-sizing:border-box}}
html,body{{background:{BG};overflow:hidden}}
body{{font-family:M,sans-serif;color:{INK};position:relative}}
.pattern{{position:absolute;inset:0}}
.wm{{display:flex;align-items:center;font-weight:500;letter-spacing:.14em;line-height:1}}
.wm i{{display:block;width:3px}}
"""


def slide(shot: str, title: str, sub: str, chip: str = "", shift: int = 0, crop_top: int = 0) -> str:
    """Скриншот магазина 1080×1920: заголовок сверху, телефон уходит за нижний край"""
    first, _, rest = title.upper().partition(" ")
    img = data_uri(RAW / f"{shot}.png")
    chip_html = f'<div class="chip"><b></b>{chip}</div>' if chip else ""
    return f"""<!doctype html><meta charset="utf-8"><style>{BASE_CSS}
body{{width:1080px;height:1920px}}
.head{{position:absolute;left:84px;right:84px;top:118px}}
h1{{font-weight:700;font-size:84px;line-height:1.02;letter-spacing:-.01em;margin-top:40px}}
h1 em{{font-style:normal;color:{ORANGE}}}
p{{font-weight:500;font-size:36px;line-height:1.38;color:rgba(20,20,20,.62);margin-top:26px;max-width:880px}}
.phone{{position:absolute;left:50%;top:{560 - shift}px;width:790px;transform:translateX(-50%);
  border-radius:96px;padding:16px;background:linear-gradient(160deg,#2a2a2c,{INK} 40%,#3a3a3c);
  box-shadow:0 60px 120px rgba(20,20,20,.22),0 18px 40px rgba(238,138,91,.18),inset 0 0 0 2px rgba(255,255,255,.08)}}
.screen{{border-radius:80px;overflow:hidden;background:{BG};height:{1773 - crop_top}px}}
.screen img{{display:block;width:758px;margin-top:-{crop_top * 758 / 1080:.0f}px}}
.chip{{position:absolute;right:70px;top:{660 - shift}px;z-index:3;display:flex;align-items:center;gap:16px;
  padding:22px 34px;border-radius:999px;font-weight:600;font-size:32px;color:{INK};
  background:rgba(255,255,255,.55);backdrop-filter:blur(18px) saturate(1.6);-webkit-backdrop-filter:blur(18px) saturate(1.6);
  box-shadow:0 20px 50px rgba(20,20,20,.14),inset 0 1.5px 0 rgba(255,255,255,.95),inset 0 0 0 1.5px rgba(255,255,255,.6)}}
.chip b{{width:16px;height:16px;border-radius:50%;background:{ORANGE};box-shadow:0 0 0 6px rgba(238,138,91,.22)}}
</style><body>{pattern(1080, 1920, shift)}
<div class="head">{wordmark(40, ORANGE)}<h1><em>{first}</em> {rest}</h1><p>{sub}</p></div>
{chip_html}<div class="phone"><div class="screen"><img src="{img}"></div></div></body>"""


def feature() -> str:
    """Баннер 1024×500: фото клуба в затемнении, логотип и телефон с главной"""
    photo = data_uri(PHOTOS / "hero_1.jpg")
    shot = data_uri(RAW / "01-home.png")
    return f"""<!doctype html><meta charset="utf-8"><style>{BASE_CSS}
body{{width:1024px;height:500px;background:{INK}}}
.photo{{position:absolute;inset:0;background:url({photo}) center 35%/cover}}
.shade{{position:absolute;inset:0;background:
  radial-gradient(520px 380px at 12% 108%,rgba(238,138,91,.55),transparent 70%),
  linear-gradient(90deg,rgba(14,14,14,.94) 0%,rgba(14,14,14,.82) 46%,rgba(14,14,14,.35) 100%)}}
.text{{position:absolute;left:64px;top:0;bottom:0;display:flex;flex-direction:column;justify-content:center;width:560px}}
.cap{{margin-top:26px;font-weight:600;font-size:15px;letter-spacing:.18em;color:{ORANGE}}}
h1{{margin-top:22px;font-weight:700;font-size:44px;line-height:1.08;color:#fff}}
p{{margin-top:16px;font-weight:500;font-size:19px;line-height:1.4;color:rgba(255,255,255,.72)}}
.phone{{position:absolute;right:70px;top:46px;width:300px;border-radius:44px;padding:8px;transform:rotate(-6deg);
  background:linear-gradient(160deg,#3a3a3c,#111 45%,#2a2a2c);box-shadow:0 40px 80px rgba(0,0,0,.55),0 0 0 1px rgba(255,255,255,.12)}}
.phone img{{display:block;width:100%;border-radius:37px}}
</style><body><div class="photo"></div><div class="shade"></div>
<div class="text">{wordmark(54, '#fff')}<div class="cap">БИЗНЕС-КЛУБ ПРЕДПРИНИМАТЕЛЕЙ КРАСНОДАРА</div>
<h1>Встречи, знакомства и нетворкинг</h1><p>Календарь мероприятий, визитка с QR и ассистент клуба — в одном приложении</p></div>
<div class="phone"><img src="{shot}"></div></body>"""


def icon() -> str:
    """Иконка 512×512 — логотип клуба (logo1.jpg): белая «К» на оранжевом, вектором"""
    return f"""<!doctype html><meta charset="utf-8"><style>{BASE_CSS}
body{{width:512px;height:512px;background:#E95E1B}}
svg{{position:absolute;inset:0}}</style><body>
<svg width="512" height="512" viewBox="0 0 512 512"><path fill="#fff" d="{LOGO_K}"/></svg></body>"""


LOGO_K = "M113.50,88.50 L173.50,88.50 L173.50,424.50 L113.50,424.50 Z M331.00,88.50 L396.00,88.50 L282.00,251.00 L400.00,424.50 L332.00,424.50 L218.00,251.00 Z"


SLIDES = [
    ("01-home", "Клуб в кармане", "Мероприятия, знакомства и нетворкинг для предпринимателей Краснодара", "", 0, 0),
    ("02-club", "Знакомства с пользой", "Квантум Кофе, мастермайнд-группы и поиск резидента под вашу задачу", "", 0, 0),
    ("04-month", "Календарь встреч", "Все события клуба по дням — выбирайте дату и смотрите, что будет", "", 0, 0),
    ("05-event", "Запись в одно касание", "Дата, место и стоимость на одном экране, а встреча — сразу в ваш календарь", "", 0, 0),
    ("06-profile", "Визитка с QR", "Покажите QR на встрече — и вы уже в знакомых у собеседника", "", 0, 0),
    ("07-chat", "Ассистент клуба", "Ответит про встречи и оплату, подскажет кнопками, а если нужно — позовёт менеджера", "", 0, 0),
]


def render(html: str, name: str, w: int, h: int) -> None:
    with tempfile.NamedTemporaryFile("w", suffix=".html", delete=False) as f:
        f.write(html)
    out = OUT / name
    # Chrome без окна изредка падает на старте — пробуем ещё раз
    for attempt in range(3):
        r = subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=1",
                            f"--window-size={w},{h}", f"--screenshot={out}", f"file://{f.name}"], capture_output=True)
        if r.returncode == 0:
            break
    else:
        raise RuntimeError(f"Chrome не отрисовал {name}: {r.stderr.decode()[-400:]}")
    pathlib.Path(f.name).unlink()
    print("✓", out.name)


if __name__ == "__main__":
    OUT.mkdir(exist_ok=True)
    for i, (shot, title, sub, chip, shift, crop) in enumerate(SLIDES, 1):
        render(slide(shot, title, sub, chip, shift, crop), f"screen-{i}.png", 1080, 1920)
    render(feature(), "feature-graphic.png", 1024, 500)
    render(icon(), "icon-512.png", 512, 512)
