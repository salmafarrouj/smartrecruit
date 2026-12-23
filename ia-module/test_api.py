"""Tests de l'API du module IA (sprint 7)."""
from fastapi.testclient import TestClient

from app import app

client = TestClient(app)


def test_health():
    assert client.get("/health").json()["status"] == "UP"


def test_matching():
    reponse = client.post("/matching", json={"competences_cv": ["Java"], "competences_offre": ["Java", "Docker"]})
    assert reponse.json()["score"] == 50.0


def test_analyse_refuse_un_fichier_qui_n_est_pas_un_pdf():
    reponse = client.post("/analyse", files={"fichier": ("cv.txt", b"bonjour", "text/plain")})
    assert reponse.status_code == 400
