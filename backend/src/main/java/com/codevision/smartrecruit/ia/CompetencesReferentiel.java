package com.codevision.smartrecruit.ia;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Référentiel des compétences techniques (identique à ia-module/competences.py)
 * et détection des compétences dans le texte d'un CV (AB#31).
 */
public final class CompetencesReferentiel {

    /** Nom affiché -> variantes reconnues (en minuscules). */
    public static final Map<String, List<String>> REFERENTIEL = Map.ofEntries(
            Map.entry("Java", List.of("java")),
            Map.entry("Spring Boot", List.of("spring boot", "springboot", "spring-boot")),
            Map.entry("Spring", List.of("spring")),
            Map.entry("Hibernate", List.of("hibernate")),
            Map.entry("JPA", List.of("jpa")),
            Map.entry("Python", List.of("python")),
            Map.entry("Django", List.of("django")),
            Map.entry("Flask", List.of("flask")),
            Map.entry("FastAPI", List.of("fastapi")),
            Map.entry("JavaScript", List.of("javascript", "js")),
            Map.entry("TypeScript", List.of("typescript")),
            Map.entry("React", List.of("react", "reactjs", "react.js")),
            Map.entry("Angular", List.of("angular")),
            Map.entry("Vue.js", List.of("vue.js", "vuejs", "vue")),
            Map.entry("Node.js", List.of("node.js", "nodejs", "node")),
            Map.entry("HTML", List.of("html", "html5")),
            Map.entry("CSS", List.of("css", "css3")),
            Map.entry("PHP", List.of("php")),
            Map.entry("Laravel", List.of("laravel")),
            Map.entry("Symfony", List.of("symfony")),
            Map.entry("C#", List.of("c#")),
            Map.entry(".NET", List.of(".net", "dotnet")),
            Map.entry("C++", List.of("c++")),
            Map.entry("Kotlin", List.of("kotlin")),
            Map.entry("Swift", List.of("swift")),
            Map.entry("Flutter", List.of("flutter")),
            Map.entry("Dart", List.of("dart")),
            Map.entry("SQL", List.of("sql")),
            Map.entry("MySQL", List.of("mysql")),
            Map.entry("PostgreSQL", List.of("postgresql", "postgres")),
            Map.entry("MongoDB", List.of("mongodb", "mongo")),
            Map.entry("Oracle", List.of("oracle")),
            Map.entry("Redis", List.of("redis")),
            Map.entry("Docker", List.of("docker")),
            Map.entry("Kubernetes", List.of("kubernetes", "k8s")),
            Map.entry("Git", List.of("git")),
            Map.entry("GitHub", List.of("github")),
            Map.entry("GitLab", List.of("gitlab")),
            Map.entry("Jenkins", List.of("jenkins")),
            Map.entry("CI/CD", List.of("ci/cd", "cicd")),
            Map.entry("Azure", List.of("azure")),
            Map.entry("AWS", List.of("aws")),
            Map.entry("GCP", List.of("gcp", "google cloud")),
            Map.entry("Linux", List.of("linux")),
            Map.entry("Terraform", List.of("terraform")),
            Map.entry("Ansible", List.of("ansible")),
            Map.entry("Maven", List.of("maven")),
            Map.entry("Gradle", List.of("gradle")),
            Map.entry("JUnit", List.of("junit")),
            Map.entry("Selenium", List.of("selenium")),
            Map.entry("REST", List.of("rest", "api rest", "rest api", "restful")),
            Map.entry("Microservices", List.of("microservices", "microservice", "micro-services")),
            Map.entry("Agile", List.of("agile")),
            Map.entry("Scrum", List.of("scrum")),
            Map.entry("Jira", List.of("jira")),
            Map.entry("UML", List.of("uml")),
            Map.entry("Machine Learning", List.of("machine learning")),
            Map.entry("Deep Learning", List.of("deep learning")),
            Map.entry("TensorFlow", List.of("tensorflow")),
            Map.entry("PyTorch", List.of("pytorch")),
            Map.entry("Pandas", List.of("pandas")),
            Map.entry("NumPy", List.of("numpy")),
            Map.entry("Power BI", List.of("power bi", "powerbi")),
            Map.entry("Excel", List.of("excel")),
            Map.entry("SAP", List.of("sap")),
            Map.entry("Figma", List.of("figma"))
    );

    private static final Map<String, String> ALIAS = new HashMap<>();
    private static final Map<String, List<Pattern>> MOTIFS = new HashMap<>();

    static {
        REFERENTIEL.forEach((nom, variantes) -> {
            List<Pattern> motifs = new ArrayList<>();
            for (String variante : variantes) {
                ALIAS.put(variante, nom.toLowerCase(Locale.ROOT));
                // Mot entier uniquement : « java » ne correspond pas à « javascript »
                motifs.add(Pattern.compile("(?<![a-z0-9+#.])" + Pattern.quote(variante) + "(?![a-z0-9+#])"));
            }
            MOTIFS.put(nom, motifs);
        });
    }

    private CompetencesReferentiel() {
    }

    /** Clé de comparaison : minuscules, espaces simplifiés, synonymes regroupés (JS -> javascript). */
    public static String normaliser(String nom) {
        if (nom == null) {
            return "";
        }
        String cle = nom.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        return ALIAS.getOrDefault(cle, cle);
    }

    /** Compétences du référentiel présentes dans le texte, par ordre alphabétique. */
    public static List<String> detecter(String texte) {
        if (texte == null || texte.isBlank()) {
            return List.of();
        }
        String bas = texte.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        List<String> trouvees = new ArrayList<>();
        MOTIFS.forEach((nom, motifs) -> {
            if (motifs.stream().anyMatch(m -> m.matcher(bas).find())) {
                trouvees.add(nom);
            }
        });
        trouvees.sort(Comparator.naturalOrder());
        return trouvees;
    }
}
