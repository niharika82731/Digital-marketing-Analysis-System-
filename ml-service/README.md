# ML service (Python, FastAPI)
```bash
cd ml-service
python -m venv venv && venv\Scripts\activate        # Windows  (Linux/macOS: source venv/bin/activate)
pip install -r requirements.txt
python train.py                                     # optional: a trained model is already in artifacts/
uvicorn app:app --port 8000
pytest -q tests                                     # 10 tests
```
OCR needs the Tesseract program (Windows installer: UB-Mannheim build). If it is not on PATH, set `TESSERACT_CMD`, e.g. `set TESSERACT_CMD=C:\Program Files\Tesseract-OCR\tesseract.exe`. Without it everything works except text extraction.

Endpoints: `GET /health`, `GET /model/info`, `POST /predict`, `POST /analyze/image|video|text`. Interactive docs: http://localhost:8000/docs
