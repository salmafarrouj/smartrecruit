"""API du module IA (FastAPI).

Lancement : uvicorn app:app --reload --port 8000
Documentation automatique : http://localhost:8000/docs
"""
import io

import pdfplumber
from fastapi import FastAPI, File, HTTPException, UploadFile
from pydantic import BaseModel

from competences import detecter_competences
from matching import calculer_score

app = FastAPI(title="SmartRecruit - Module IA")

TAILLE_MAX = 5 * 1024 * 1024  # 5 Mo


class DemandeMatching(BaseModel):
    competences_cv: list[str]
    competences_offre: list[str]


@app.get("/health")
def health():
    return {"status": "UP", "module": "IA"}


@app.post("/matching")
def matching(demande: DemandeMatching):
    """Score de correspondance entre les compétences du candidat et celles de l'offre."""
    return calculer_score(demande.competences_cv, demande.competences_offre)


def extraire_texte(contenu: bytes) -> str:
    """Texte de toutes les pages d'un PDF."""
    with pdfplumber.open(io.BytesIO(contenu)) as pdf:
        return "\n".join(page.extract_text() or "" for page in pdf.pages)


@app.post("/analyse")
async def analyse(fichier: UploadFile = File(...)):
    """Lit le CV PDF, en extrait le texte et identifie les compétences."""
    contenu = await fichier.read()
    if len(contenu) > TAILLE_MAX:
        raise HTTPException(status_code=413, detail="Le fichier dépasse 5 Mo")
    if not contenu.startswith(b"%PDF"):
        raise HTTPException(status_code=400, detail="Le fichier n'est pas un PDF")
    try:
        texte = extraire_texte(contenu)
    except Exception as erreur:  # PDF illisible ou protégé
        raise HTTPException(status_code=400, detail="PDF illisible") from erreur
    return {"texte": texte[:20000], "competences": detecter_competences(texte)}
