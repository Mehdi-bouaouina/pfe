import pandas as pd
import psycopg2

from getpass import getpass
from sklearn.ensemble import RandomForestClassifier
from sklearn.tree import DecisionTreeClassifier, export_text
from sklearn.model_selection import (
    train_test_split,
    RepeatedStratifiedKFold,
    cross_validate
)
from sklearn.metrics import (
    accuracy_score,
    f1_score,
    recall_score,
    confusion_matrix,
    make_scorer
)

# 1. Load data without modifying the database
conn = psycopg2.connect(
    host="localhost",
    port=5432,
    database="leoni_platform",
    user="postgres",
    password=getpass("PostgreSQL password: ")
)

conn.set_session(readonly=True)

query = """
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
    df = pd.read_sql_query(query, conn)
finally:
    conn.close()

features4 = [
    "assessment_score",
    "compliance_score",
    "transparency_score",
    "cooperation_score"
]

features5 = features4 + ["final_score"]

y = df["sustainability_level"]

labels = ["HIGH", "MEDIUM", "LOW"]

train_idx, test_idx = train_test_split(
    df.index,
    test_size=0.25,
    random_state=42,
    stratify=y
)

def create_rf():
    return RandomForestClassifier(
        n_estimators=200,
        max_depth=5,
        class_weight="balanced",
        random_state=42
    )

def evaluate(name, model, features):
    X = df[features]

    model.fit(
        X.loc[train_idx],
        y.loc[train_idx]
    )

    y_test = y.loc[test_idx]
    pred = model.predict(X.loc[test_idx])

    print("\n", name)
    print("Accuracy:", accuracy_score(y_test, pred))
    print("Macro F1:", f1_score(
        y_test, pred,
        labels=labels,
        average="macro",
        zero_division=0
    ))
    print("Recall LOW:", recall_score(
        y_test, pred,
        labels=["LOW"],
        average="macro",
        zero_division=0
    ))

    print("Confusion matrix:")
    print(confusion_matrix(
        y_test, pred, labels=labels
    ))

    return model


print("\n===== EXPERIMENTAL VALIDATION =====")
print("Total records:", len(df))
print("Training:", len(train_idx))
print("Testing:", len(test_idx))

# E2: Random Forest with five scores
evaluate(
    "E2 - Random Forest with 5 scores",
    create_rf(),
    features5
)

# E3: Random Forest without final score
evaluate(
    "E3 - Random Forest with 4 scores",
    create_rf(),
    features4
)

# E4: Decision Tree with final score
tree = evaluate(
    "E4 - Decision Tree with final score",
    DecisionTreeClassifier(
        max_depth=2,
        random_state=42
    ),
    ["final_score"]
)

print("\nLearned decision thresholds:")
print(export_text(
    tree,
    feature_names=["final_score"]
))

# E4: Decision Tree with five scores
tree5 = evaluate(
    "E4 - Decision Tree with 5 scores",
    DecisionTreeClassifier(
        max_depth=2,
        random_state=42
    ),
    features5
)

print("\nDecision tree with 5 scores:")
print(export_text(
    tree5,
    feature_names=features5
))

# E5: Repeated cross-validation
cv = RepeatedStratifiedKFold(
    n_splits=5,
    n_repeats=20,
    random_state=42
)

scoring = {
    "accuracy": "accuracy",
    "macro_f1": make_scorer(
        f1_score,
        labels=labels,
        average="macro",
        zero_division=0
    ),
    "recall_low": make_scorer(
        recall_score,
        labels=["LOW"],
        average="macro",
        zero_division=0
    )
}

experiments = [
    ("RF - 5 scores", create_rf(), features5),
    ("RF - 4 scores", create_rf(), features4),
    (
        "Decision Tree - final score",
        DecisionTreeClassifier(
            max_depth=2,
            random_state=42
        ),
        ["final_score"]
    ),
    (
        "Decision Tree - 5 scores",
        DecisionTreeClassifier(
            max_depth=2,
            random_state=42
        ),
        features5
    )
]

print("\n===== E5 CROSS-VALIDATION =====")

for name, model, features in experiments:
    results = cross_validate(
        model,
        df[features],
        y,
        cv=cv,
        scoring=scoring
    )

    print("\n", name)

    for metric in scoring:
        values = results["test_" + metric]

        print(
            f"{metric}: "
            f"{values.mean():.4f} "
            f"+/- {values.std():.4f}"
        )

print("\n===== ALL EXPERIMENTS COMPLETED =====")
