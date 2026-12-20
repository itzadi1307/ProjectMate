import models.MatchResult;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class SkillMatcher {

    public static final double DEFAULT_MIN_THRESHOLD = 50.0;

    private static final Set<String> RECOGNIZED_TECH = new HashSet<>();

    static {
        String[] techs = {
            // Programming Languages
            "java", "python", "c", "c++", "cpp", "c#", "csharp", "javascript", "js", "typescript", "ts",
            "php", "ruby", "go", "golang", "rust", "kotlin", "swift", "dart", "r", "scala", "perl",
            "shell", "bash", "powershell", "lua", "matlab", "assembly", "sql", "plsql", "pl/sql",
            "html", "html5", "css", "css3", "sass", "scss", "less",
            
            // Web & Frontend Frameworks/Libraries
            "react", "react.js", "reactjs", "next.js", "nextjs", "vue", "vue.js", "vuejs",
            "angular", "angularjs", "svelte", "sveltekit", "redux", "mobx", "jquery",
            "bootstrap", "tailwind", "tailwindcss", "tailwind css", "material ui", "mui",
            "chakra ui", "ant design", "vite", "webpack", "babel", "three.js", "threejs",
            "webgl", "ui/ux", "figma", "adobe xd",

            // Backend & Server Frameworks
            "node", "node.js", "nodejs", "express", "express.js", "expressjs", "nest.js", "nestjs",
            "django", "flask", "fastapi", "spring", "spring boot", "springboot", "hibernate",
            "asp.net", ".net", "dotnet", "laravel", "codeigniter", "symfony", "ruby on rails", "rails",
            "gin", "fiber", "django rest framework", "drf",

            // Databases & Storage
            "mysql", "postgresql", "postgres", "sqlite", "mongodb", "mongo", "redis", "oracle",
            "sql server", "mssql", "mariadb", "cassandra", "neo4j", "dynamodb", "couchdb",
            "elasticsearch", "firebase", "firestore", "supabase", "prisma",

            // Cloud, DevOps & Tools
            "git", "github", "gitlab", "bitbucket", "docker", "kubernetes", "k8s", "aws",
            "amazon web services", "azure", "gcp", "google cloud", "google cloud platform",
            "linux", "ubuntu", "debian", "unix", "jenkins", "ci/cd", "github actions",
            "terraform", "ansible", "nginx", "apache", "postman", "rest", "rest api",
            "restful api", "restful", "graphql", "microservices", "kafka", "rabbitmq",

            // AI / ML / Data Science
            "machine learning", "ml", "deep learning", "dl", "artificial intelligence", "ai",
            "data science", "data analytics", "data analysis", "nlp", "natural language processing",
            "computer vision", "cv", "opencv", "generative ai", "genai", "llm",
            "tensorflow", "pytorch", "keras", "scikit-learn", "sklearn", "pandas", "numpy",
            "scipy", "matplotlib", "seaborn", "tableau", "power bi", "powerbi", "hadoop",
            "spark", "pyspark", "big data", "data structures", "algorithms", "dsa",

            // Mobile & Hardware & IoT
            "android", "android studio", "ios", "flutter", "react native", "reactnative", "swiftui",
            "embedded systems", "embedded", "iot", "internet of things", "arduino", "raspberry pi",
            "robotics", "sensors", "gps", "gsm", "microcontrollers", "esp32", "esp8266", "plc",

            // Cybersecurity & Blockchain
            "cybersecurity", "cyber security", "ethical hacking", "cryptography", "network security",
            "blockchain", "web3", "smart contracts", "solidity", "ethereum"
        };
        for (String t : techs) {
            RECOGNIZED_TECH.add(normalize(t));
        }
    }

    private static String normalize(String skill) {
        if (skill == null) return "";
        return skill.trim().toLowerCase().replaceAll("\\s+", " ");
    }

    /**
     * Checks if a skill is an existing recognized technology.
     */
    public static boolean isRecognizedTechnology(String skill) {
        if (skill == null || skill.trim().isEmpty()) return false;
        String n = normalize(skill);
        return RECOGNIZED_TECH.contains(n);
    }

    /**
     * Returns any skills in the CSV list that are not recognized technologies.
     */
    public static List<String> getUnrecognizedSkills(String skillsCsv) {
        List<String> list = parseSkills(skillsCsv);
        List<String> unrecognized = new ArrayList<>();
        for (String s : list) {
            if (!isRecognizedTechnology(s)) {
                unrecognized.add(s);
            }
        }
        return unrecognized;
    }

    /**
     * Validates skills and throws an exception if any unknown technology is present.
     */
    public static void validateSkills(String skillsCsv) throws IllegalArgumentException {
        List<String> unrecognized = getUnrecognizedSkills(skillsCsv);
        if (!unrecognized.isEmpty()) {
            throw new IllegalArgumentException("Couldn't recognize this technology: " + String.join(", ", unrecognized));
        }
    }

    /**
     * Parse comma-separated string into a list of normalized, unique skills.
     */
    public static List<String> parseSkills(String skillsCsv) {
        if (skillsCsv == null || skillsCsv.trim().isEmpty()) {
            return new ArrayList<>();
        }
        Set<String> uniqueSkills = new LinkedHashSet<>();
        String[] tokens = skillsCsv.split(",");
        for (String token : tokens) {
            String trimmed = token.trim();
            if (!trimmed.isEmpty()) {
                uniqueSkills.add(trimmed);
            }
        }
        return new ArrayList<>(uniqueSkills);
    }

    /**
     * Calculate skill match result comparing student's skills against required skills.
     */
    public static MatchResult calculateMatch(String studentSkillsCsv, String requiredSkillsCsv, double minThreshold) {
        List<String> requiredSkills = parseSkills(requiredSkillsCsv);
        List<String> studentSkills = parseSkills(studentSkillsCsv);

        if (requiredSkills.isEmpty()) {
            // If project has no specified required skills, 100% match by default
            return new MatchResult(100.0, new ArrayList<>(), new ArrayList<>(), 0, true);
        }

        List<String> matchingSkills = new ArrayList<>();
        List<String> missingSkills = new ArrayList<>();

        for (String reqSkill : requiredSkills) {
            boolean found = false;
            for (String studSkill : studentSkills) {
                if (reqSkill.equalsIgnoreCase(studSkill)) {
                    found = true;
                    break;
                }
            }
            if (found) {
                matchingSkills.add(reqSkill);
            } else {
                missingSkills.add(reqSkill);
            }
        }

        int totalReq = requiredSkills.size();
        int matchedCount = matchingSkills.size();
        double percentage = ((double) matchedCount / totalReq) * 100.0;

        boolean eligible = percentage >= minThreshold;

        return new MatchResult(percentage, matchingSkills, missingSkills, totalReq, eligible);
    }

    public static MatchResult calculateMatch(String studentSkillsCsv, String requiredSkillsCsv) {
        return calculateMatch(studentSkillsCsv, requiredSkillsCsv, DEFAULT_MIN_THRESHOLD);
    }

    /**
     * Revalidate if a student is eligible for a project based on minimum threshold.
     */
    public static boolean isEligible(String studentSkillsCsv, String requiredSkillsCsv, double minThreshold) {
        MatchResult result = calculateMatch(studentSkillsCsv, requiredSkillsCsv, minThreshold);
        return result.isEligible();
    }

    /**
     * 1. Skill Gap Detection: Detects only the skills the project creator lacks compared to required skills.
     */
    public static List<String> detectCreatorSkillGap(String creatorSkillsCsv, String requiredSkillsCsv) {
        List<String> required = parseSkills(requiredSkillsCsv);
        List<String> creator = parseSkills(creatorSkillsCsv);
        List<String> gap = new ArrayList<>();

        for (String req : required) {
            boolean has = creator.stream().anyMatch(c -> c.equalsIgnoreCase(req));
            if (!has) {
                gap.add(req);
            }
        }
        return gap;
    }

    /**
     * 3. Automatic Skill Coverage: Computes required skills covered by any member of the team.
     */
    public static List<String> calculateCoveredSkills(String requiredSkillsCsv, List<String> memberSkillsCsvList) {
        List<String> required = parseSkills(requiredSkillsCsv);
        Set<String> allMemberSkills = new HashSet<>();
        if (memberSkillsCsvList != null) {
            for (String csv : memberSkillsCsvList) {
                for (String s : parseSkills(csv)) {
                    allMemberSkills.add(s.trim().toLowerCase());
                }
            }
        }

        List<String> covered = new ArrayList<>();
        for (String req : required) {
            if (allMemberSkills.contains(req.trim().toLowerCase())) {
                covered.add(req);
            }
        }
        return covered;
    }

    /**
     * 3. Automatic Skill Coverage: Computes remaining skills needed not yet covered by the team.
     */
    public static List<String> calculateRemainingSkills(String requiredSkillsCsv, List<String> memberSkillsCsvList) {
        List<String> required = parseSkills(requiredSkillsCsv);
        List<String> covered = calculateCoveredSkills(requiredSkillsCsv, memberSkillsCsvList);
        List<String> remaining = new ArrayList<>();

        for (String req : required) {
            boolean isCovered = covered.stream().anyMatch(c -> c.equalsIgnoreCase(req));
            if (!isCovered) {
                remaining.add(req);
            }
        }
        return remaining;
    }
}
