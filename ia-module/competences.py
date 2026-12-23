"""Référentiel des compétences techniques et détection dans le texte d'un CV.

Le même référentiel est utilisé par le back-end Java (CompetencesReferentiel) quand
le module IA n'est pas joignable : les deux donnent le même résultat.
"""
import re

# Nom affiché -> variantes reconnues (en minuscules)
REFERENTIEL = {
    "Java": ["java"],
    "Spring Boot": ["spring boot", "springboot", "spring-boot"],
    "Spring": ["spring"],
    "Hibernate": ["hibernate"],
    "JPA": ["jpa"],
    "Python": ["python"],
    "Django": ["django"],
    "Flask": ["flask"],
    "FastAPI": ["fastapi"],
    "JavaScript": ["javascript", "js"],
    "TypeScript": ["typescript"],
    "React": ["react", "reactjs", "react.js"],
    "Angular": ["angular"],
    "Vue.js": ["vue.js", "vuejs", "vue"],
    "Node.js": ["node.js", "nodejs", "node"],
    "HTML": ["html", "html5"],
    "CSS": ["css", "css3"],
    "PHP": ["php"],
    "Laravel": ["laravel"],
    "Symfony": ["symfony"],
    "C#": ["c#"],
    ".NET": [".net", "dotnet"],
    "C++": ["c++"],
    "Kotlin": ["kotlin"],
    "Swift": ["swift"],
    "Flutter": ["flutter"],
    "Dart": ["dart"],
    "SQL": ["sql"],
    "MySQL": ["mysql"],
    "PostgreSQL": ["postgresql", "postgres"],
    "MongoDB": ["mongodb", "mongo"],
    "Oracle": ["oracle"],
    "Redis": ["redis"],
    "Docker": ["docker"],
    "Kubernetes": ["kubernetes", "k8s"],
    "Git": ["git"],
    "GitHub": ["github"],
    "GitLab": ["gitlab"],
    "Jenkins": ["jenkins"],
    "CI/CD": ["ci/cd", "cicd"],
    "Azure": ["azure"],
    "AWS": ["aws"],
    "GCP": ["gcp", "google cloud"],
    "Linux": ["linux"],
    "Terraform": ["terraform"],
    "Ansible": ["ansible"],
    "Maven": ["maven"],
    "Gradle": ["gradle"],
    "JUnit": ["junit"],
    "Selenium": ["selenium"],
    "REST": ["rest", "api rest", "rest api", "restful"],
    "Microservices": ["microservices", "microservice", "micro-services"],
    "Agile": ["agile"],
    "Scrum": ["scrum"],
    "Jira": ["jira"],
    "UML": ["uml"],
    "Machine Learning": ["machine learning"],
    "Deep Learning": ["deep learning"],
    "TensorFlow": ["tensorflow"],
    "PyTorch": ["pytorch"],
    "Pandas": ["pandas"],
    "NumPy": ["numpy"],
    "Power BI": ["power bi", "powerbi"],
    "Excel": ["excel"],
    "SAP": ["sap"],
    "Figma": ["figma"],
}

# Variante -> clé canonique (nom affiché en minuscules)
_ALIAS = {variante: nom.lower() for nom, variantes in REFERENTIEL.items() for variante in variantes}

# Une variante est reconnue seulement si elle forme un mot entier (« java » ne correspond pas à « javascript »)
_MOTIFS = {
    nom: [re.compile(r"(?<![a-z0-9+#.])" + re.escape(v) + r"(?![a-z0-9+#])") for v in variantes]
    for nom, variantes in REFERENTIEL.items()
}


def normaliser_competence(nom):
    """Clé de comparaison : minuscules, espaces simplifiés, synonymes regroupés (JS -> javascript)."""
    if not nom:
        return ""
    cle = " ".join(nom.strip().lower().split())
    return _ALIAS.get(cle, cle)


def detecter_competences(texte):
    """Compétences du référentiel présentes dans le texte, par ordre alphabétique."""
    if not texte:
        return []
    bas = " ".join(texte.lower().split())
    return sorted(nom for nom, motifs in _MOTIFS.items() if any(m.search(bas) for m in motifs))
