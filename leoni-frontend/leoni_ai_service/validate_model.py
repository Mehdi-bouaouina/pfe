import pandas as pd
import joblib
import psycopg2

from pathlib import Path
from getpass import getpass
from sklearn.metrics import (
    accuracy_score,
    classification_report,
    confusion_matrix
)

BASE_DIR = Path(__file__).resolve().parent

# Load the existing trained model
model = joblib.load(BASE_DIR / "model.pkl")
features = joblib.load(BASE_DIR / "features.pkl")

# Read-only database connection
conn = psycopg2.connect(
    host="localhost",
    port=5432,
    database="leoni_platform",
    user="postgres",
    password=getpass("PostgreSQL password: ")
)

conn.set_session(readonly=True)

QUERY = """
SELECT
    assessment_score,
    compliance_score,
    transparency_score,
    cooperation_score,
    final_score,
    sustainability_level
FROM supplier_sustainability
WHERE year_value = 2026
  AND period_label = 'S2_2026'
  AND assessment_score IS NOT NULL
  AND compliance_score IS NOT NULL
  AND transparency_score IS NOT NULL
  AND cooperation_score IS NOT NULL
  AND final_score IS NOT NULL
  AND sustainability_level IS NOT NULL
ORDER BY id;
"""

try:
    df = pd.read_sql_query(QUERY, conn)
finally:
    conn.close()

X = df[features]
y_true = df["sustainability_level"]

# Prediction without retraining
y_pred = model.predict(X)

labels = ["HIGH", "MEDIUM", "LOW"]

print("\n===== MODEL VALIDATION =====")
print("Campaign: S2_2026")
print("Total suppliers:", len(df))

print("\nClass distribution:")
print(y_true.value_counts())

print("\nCorrect predictions:",
      (y_true == y_pred).sum())

print("Incorrect predictions:",
      (y_true != y_pred).sum())

print("\nAccuracy:",
      accuracy_score(y_true, y_pred))

print("\nClassification report:")
print(classification_report(
    y_true,
    y_pred,
    labels=labels,
    zero_division=0
))

print("\nConfusion matrix:")
matrix = confusion_matrix(
    y_true, y_pred, labels=labels
)

print(pd.DataFrame(
    matrix,
    index=["Actual HIGH", "Actual MEDIUM", "Actual LOW"],
    columns=["Pred HIGH", "Pred MEDIUM", "Pred LOW"]
))

print("\n===== VALIDATION COMPLETED =====")
print("\nFull confusion matrix:")
print(pd.DataFrame(
    matrix,
    index=["Actual HIGH", "Actual MEDIUM", "Actual LOW"],
    columns=["Pred HIGH", "Pred MEDIUM", "Pred LOW"]
).to_string())

errors = df.copy()
errors["predicted_level"] = y_pred

errors = errors[
    errors["sustainability_level"] != errors["predicted_level"]
]

print("\nMisclassified suppliers (anonymous):")
print(errors.to_string(index=False))

print("\nPrediction probabilities:")
print(pd.DataFrame(
    model.predict_proba(X.loc[errors.index]),
    columns=model.classes_
).to_string(index=False))