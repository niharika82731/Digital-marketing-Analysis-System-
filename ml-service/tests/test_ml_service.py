import sys, pathlib, tempfile, os
sys.path.insert(0, str(pathlib.Path(__file__).parent.parent))
import cv2, numpy as np
from fastapi.testclient import TestClient
from app import app
from text_analysis import analyze_text

c = TestClient(app)


def png_with_text():
    img = np.full((600, 900, 3), 255, np.uint8)
    cv2.putText(img, "SUMMER SALE 50% OFF", (40, 200), cv2.FONT_HERSHEY_SIMPLEX, 2, (0, 0, 0), 4)
    cv2.putText(img, "SHOP NOW", (40, 400), cv2.FONT_HERSHEY_SIMPLEX, 2, (0, 0, 0), 4)
    return cv2.imencode(".png", img)[1].tobytes()


def test_health():
    r = c.get("/health").json(); assert r["status"] == "ok" and r["model_loaded"]


def test_model_info_has_real_metrics():
    m = c.get("/model/info").json()
    assert set(m["metrics"]) == {"Random Forest", "Logistic Regression", "Decision Tree"}
    for k in ("accuracy", "precision", "recall", "f1", "roc_auc"): assert 0 <= m["metrics"]["Random Forest"][k] <= 1


def test_predict_valid():
    f = {x["name"]: (x["options"][0] if x["type"] == "categorical" else x["default"]) for x in c.get("/model/info").json()["features"]}
    r = c.post("/predict", json={"features": f}).json()
    assert 0 <= r["click_probability"] <= 1 and r["predicted_click"] in (0, 1) and r["category"] in ("Higher", "Average", "Lower")


def test_predict_missing_and_bad_number():
    r = c.post("/predict", json={"features": {"platform": "Instagram"}}); assert r.status_code == 200 and r.json()["warnings"]
    assert c.post("/predict", json={"features": {"hour_of_day": "abc"}}).status_code == 422


def test_text_analysis_detects_cta_offer():
    r = analyze_text(text="Get 20% off today. Shop now!", headline="Big sale")
    assert "shop now" in r["cta_found"] and r["has_offer"]
    r2 = analyze_text(text="Our company makes things.", headline="")
    assert "call to action" in r2["missing"] and "headline" in r2["missing"]


def test_text_endpoint():
    r = c.post("/analyze/text", json={"headline": "Fresh coffee delivered", "description": "Beans roasted weekly", "cta": ""}).json()
    assert r["type"] == "text" and "call to action" in r["missing"]


def test_image_analysis_and_ocr():
    r = c.post("/analyze/image", files={"file": ("a.png", png_with_text(), "image/png")}).json()
    assert r["width"] == 900 and r["height"] == 600 and r["brightness"] > 200
    if r["ocr_available"]: assert "SALE" in r["extracted_text"].upper()


def test_bad_image_rejected():
    assert c.post("/analyze/image", files={"file": ("x.png", b"not an image", "image/png")}).status_code == 400


def test_video_frames():
    p = os.path.join(tempfile.mkdtemp(), "v.mp4")
    w = cv2.VideoWriter(p, cv2.VideoWriter_fourcc(*"mp4v"), 10, (320, 240))
    for i in range(50): w.write(np.full((240, 320, 3), i * 5 % 255, np.uint8))
    w.release()
    r = c.post("/analyze/video", files={"file": ("v.mp4", open(p, "rb").read(), "video/mp4")}).json()
    assert len(r["frames"]) == 5 and r["duration_seconds"] == 5.0


def test_bad_video_rejected():
    assert c.post("/analyze/video", files={"file": ("v.mp4", b"junk", "video/mp4")}).status_code == 400
