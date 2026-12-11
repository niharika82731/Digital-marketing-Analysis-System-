"""
Creates a SYNTHETIC ad-click dataset (dataset/ad_clicks_synthetic.csv).
It is generated from hand-written rules plus random noise, so it is NOT real-world data.
Use it for demos only. To train on a real dataset, see ml-service/train.py --data.
"""
import numpy as np, pandas as pd, pathlib

rng = np.random.default_rng(42)
N = 40000
platform = rng.choice(["Instagram", "Facebook", "Google Ads", "YouTube"], N, p=[.3, .3, .25, .15])
ad_format = rng.choice(["Image", "Video", "Carousel", "Text"], N, p=[.4, .3, .2, .1])
objective = rng.choice(["Awareness", "Traffic", "Conversions", "Engagement"], N)
age_group = rng.choice(["18-24", "25-34", "35-44", "45-54", "55+"], N, p=[.25, .3, .2, .15, .1])
device = rng.choice(["Mobile", "Desktop", "Tablet"], N, p=[.65, .27, .08])
placement = rng.choice(["Feed", "Stories", "Search Results", "Sidebar", "In-Stream"], N, p=[.35, .2, .2, .1, .15])
hour = rng.integers(0, 24, N)
dow = rng.integers(0, 7, N)

# Hand-written "true" effects (log-odds). The model must rediscover them from data.
z = np.full(N, -2.3)
z += pd.Series(platform).map({"Instagram": .25, "Facebook": 0, "Google Ads": .45, "YouTube": -.2}).values
z += pd.Series(ad_format).map({"Image": 0, "Video": .2, "Carousel": .3, "Text": -.25}).values
z += pd.Series(objective).map({"Awareness": -.2, "Traffic": .25, "Conversions": .1, "Engagement": .15}).values
z += pd.Series(age_group).map({"18-24": .3, "25-34": .2, "35-44": 0, "45-54": -.15, "55+": -.3}).values
z += pd.Series(device).map({"Mobile": .2, "Desktop": 0, "Tablet": -.1}).values
z += pd.Series(placement).map({"Feed": 0, "Stories": .3, "Search Results": .4, "Sidebar": -.3, "In-Stream": -.1}).values
z += np.where((hour >= 18) & (hour <= 22), .25, 0) + np.where(dow >= 5, .1, 0)
z += rng.normal(0, .6, N)  # unexplained randomness
clicked = (rng.random(N) < 1 / (1 + np.exp(-z))).astype(int)

df = pd.DataFrame(dict(platform=platform, ad_format=ad_format, objective=objective, age_group=age_group,
                       device_type=device, placement=placement, hour_of_day=hour, day_of_week=dow, clicked=clicked))
# Insert ~2% missing values so the cleaning step has something real to do.
for col in ["device_type", "placement", "hour_of_day"]:
    df.loc[rng.random(N) < .02, col] = np.nan
out = pathlib.Path(__file__).parent / "ad_clicks_synthetic.csv"
df.to_csv(out, index=False)
print(f"Wrote {out} rows={N} click_rate={clicked.mean():.3f} (SYNTHETIC)")
