"""
FastAPI ML service. Java calls this; React never does.
Run:  uvicorn app:app --port 8000
"""
import hmac, json, os, pathlib
import joblib, pandas as pd
from fastapi import Depends, FastAPI, File, Header, HTTPException, UploadFile
from pydantic import BaseModel
from image_analysis import analyze_image, analyze_video, OCR_OK
from text_analysis import analyze_text

ART = pathlib.Path(__file__).parent / "artifacts"
app = FastAPI(title="DMA ML Service")
_state = {"model": None, "meta": None}


def require_api_key(x_ml_api_key: str | None = Header(default=None)):
    """Enforces shared-secret authentication when ML_API_KEY is configured."""
    expected = os.getenv("ML_API_KEY", "").strip()
    if not expected:
        return
    if not x_ml_api_key or not hmac.compare_digest(x_ml_api_key.strip(), expected):
        raise HTTPException(status_code=401, detail="Unauthorized ML service request")


def load():
    """Loads the saved model once (no retraining per request)."""
    if _state["model"] is None and (ART / "model.joblib").exists():
        _state["model"] = joblib.load(ART / "model.joblib")
        _state["meta"] = json.loads((ART / "metadata.json").read_text())
    return _state["model"], _state["meta"]


class PredictIn(BaseModel):
    features: dict


class TextIn(BaseModel):
    headline: str = ""
    description: str = ""
    promo_text: str = ""
    cta: str = ""


@app.get("/health")
def health():
    model, meta = load()
    return dict(status="ok", model_loaded=model is not None, model_version=meta["model_version"] if meta else None, ocr_available=OCR_OK)


@app.get("/model/info", dependencies=[Depends(require_api_key)])
def model_info():
    _, meta = load()
    if meta is None: raise HTTPException(503, "Model not trained yet. Run: python train.py")
    return meta


@app.post("/predict", dependencies=[Depends(require_api_key)])
def predict(req: PredictIn):
    model, meta = load()
    if model is None: raise HTTPException(503, "Model not trained yet. Run: python train.py")
    names = [f["name"] for f in meta["features"]]
    warnings = []
    row = {}
    for f in meta["features"]:
        v = req.features.get(f["name"])
        if v in (None, ""): row[f["name"]] = None; warnings.append(f"'{f['name']}' was not provided and was filled with a typical value.")
        elif f["type"] == "numeric":
            try: row[f["name"]] = float(v)
            except ValueError: raise HTTPException(422, f"'{f['name']}' must be a number")
        else:
            row[f["name"]] = str(v)
            if str(v) not in f["options"]: warnings.append(f"'{v}' is not a value seen in training for '{f['name']}'.")
    raw = float(model.predict_proba(pd.DataFrame([row], columns=names))[0, 1])
    # The model was trained with balanced class weights, which inflates probabilities.
    # Prior correction maps the score back to the original click rate (base rate).
    pi = meta["base_rate"]
    p = raw * pi / (raw * pi + (1 - raw) * (1 - pi))
    cat = "Higher" if p >= 1.3 * pi else "Lower" if p <= 0.8 * pi else "Average"
    return dict(click_probability=round(p, 4), predicted_click=int(raw >= 0.5), category=cat, base_rate=round(pi, 4),
                model_version=meta["model_version"], is_synthetic=meta["is_synthetic"], warnings=warnings,
                limitations="This is an estimated likelihood of a click for an ad impression, learned from historical data"
                            + (" (SYNTHETIC demo data)" if meta["is_synthetic"] else "") + ". It is not your campaign's actual CTR and does not guarantee results.")


async def _read(file: UploadFile, limit_mb=50):
    data = await file.read()
    if len(data) > limit_mb * 1024 * 1024: raise HTTPException(413, "File too large")
    return data


@app.post("/analyze/image", dependencies=[Depends(require_api_key)])
async def a_image(file: UploadFile = File(...)):
    try: return analyze_image(await _read(file))
    except ValueError as e: raise HTTPException(400, str(e))


@app.post("/analyze/video", dependencies=[Depends(require_api_key)])
async def a_video(file: UploadFile = File(...)):
    try: return analyze_video(await _read(file))
    except ValueError as e: raise HTTPException(400, str(e))


@app.post("/analyze/text", dependencies=[Depends(require_api_key)])
def a_text(t: TextIn):
    r = analyze_text(text=" ".join(x for x in [t.description, t.promo_text] if x), headline=t.headline, cta=t.cta)
    r["type"] = "text"; r["extracted_text"] = ""
    r["disclaimer"] = "These are measurable text properties plus general suggestions, not a guarantee of ad performance."
    return r
