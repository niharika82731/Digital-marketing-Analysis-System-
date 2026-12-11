# Digital Marketing Analysis System

B.Tech CSE major project. Create ads, analyse creatives (OpenCV + Tesseract), predict click likelihood (Random Forest) and analyse real campaign results, in one web app.

## Architecture
```
React (5173) --REST+JWT--> Spring Boot (8080) --JDBC--> MySQL (3306)
                                  |
                                  +--REST--> FastAPI ML service (8000): Random Forest, OpenCV, Tesseract
```
React only talks to Java. Java stores everything in MySQL and calls Python for predictions and creative analysis. The model is loaded from `ml-service/artifacts/model.joblib` once at startup (never retrained per request).

## Folder structure
```
backend/      Spring Boot: controller, service, repository, entity, dto, config, security, exception, util
frontend/     React + Vite
ml-service/   FastAPI, train.py, analysis code, tests, artifacts/ (trained model + metrics)
dataset/      synthetic dataset, generator, sample CSV
documentation/  abstract, methodology, ER diagram, UML, testing, future work
PROJECT_PROGRESS.md
```

## Prerequisites
Java 25, Maven 3.9+, Node 18+, Python 3.10+, MySQL 8, Tesseract OCR (optional, for text extraction from images).

## Run (4 terminals)
1. **MySQL**: start the server. Default login is root/root. Otherwise set `DB_USER` and `DB_PASSWORD`. The database `dma_db` and all tables are created automatically (`backend/src/main/resources/schema.sql`).
2. **ML service**: see `ml-service/README.md`
   `cd ml-service && pip install -r requirements.txt && uvicorn app:app --port 8000`
3. **Backend**: `cd backend && mvn spring-boot:run`
4. **Frontend**: `cd frontend && npm install && npm run dev` then open http://localhost:5173

Set `JWT_SECRET` (32+ characters) for anything beyond local demos.
Environment variables: `DB_HOST, DB_NAME, DB_USER, DB_PASSWORD, JWT_SECRET, CORS_ORIGIN, UPLOAD_DIR, ML_URL`; frontend `VITE_API_URL`.

## Model training
`python dataset/generate_synthetic.py` then `cd ml-service && python train.py`. This compares Random Forest, Logistic Regression and Decision Tree (accuracy, precision, recall, F1, ROC-AUC on a 20% stratified test set) and saves the Random Forest pipeline plus `metadata.json`. The app shows those real metrics. The shipped dataset is synthetic; see `dataset/README.md` to use real data.

## API summary (all except auth need `Authorization: Bearer <token>`)
| Area | Endpoints |
|---|---|
| Auth | POST `/api/auth/register`, `/api/auth/login`; GET `/api/auth/me` |
| Dashboard | GET `/api/dashboard/summary` |
| Campaigns | GET/POST `/api/campaigns` (query: q, platform, status); GET/PUT/DELETE `/api/campaigns/{id}` |
| Performance | POST/GET `/api/performance`; DELETE `/{id}`; GET `/analytics`; POST `/import` (CSV) |
| Ad generator | POST `/api/ads/generate`; POST/GET `/api/ads/generated`; DELETE `/generated/{id}` |
| Creative analysis | POST `/api/creative/image`, `/video`, `/text`; GET `/api/creative`, `/{adId}` |
| Prediction | GET `/api/predictions/model-info`, `/health`; POST/GET `/api/predictions` |
| Reports | GET `/api/reports/campaign/{id}`, `/{id}/csv` |

## How a click prediction flows
Prediction page -> `POST /api/predictions` (Java checks the JWT, validates the campaign belongs to you) -> Java calls `POST :8000/predict` -> Python builds a DataFrame, runs the saved pipeline (imputation + one-hot + Random Forest) -> Java saves the result in `predictions` -> React shows it.

## Troubleshooting
* **"Cannot reach the server"**: backend not running on 8080.
* **"ML service is not reachable"**: start uvicorn on port 8000.
* **MySQL access denied**: set `DB_USER` / `DB_PASSWORD`.
* **Port 3306 refused**: start MySQL.
* **OCR text empty / "OCR is not available"**: install Tesseract and set `TESSERACT_CMD`.
* **CORS error**: set `CORS_ORIGIN` to the URL shown by Vite.
* **Lombok errors in IDE**: enable annotation processing / install the Lombok plugin.

## Screenshots
Add your screenshots here after running the app (landing, dashboard, campaigns, ad creator, creative analysis, prediction, performance, reports).

## Honest limits
Predicted click probability is an estimate from historical data and is not your campaign's CTR. Image analysis reports measurements only and cannot predict engagement. No live data is pulled from Instagram, Facebook, Google Ads or YouTube.
