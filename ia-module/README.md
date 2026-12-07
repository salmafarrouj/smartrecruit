# Module IA – Python

Analyse des CV et calcul du score de matching (sprint 7).

## Fichiers

- `matching.py` : calcul du score (compétences correspondantes / compétences demandées). Exemple : 3 sur 4 → 75 %.
- `app.py` : API FastAPI appelée par le back-end Spring Boot.
- `requirements.txt` : dépendances Python.

## Lancer le module

```bash
python -m venv venv
venv\Scripts\activate          # Windows (Linux/Mac : source venv/bin/activate)
pip install -r requirements.txt
uvicorn app:app --reload --port 8000
```

Tester : http://localhost:8000/docs

## À faire (sprint 7)

1. Extraire le texte d'un CV PDF (pdfplumber).
2. Identifier les compétences (Java, Python, React, etc.).
3. Renvoyer le score avec les compétences correspondantes et manquantes.
