"""OpenCV image/video analysis and Tesseract OCR. Observations are measurements; they do NOT predict engagement."""
import base64, os, tempfile
import cv2, numpy as np
from text_analysis import analyze_text

try:
    import pytesseract
    if os.getenv("TESSERACT_CMD"): pytesseract.pytesseract.tesseract_cmd = os.getenv("TESSERACT_CMD")
    pytesseract.get_tesseract_version(); OCR_OK = True
except Exception:  # Tesseract not installed: image analysis still works without OCR
    OCR_OK = False

DISCLAIMER = ("These are measurable properties of the file plus general suggestions. They cannot show how real customers will "
              "respond or guarantee advertisement success.")
STANDARD = {"1:1 (square feed)": 1.0, "4:5 (portrait feed)": 0.8, "9:16 (stories/reels)": 0.5625, "16:9 (landscape video)": 1.778, "1.91:1 (link ads)": 1.91}


def ocr(img_bgr):
    """Returns (text, text_area_percent). Words with low confidence are ignored."""
    if not OCR_OK: return "", None
    d = pytesseract.image_to_data(cv2.cvtColor(img_bgr, cv2.COLOR_BGR2RGB), output_type=pytesseract.Output.DICT)
    words, area = [], 0
    for t, c, w, h in zip(d["text"], d["conf"], d["width"], d["height"]):
        if t.strip() and float(c) > 40: words.append(t.strip()); area += w * h
    return " ".join(words), round(area / (img_bgr.shape[0] * img_bgr.shape[1]) * 100, 2)


def measure(img):
    g = cv2.cvtColor(img, cv2.COLOR_BGR2GRAY)
    return dict(brightness=round(float(g.mean()), 1), contrast=round(float(g.std()), 1),
                sharpness=round(float(cv2.Laplacian(g, cv2.CV_64F).var()), 1),
                saturation=round(float(cv2.cvtColor(img, cv2.COLOR_BGR2HSV)[:, :, 1].mean()), 1))


def decode(data: bytes):
    img = cv2.imdecode(np.frombuffer(data, np.uint8), cv2.IMREAD_COLOR)
    if img is None: raise ValueError("Could not read this file as an image")
    return img


def analyze_image(data: bytes):
    img = decode(data); h, w = img.shape[:2]; m = measure(img)
    ratio = w / h; nearest = min(STANDARD, key=lambda k: abs(STANDARD[k] - ratio))
    text, coverage = ocr(img)
    ta = analyze_text(text=text) if text else None
    b = m["brightness"]
    obs = [dict(label="Dimensions", value=f"{w} x {h} px"), dict(label="Aspect ratio", value=f"{ratio:.2f} (closest standard: {nearest})"),
           dict(label="Brightness (0-255)", value=f"{b} ({'dark' if b < 70 else 'bright' if b > 190 else 'balanced'})"),
           dict(label="Contrast (std dev)", value=m["contrast"]), dict(label="Sharpness (Laplacian variance)", value=m["sharpness"]),
           dict(label="Average colour saturation (0-255)", value=m["saturation"])]
    if OCR_OK: obs.append(dict(label="Text area covered by words (%)", value=coverage))
    tips = []
    if min(w, h) < 600: tips.append("Resolution is low. Many platforms recommend at least about 1080 px on the shorter side.")
    if b < 70: tips.append("The image is quite dark. Check that the product and text stay clear on small screens.")
    if b > 190: tips.append("The image is very bright. Check that light text or logos remain readable.")
    if m["contrast"] < 35: tips.append("Contrast is low. Text and key objects may blend into the background.")
    if m["sharpness"] < 100: tips.append("The image may be blurry or very smooth. Check it at full size.")
    if not OCR_OK: tips.append("OCR (Tesseract) is not installed on the ML service, so text was not extracted.")
    elif not text: tips.append("No readable text was detected. If the ad needs a headline or CTA, add one in the creative.")
    elif coverage and coverage > 20: tips.append("Text covers a large part of the image. Some platforms prefer less text on creatives.")
    if ta: tips += ta["suggestions"]
    return dict(type="image", width=w, height=h, ocr_available=OCR_OK, extracted_text=text, text_coverage_percent=coverage,
                keywords=ta["keywords"] if ta else [], text_analysis=ta, observations=obs + (ta["observations"] if ta else []),
                suggestions=tips, disclaimer=DISCLAIMER, **m)


def analyze_video(data: bytes, n_frames=5):
    fd, path = tempfile.mkstemp(suffix=".mp4"); os.close(fd)
    try:
        with open(path, "wb") as f: f.write(data)
        cap = cv2.VideoCapture(path); total = int(cap.get(cv2.CAP_PROP_FRAME_COUNT)); fps = cap.get(cv2.CAP_PROP_FPS) or 0
        if total <= 0: raise ValueError("Could not read this file as a video (MP4 expected)")
        W, H = int(cap.get(cv2.CAP_PROP_FRAME_WIDTH)), int(cap.get(cv2.CAP_PROP_FRAME_HEIGHT))
        duration = round(total / fps, 2) if fps else None
        frames, texts = [], []
        for i in range(n_frames):
            idx = int((i + .5) / n_frames * total); cap.set(cv2.CAP_PROP_POS_FRAMES, idx); ok, fr = cap.read()
            if not ok: continue
            m = measure(fr); t, _ = ocr(fr); texts.append(t)
            small = cv2.resize(fr, (320, int(320 * fr.shape[0] / fr.shape[1])))
            b64 = base64.b64encode(cv2.imencode(".jpg", small)[1]).decode()
            frames.append(dict(index=idx, timestamp=round(idx / fps, 2) if fps else None, brightness=m["brightness"], contrast=m["contrast"],
                               text=t, image_base64=b64))
        cap.release()
        if not frames: raise ValueError("No frames could be extracted from this video")
        avg_b = round(sum(f["brightness"] for f in frames) / len(frames), 1)
        all_text = " ".join(t for t in texts if t); ta = analyze_text(text=all_text) if all_text else None
        obs = [dict(label="Resolution", value=f"{W} x {H} px"), dict(label="Duration (s)", value=duration), dict(label="Frame rate (fps)", value=round(fps, 1)),
               dict(label="Frames analysed", value=len(frames)), dict(label="Average brightness (0-255)", value=avg_b)]
        tips = []
        if duration and duration > 60: tips.append("The video is over a minute long. Check the length against the platform's recommendations.")
        if min(W, H) < 720: tips.append("Resolution is below 720 px on the shorter side. Check quality on large screens.")
        if avg_b < 70: tips.append("Sampled frames are quite dark. Check visibility on mobile.")
        if ta: tips += ta["suggestions"]
        elif OCR_OK: tips.append("No readable on-screen text was found in the sampled frames.")
        return dict(type="video", width=W, height=H, duration_seconds=duration, fps=round(fps, 1), ocr_available=OCR_OK, frames=frames,
                    extracted_text=all_text, keywords=ta["keywords"] if ta else [], observations=obs, suggestions=tips, disclaimer=DISCLAIMER)
    finally:
        os.remove(path)
