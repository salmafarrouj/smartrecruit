"""API du module IA (FastAPI).

Lancement : uvicorn app:app --reload --port 8000
Documentation automatique : http://localhost:8000/docs
"""
from fastapi import FastAPI
from pydantic import BaseModel

from matching import calculer_score

app = FastAPI(title="SmartRecruit - Module IA")


class DemandeMatching(BaseModel):
    competences_cv: list[str]
    competences_offre: list[str]


@app.get("/health")
def health():
    return {"status": "UP", "module": "IA"}


@app.post("/matching")
def matching(demande: DemandeMatching):
    return calculer_score(demande.competences_cv, demande.competences_offre)


# Sprint 7 : endpoint /analyse qui reçoit le CV PDF,
# extrait le texte (pdfplumber) et identifie les compétences.
