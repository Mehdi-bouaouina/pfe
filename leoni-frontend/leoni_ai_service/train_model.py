import pandas as pd
import joblib
import psycopg2

from sklearn.ensemble import RandomForestClassifier
from sklearn.model_selection import train_test_split
from sklearn.metrics import accuracy_score, classification_report


DB_CONFIG = {
    "host": "localhost",
    "port": 5432,
    "database": "leoni_platform",
    "user": "postgres",
    "password": "Mehdi12345@",
}


QUERY = """
SELECT
    assessment_score,
    compliance_score,
    transparency_score,
    cooperation_score,
    final_score,
    sustainability_level
FROM supplier_sustainability
WHERE assessment_score IS NOT NULL
  AND compliance_score IS NOT NULL
  AND transparency_score IS NOT NULL
  AND cooperation_score IS NOT NULL
  AND final_score IS NOT NULL
  AND sustainability_level IS NOT NULL;
"""


def load_data():
    conn = psycopg2.connect(**DB_CONFIG)
    df = pd.read_sql_query(QUERY, conn)
    conn.close()
    return df


def main():
    df = load_data()

    print("Dataset loaded:")
    print(df.head())
    print("Rows:", len(df))
    print("Levels:")
    print(df["sustainability_level"].value_counts())

    if len(df) < 10:
        raise ValueError("Not enough data to train AI model.")

    features = [
        "assessment_score",
        "compliance_score",
        "transparency_score",
        "cooperation_score",
        "final_score",
    ]

    X = df[features]
    y = df["sustainability_level"]

    stratify_value = y if y.nunique() > 1 else None

    X_train, X_test, y_train, y_test = train_test_split(
        X,
        y,
        test_size=0.25,
        random_state=42,
        stratify=stratify_value,
    )

    model = RandomForestClassifier(
        n_estimators=200,
        random_state=42,
        max_depth=5,
        class_weight="balanced",
    )

    model.fit(X_train, y_train)

    y_pred = model.predict(X_test)

    print("\nAccuracy:", accuracy_score(y_test, y_pred))
    print("\nClassification report:")
    print(classification_report(y_test, y_pred))

    joblib.dump(model, "model.pkl")
    joblib.dump(features, "features.pkl")

    print("\nModel saved successfully:")
    print("- model.pkl")
    print("- features.pkl")


if __name__ == "__main__":
    main()