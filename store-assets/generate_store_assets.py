"""Generate Play Store feature graphic (1024x500) and framed phone/tablet screenshots
for SightScope using real emulator captures + Headless Chrome HTML rendering.
"""
import subprocess
import base64
from pathlib import Path

ROOT = Path(r"D:\claude_project\SightScope")
STORE = ROOT / "store-assets"
RAW = STORE / "raw"
PHONE_OUT = STORE / "screenshots" / "phone"
TAB7_OUT = STORE / "screenshots" / "tablet7"
TAB10_OUT = STORE / "screenshots" / "tablet10"
CHROME = r"C:\Program Files\Google\Chrome\Application\chrome.exe"

for d in (PHONE_OUT, TAB7_OUT, TAB10_OUT):
    d.mkdir(parents=True, exist_ok=True)


def b64_img(path: Path) -> str:
    return "data:image/png;base64," + base64.b64encode(path.read_bytes()).decode("ascii")


def render_html(html: str, out_png: Path, width: int, height: int):
    tmp_html = STORE / "_render_tmp.html"
    tmp_html.write_text(html, encoding="utf-8")
    subprocess.run(
        [
            CHROME,
            "--headless=new",
            "--disable-gpu",
            "--hide-scrollbars",
            f"--window-size={width},{height}",
            f"--screenshot={out_png}",
            tmp_html.as_uri(),
        ],
        check=True,
        capture_output=True,
    )
    tmp_html.unlink(missing_ok=True)


def build_feature_graphic(shot_b64: str):
    html = f"""<!doctype html>
<html>
<head><meta charset="utf-8"><style>
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  body {{
    width: 1024px; height: 500px; overflow: hidden;
    background: linear-gradient(135deg, #071014 0%, #101820 65%, #1D3532 100%);
    font-family: 'Segoe UI', system-ui, -apple-system, sans-serif;
    display: flex; align-items: center; justify-content: space-between;
    padding: 44px 64px; color: #F7F8F6;
  }}
  .left {{ max-width: 560px; }}
  .badge {{
    display: inline-block; padding: 6px 14px; border-radius: 999px;
    background: #42665F; color: #F7F8F6; font-size: 13px; font-weight: 700;
    letter-spacing: 0.8px; text-transform: uppercase; margin-bottom: 18px;
  }}
  h1 {{ font-size: 54px; line-height: 1.06; font-weight: 800; letter-spacing: -1px; margin-bottom: 14px; }}
  h1 span {{ color: #6F9188; }}
  p {{ font-size: 20px; line-height: 1.4; color: #CFD8D4; margin-bottom: 22px; }}
  .pills {{ display: flex; gap: 10px; flex-wrap: wrap; }}
  .pill {{
    background: rgba(255,255,255,0.08); border: 1px solid rgba(255,255,255,0.18); padding: 8px 14px;
    border-radius: 10px; font-size: 14px; font-weight: 600; color: #F7F8F6;
  }}
  .phone {{
    width: 246px; height: 430px; background: #071014; border-radius: 30px;
    padding: 10px; box-shadow: 0 24px 48px rgba(0,0,0,0.45);
    border: 2px solid #42665F; transform: rotate(-3deg);
  }}
  .phone img {{ width: 100%; height: 100%; object-fit: cover; border-radius: 22px; }}
</style></head>
<body>
  <div class="left">
    <div class="badge">Personal Vision Lab · Offline &amp; Private</div>
    <h1>Sight<span>Scope</span></h1>
    <p>See how you see. Test acuity, contrast, color, depth, attention &amp; speed on your device.</p>
    <div class="pills">
      <div class="pill">11 Visual Tests</div>
      <div class="pill">Card PPI Calibration</div>
      <div class="pill">20-20-20 Wellness</div>
      <div class="pill">100% Offline</div>
    </div>
  </div>
  <div class="phone"><img src="{shot_b64}" /></div>
</body>
</html>"""
    render_html(html, STORE / "play_feature_1024x500.png", 1024, 500)


def build_framed_shot(shot_b64: str, title: str, subtitle: str, badge: str, bg_grad: str, dark_text: bool, out_path: Path, width: int, height: int):
    pad_top = int(height * 0.05)
    h1_size = int(width * 0.066)
    sub_size = int(width * 0.031)
    phone_w = int(width * 0.72)
    phone_h = int(height * 0.68)
    radius = int(phone_w * 0.085)
    fg = "#101820" if dark_text else "#F7F8F6"
    sub_fg = "#3A474B" if dark_text else "#CBD6D2"
    html = f"""<!doctype html>
<html>
<head><meta charset="utf-8"><style>
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  body {{
    width: {width}px; height: {height}px; overflow: hidden;
    background: {bg_grad};
    font-family: 'Segoe UI', system-ui, -apple-system, sans-serif;
    display: flex; flex-direction: column; align-items: center;
    padding: {pad_top}px 48px 0; text-align: center; color: {fg};
  }}
  .badge {{
    display: inline-block; padding: 8px 18px; border-radius: 999px;
    background: #42665F; color: #FFFFFF; font-size: {int(width*0.022)}px;
    font-weight: 700; letter-spacing: 1px; text-transform: uppercase; margin-bottom: 18px;
  }}
  h1 {{ font-size: {h1_size}px; line-height: 1.1; font-weight: 800; letter-spacing: -1px; margin-bottom: 12px; }}
  p {{ font-size: {sub_size}px; line-height: 1.35; color: {sub_fg}; max-width: 85%; margin-bottom: 36px; }}
  .frame {{
    width: {phone_w}px; height: {phone_h}px; background: #101820;
    border-radius: {radius}px; padding: 14px;
    box-shadow: 0 28px 60px rgba(7,16,20,0.32);
    border: 3px solid rgba(111,145,136,0.45);
  }}
  .frame img {{
    width: 100%; height: 100%; object-fit: cover; object-position: top;
    border-radius: {int(radius * 0.78)}px; background: #fff;
  }}
</style></head>
<body>
  <div class="badge">{badge}</div>
  <h1>{title}</h1>
  <p>{subtitle}</p>
  <div class="frame"><img src="{shot_b64}" /></div>
</body>
</html>"""
    render_html(html, out_path, width, height)


def main():
    cards = [
        ("01_dashboard.png", "Your Personal Vision Lab", "11 science-inspired vision & perception modules on your phone.", "Quiet Precision", "linear-gradient(180deg, #071014 0%, #101820 100%)", False),
        ("02_acuity.png", "Measure Visual Sharpness", "Tumbling E & Landolt C adaptive staircase sized to your screen.", "Core Screening", "linear-gradient(180deg, #F7F8F6 0%, #E8EFEC 100%)", True),
        ("03_color_plate.png", "Explore Color Perception", "Original procedural dot plates drawn cleanly in real time.", "Color Vision", "linear-gradient(180deg, #E8EFEC 0%, #F7F8F6 100%)", True),
        ("04_calibration.png", "Calibrated to Your Screen", "Match a standard card width (85.6 mm) for true PPI sizing.", "True Physical Scale", "linear-gradient(180deg, #E9E6DF 0%, #F7F8F6 100%)", True),
        ("05_visual_attention.png", "Test Visual Attention", "Measure visual search speed across increasing distractor sets.", "Perception Lab", "linear-gradient(180deg, #F7F8F6 0%, #DCE6E2 100%)", True),
        ("06_reaction.png", "Check Visual Reaction Speed", "Track visual-motor response latency with false-start detection.", "Response Speed", "linear-gradient(180deg, #101820 0%, #1B2B2E 100%)", False),
        ("07_wellness.png", "20-20-20 Eye Wellness", "Guided 60-second eye reset & optional local break reminders.", "100% Offline & Private", "linear-gradient(180deg, #E8EFEC 0%, #F7F8F6 100%)", True),
    ]

    first_shot = b64_img(RAW / "01_dashboard.png")
    build_feature_graphic(first_shot)
    print("Built play_feature_1024x500.png")

    for idx, (fname, title, sub, badge, bg, dark_text) in enumerate(cards, 1):
        img_b64 = b64_img(RAW / fname)
        build_framed_shot(img_b64, title, sub, badge, bg, dark_text, PHONE_OUT / f"{idx:02d}_{fname}", 1080, 1920)
        if idx <= 4:
            build_framed_shot(img_b64, title, sub, badge, bg, dark_text, TAB7_OUT / f"{idx:02d}_{fname}", 1200, 1920)
            build_framed_shot(img_b64, title, sub, badge, bg, dark_text, TAB10_OUT / f"{idx:02d}_{fname}", 1600, 2560)
        print(f"Framed {fname}")


if __name__ == "__main__":
    main()
