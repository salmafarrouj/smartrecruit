// Données de démonstration : elles seront remplacées par les appels à l'API Spring Boot.

export const COMPTES_DEMO = [
  { email: 'candidat@demo.ma', motDePasse: 'demo', role: 'CANDIDAT', nom: 'Yassine Amrani' },
  { email: 'recruteur@demo.ma', motDePasse: 'demo', role: 'RECRUTEUR', nom: 'Nadia Bennani' },
  { email: 'admin@demo.ma', motDePasse: 'demo', role: 'ADMIN', nom: 'Administrateur' },
]

export const TYPES_CONTRAT = ['CDI', 'CDD', 'STAGE', 'ALTERNANCE', 'FREELANCE']

export const STATUTS = {
  EN_ATTENTE: 'En attente',
  EN_COURS_ANALYSE: "En cours d'analyse",
  PRESELECTIONNEE: 'Présélectionnée',
  ENTRETIEN: 'Entretien',
  ACCEPTEE: 'Acceptée',
  REFUSEE: 'Refusée',
}

export const OFFRES = [
  {
    id: 1,
    titre: 'Développeur Java / Spring Boot',
    entreprise: 'Atlas Digital',
    localisation: 'Casablanca',
    typeContrat: 'CDI',
    experienceRequise: 2,
    datePublication: '2026-12-01',
    dateLimite: '2027-01-15',
    competences: ['Java', 'Spring Boot', 'SQL', 'Docker'],
    description:
      "Rejoignez notre équipe pour développer des API REST pour nos clients du secteur bancaire. Vous participerez à la conception, au développement et aux tests des services.",
  },
  {
    id: 2,
    titre: 'Développeuse Front-end React',
    entreprise: 'NovaSoft',
    localisation: 'Rabat',
    typeContrat: 'CDI',
    experienceRequise: 1,
    datePublication: '2026-12-05',
    dateLimite: '2027-01-20',
    competences: ['React', 'JavaScript', 'HTML', 'CSS'],
    description:
      "Vous réaliserez les interfaces de nos applications web, en lien avec l'équipe design et les développeurs back-end.",
  },
  {
    id: 3,
    titre: 'Stage PFE – Data / Intelligence artificielle',
    entreprise: 'DataMaroc',
    localisation: 'Casablanca',
    typeContrat: 'STAGE',
    experienceRequise: 0,
    datePublication: '2026-12-08',
    dateLimite: '2027-02-01',
    competences: ['Python', 'Machine Learning', 'SQL'],
    description:
      "Stage de 6 mois pour concevoir un modèle de recommandation et l'intégrer dans une application existante.",
  },
  {
    id: 4,
    titre: 'Ingénieur DevOps',
    entreprise: 'CloudNord',
    localisation: 'Tanger',
    typeContrat: 'CDD',
    experienceRequise: 3,
    datePublication: '2026-11-28',
    dateLimite: '2027-01-10',
    competences: ['Docker', 'Kubernetes', 'CI/CD', 'Linux'],
    description:
      "Mise en place des pipelines d'intégration et de déploiement continus, et supervision de l'infrastructure.",
  },
  {
    id: 5,
    titre: 'Développeur Full-stack (alternance)',
    entreprise: 'Atlas Digital',
    localisation: 'Marrakech',
    typeContrat: 'ALTERNANCE',
    experienceRequise: 0,
    datePublication: '2026-12-10',
    dateLimite: '2027-02-15',
    competences: ['Java', 'React', 'Git'],
    description:
      "Alternance d'un an pour participer au développement complet d'une plateforme interne, du back-end au front-end.",
  },
]

export const PROFIL_CANDIDAT = {
  nom: 'Yassine Amrani',
  email: 'candidat@demo.ma',
  telephone: '06 12 34 56 78',
  ville: 'Casablanca',
  niveauEtude: 'Bac+5',
  formation: "Ingénieur informatique – EMSI",
  anneesExperience: 1,
  competences: ['Java', 'Spring Boot', 'SQL', 'Git', 'React'],
  cv: 'CV_Yassine_Amrani.pdf',
}

export const CANDIDATURES_CANDIDAT = [
  { id: 101, offreId: 1, datePostulation: '2026-12-03', statut: 'PRESELECTIONNEE' },
  { id: 102, offreId: 2, datePostulation: '2026-12-06', statut: 'EN_ATTENTE' },
  { id: 103, offreId: 4, datePostulation: '2026-11-30', statut: 'REFUSEE' },
]

export const CANDIDATURES_RECUES = [
  {
    id: 201, offreId: 1, candidat: 'Yassine Amrani', datePostulation: '2026-12-03', statut: 'PRESELECTIONNEE',
    score: 75, correspondantes: ['Java', 'Spring Boot', 'SQL'], manquantes: ['Docker'],
  },
  {
    id: 202, offreId: 1, candidat: 'Salma Idrissi', datePostulation: '2026-12-04', statut: 'EN_ATTENTE',
    score: 100, correspondantes: ['Java', 'Spring Boot', 'SQL', 'Docker'], manquantes: [],
  },
  {
    id: 203, offreId: 1, candidat: 'Omar Tazi', datePostulation: '2026-12-05', statut: 'EN_ATTENTE',
    score: 50, correspondantes: ['Java', 'SQL'], manquantes: ['Spring Boot', 'Docker'],
  },
  {
    id: 204, offreId: 5, candidat: 'Imane Chraibi', datePostulation: '2026-12-11', statut: 'ENTRETIEN',
    score: 67, correspondantes: ['Java', 'Git'], manquantes: ['React'],
  },
]

export const UTILISATEURS = [
  { id: 1, nom: 'Yassine Amrani', email: 'candidat@demo.ma', role: 'CANDIDAT', actif: true, dateCreation: '2026-11-20' },
  { id: 2, nom: 'Nadia Bennani', email: 'recruteur@demo.ma', role: 'RECRUTEUR', actif: true, dateCreation: '2026-11-18' },
  { id: 3, nom: 'Salma Idrissi', email: 'salma.idrissi@mail.ma', role: 'CANDIDAT', actif: true, dateCreation: '2026-12-02' },
  { id: 4, nom: 'Omar Tazi', email: 'omar.tazi@mail.ma', role: 'CANDIDAT', actif: false, dateCreation: '2026-12-04' },
  { id: 5, nom: 'Karim Alaoui', email: 'k.alaoui@cloudnord.ma', role: 'RECRUTEUR', actif: true, dateCreation: '2026-11-25' },
]

export function trouverOffre(id) {
  return OFFRES.find((o) => o.id === Number(id))
}
