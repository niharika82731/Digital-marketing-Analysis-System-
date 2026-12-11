"""
Trains and compares 3 classifiers, saves the Random Forest pipeline + metadata.

    python train.py                                   # uses ../dataset/ad_clicks_synthetic.csv (SYNTHETIC demo)
    python train.py --data my.csv --target clicked --drop id,timestamp --real

Steps: load -> inspect columns -> clean -> split -> preprocess (impute + one-hot) -> train -> evaluate -> save.
"""
import argparse, json, pathlib, datetime
import joblib, numpy as np, pandas as pd
from sklearn.compose import ColumnTransformer
from sklearn.ensemble import RandomForestClassifier
from sklearn.impute import SimpleImputer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import accuracy_score, precision_score, recall_score, f1_score, roc_auc_score, confusion_matrix
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import OneHotEncoder, StandardScaler
from sklearn.tree import DecisionTreeClassifier

HERE = pathlib.Path(__file__).parent
MODEL_VERSION = "rf-1.0"


def build_preprocessor(num_cols, cat_cols, scale):
    num_steps = [("impute", SimpleImputer(strategy="median"))] + ([("scale", StandardScaler())] if scale else [])
    return ColumnTransformer([
        ("num", Pipeline(num_steps), num_cols),
        ("cat", Pipeline([("impute", SimpleImputer(strategy="most_frequent")),
                          ("onehot", OneHotEncoder(handle_unknown="infrequent_if_exist", max_categories=30))]), cat_cols),
    ])


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--data", default=str(HERE.parent / "dataset" / "ad_clicks_synthetic.csv"))
    ap.add_argument("--target", default="clicked")
    ap.add_argument("--drop", default="", help="comma-separated columns to ignore (ids, timestamps)")
    ap.add_argument("--real", action="store_true", help="mark the dataset as real (default: synthetic)")
    a = ap.parse_args()

    df = pd.read_csv(a.data)
    print("Columns found:", list(df.columns)); print(df.dtypes.to_string()); print("Missing values per column:\n", df.isna().sum().to_string())
    df = df.drop(columns=[c for c in a.drop.split(",") if c], errors="ignore").drop_duplicates()
    df = df[df[a.target].isin([0, 1])]                       # keep only valid labels
    y = df[a.target].astype(int); X = df.drop(columns=[a.target])
    cat_cols = [c for c in X.columns if not pd.api.types.is_numeric_dtype(X[c])]
    num_cols = [c for c in X.columns if c not in cat_cols]
    base_rate = float(y.mean())
    print(f"\nRows={len(df)} features={len(X.columns)} click rate={base_rate:.3f}")

    Xtr, Xte, ytr, yte = train_test_split(X, y, test_size=0.2, random_state=42, stratify=y)
    models = {
        "Random Forest": RandomForestClassifier(n_estimators=100, max_depth=10, min_samples_leaf=20,
                                                class_weight="balanced_subsample", n_jobs=-1, random_state=42),
        "Logistic Regression": LogisticRegression(max_iter=1000, class_weight="balanced"),
        "Decision Tree": DecisionTreeClassifier(max_depth=8, min_samples_leaf=50, class_weight="balanced", random_state=42),
    }
    results, rf_pipe = {}, None
    for name, clf in models.items():
        pipe = Pipeline([("prep", build_preprocessor(num_cols, cat_cols, scale=(name == "Logistic Regression"))), ("model", clf)])
        pipe.fit(Xtr, ytr)
        pred = pipe.predict(Xte); proba = pipe.predict_proba(Xte)[:, 1]
        results[name] = dict(accuracy=accuracy_score(yte, pred), precision=precision_score(yte, pred, zero_division=0),
                             recall=recall_score(yte, pred), f1=f1_score(yte, pred), roc_auc=roc_auc_score(yte, proba))
        print(f"{name:20s}", {k: round(v, 4) for k, v in results[name].items()})
        if name == "Random Forest":
            rf_pipe = pipe; cm = confusion_matrix(yte, pred).tolist()

    # Feature importance: add up the one-hot columns that belong to each original feature.
    names = rf_pipe.named_steps["prep"].get_feature_names_out()
    imp = rf_pipe.named_steps["model"].feature_importances_
    agg = {c: 0.0 for c in X.columns}
    for n, v in zip(names, imp):
        raw = n.split("__", 1)[1]
        owner = next((c for c in sorted(X.columns, key=len, reverse=True) if raw == c or raw.startswith(c + "_")), None)
        if owner: agg[owner] += float(v)
    importances = sorted(([k, round(v, 4)] for k, v in agg.items()), key=lambda t: -t[1])

    features = []
    for c in X.columns:
        if c in cat_cols:
            features.append(dict(name=c, type="categorical", options=[str(v) for v in X[c].value_counts().head(30).index]))
        else:
            features.append(dict(name=c, type="numeric", min=float(X[c].min()), max=float(X[c].max()), default=float(X[c].median())))
    meta = dict(model_version=MODEL_VERSION, algorithm="RandomForestClassifier", target=a.target, features=features,
                base_rate=base_rate, is_synthetic=not a.real, data_source=pathlib.Path(a.data).name,
                rows=int(len(df)), train_rows=int(len(Xtr)), test_rows=int(len(Xte)),
                metrics={k: {m: round(float(v), 4) for m, v in r.items()} for k, r in results.items()},
                confusion_matrix=cm, feature_importance=importances,
                trained_at=datetime.datetime.now().isoformat(timespec="seconds"))
    (HERE / "artifacts").mkdir(exist_ok=True)
    joblib.dump(rf_pipe, HERE / "artifacts" / "model.joblib", compress=3)
    (HERE / "artifacts" / "metadata.json").write_text(json.dumps(meta, indent=2))
    print("\nSaved artifacts/model.joblib and artifacts/metadata.json")


if __name__ == "__main__":
    main()
