# UML diagram suggestions
* **Use case**: actor User; use cases Register/Login, Manage campaigns, Generate ad, Analyse creative, Predict clicks, Import/enter results, View dashboard, Generate report. System actors: ML Service.
* **Component/deployment**: Browser (React) -> Spring Boot -> MySQL, Spring Boot -> FastAPI. Show ports 5173, 8080, 3306, 8000.
* **Class diagram**: entities (User, Campaign, Advertisement, CreativeAnalysis, PerformanceRecord, Prediction, GeneratedAdvertisement); services (CampaignService, PerformanceService, CreativeService, PredictionService, ReportService, MlClient); utilities (Metrics, CsvImporter, AdTemplates, Recommender).
* **Sequence diagram - prediction**: React -> PredictionController -> PredictionService -> MlClient -> FastAPI /predict -> model.joblib -> back; PredictionService saves to `predictions`.
* **Sequence diagram - image analysis**: React uploads file -> CreativeController -> CreativeService -> MlClient (multipart) -> FastAPI (OpenCV + OCR) -> CreativeService stores file and rows.
* **Activity diagram - CSV import**: upload -> check extension/size -> check columns -> validate each row -> import valid rows -> report errors.
