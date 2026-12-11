# Proposed methodology
1. **Requirements and design**: five modules, three services (React, Spring Boot, FastAPI), one MySQL database.
2. **Data**: ad-click dataset with categorical features (platform, format, objective, age group, device, placement) and numeric time features; target `clicked`. The shipped dataset is synthetic; real public datasets can be substituted.
3. **Cleaning**: drop duplicates and invalid labels; median imputation (numeric), most-frequent imputation (categorical); one-hot encoding with unknown-category handling.
4. **Modelling**: stratified 80/20 split; Random Forest (100 trees, depth 10, min leaf 20, balanced class weights), compared with Logistic Regression and Decision Tree.
5. **Evaluation**: accuracy, precision, recall, F1, ROC-AUC on the held-out test set. Metrics are stored in `metadata.json` and shown in the UI.
6. **Probability calibration**: balanced class weights inflate scores, so predicted probability is mapped back to the original click rate by prior correction: p = s*pi / (s*pi + (1-s)*(1-pi)).
7. **Creative analysis**: OpenCV (size, brightness, contrast, sharpness, saturation), Tesseract OCR (text + text area), rule-based text checks (keywords, CTA, offer, urgency, Flesch reading ease), video frame sampling.
8. **Analytics**: formulas CTR = clicks/impressions x 100; conversion rate = conversions/clicks x 100; CPC = spend/clicks; CPA = spend/conversions; ROAS = revenue/spend; zero denominators give 0.
9. **Security**: BCrypt password hashing, JWT, every query scoped to the logged-in user's id.

# Possible research experiments
Compare models on a real dataset; hyper-parameter tuning with cross-validation; calibration curves; feature importance versus SHAP; effect of class weighting; whether creative features (brightness, text coverage) correlate with actual CTR once you have real campaign data.
