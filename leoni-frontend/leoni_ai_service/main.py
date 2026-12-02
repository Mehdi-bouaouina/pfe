from fastapi import FastAPI
from pydantic import BaseModel
import joblib
import pandas as pd

app = FastAPI(title="LEONI Sustainability AI Service")

model = joblib.load("model.pkl")
features = joblib.load("features.pkl")


class SupplierScores(BaseModel):
    assessment_score: float
    compliance_score: float
    transparency_score: float
    cooperation_score: float
    final_score: float


def build_recommendation(prediction: str, final_score: float) -> str:
    if prediction == "HIGH":
        return "Recommended sustainable supplier with strong overall performance."

    if prediction == "MEDIUM":
        return "Supplier requires sustainability improvement and follow-up actions."

    return "Risky supplier requiring urgent sustainability review."


@app.get("/")
def health_check():
    return {
        "status": "AI service is running",
        "model": "RandomForestClassifier"
    }


@app.post("/predict")
def predict(scores: SupplierScores):
    input_df = pd.DataFrame([{
        "assessment_score": scores.assessment_score,
        "compliance_score": scores.compliance_score,
        "transparency_score": scores.transparency_score,
        "cooperation_score": scores.cooperation_score,
        "final_score": scores.final_score,
    }])

    prediction = model.predict(input_df[features])[0]
    probabilities = model.predict_proba(input_df[features])[0]

    classes = list(model.classes_)
    probability_map = {
        classes[i]: round(float(probabilities[i]), 4)
        for i in range(len(classes))
    }

    confidence = round(max(probabilities) * 100, 2)

    return {
        "prediction": prediction,
        "confidence": confidence,
        "probabilities": probability_map,
        "recommendation": build_recommendation(prediction, scores.final_score)
    }