package com.skilltrack.service;

import com.skilltrack.entity.*;
import com.skilltrack.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CareerRoadmapService {

    private final StudentSkillRepository studentSkillRepository;
    private final SkillRepository skillRepository;
    private final CompanyDriveRepository companyDriveRepository;

    // ── Career path definitions ────────────────────────────────────────────────

    public record CareerPath(String name, String icon, String hexColor, List<String> skills, String tagline) {}

    public static final List<CareerPath> ALL_PATHS = List.of(
        new CareerPath("Full Stack Developer",     "🌐", "#6366f1",
            List.of("HTML/CSS", "React", "Java", "SQL", "Git", "Docker"),
            "Frontend + Backend — build complete products end to end"),
        new CareerPath("Backend Developer",        "⚙️", "#059669",
            List.of("Java", "Python", "SQL", "Data Structures", "Algorithms", "Git"),
            "APIs, databases, and scalable server-side architecture"),
        new CareerPath("Frontend Developer",       "🎨", "#f59e0b",
            List.of("HTML/CSS", "React", "Git"),
            "Pixel-perfect UIs with modern JavaScript frameworks"),
        new CareerPath("Data Scientist",           "📊", "#8b5cf6",
            List.of("Python", "SQL", "Machine Learning", "Data Structures", "Algorithms"),
            "Turn raw data into decisions using ML and statistics"),
        new CareerPath("DevOps Engineer",          "🚀", "#ef4444",
            List.of("Linux", "Git", "Docker", "Python", "SQL"),
            "Automate CI/CD, infrastructure, and deployments"),
        new CareerPath("Android Developer",        "📱", "#10b981",
            List.of("Java", "C++", "SQL", "Git"),
            "Build native Android experiences millions of users love"),
        new CareerPath("Competitive Programmer",   "🏆", "#f97316",
            List.of("C++", "Java", "Data Structures", "Algorithms", "Problem Solving"),
            "Ace coding interviews and algorithmic challenges")
    );

    // ── Computed result ────────────────────────────────────────────────────────

    public record SkillStatus(String name, String status, int score, Long skillId) {}

    public record RoadmapResult(
        CareerPath path,
        List<SkillStatus> statuses,
        int readiness,
        int strongCount,
        int improvingCount,
        int missingCount,
        List<CompanyDrive> relatedDrives
    ) {}

    public RoadmapResult compute(Student student, String roleName) {
        CareerPath path = ALL_PATHS.stream()
                .filter(p -> p.name().equals(roleName))
                .findFirst()
                .orElse(ALL_PATHS.get(0));

        List<StudentSkill> tracked = studentSkillRepository
                .findByStudent_IdOrderByProficiencyScoreDesc(student.getId());

        // Map tracked skills by lowercase name for fast lookup
        Map<String, StudentSkill> trackedByName = new HashMap<>();
        for (StudentSkill ss : tracked) {
            trackedByName.put(ss.getSkill().getName().toLowerCase(), ss);
        }

        // Map catalog skill IDs by lowercase name (for "Add" buttons on missing skills)
        Map<String, Long> catalogIds = new HashMap<>();
        for (Skill sk : skillRepository.findAll()) {
            if (sk.isActive()) catalogIds.put(sk.getName().toLowerCase(), sk.getId());
        }

        List<SkillStatus> statuses = new ArrayList<>();
        int strong = 0, improving = 0, missing = 0;

        for (String skillName : path.skills()) {
            String key = skillName.toLowerCase();
            StudentSkill ss = trackedByName.get(key);
            Long catalogId = catalogIds.get(key);

            if (ss != null && ss.getProficiencyScore() >= 65) {
                statuses.add(new SkillStatus(skillName, "STRONG",    ss.getProficiencyScore(), catalogId));
                strong++;
            } else if (ss != null) {
                statuses.add(new SkillStatus(skillName, "IMPROVING", ss.getProficiencyScore(), catalogId));
                improving++;
            } else {
                statuses.add(new SkillStatus(skillName, "MISSING",   0,                        catalogId));
                missing++;
            }
        }

        // Weighted readiness: STRONG = 2 pts, IMPROVING = 1 pt, MISSING = 0
        int maxPts = path.skills().size() * 2;
        int readiness = maxPts > 0 ? Math.min(100, (strong * 2 + improving) * 100 / maxPts) : 0;

        // Drives that need any skill from this path
        Set<String> pathKeys = path.skills().stream()
                .map(String::toLowerCase).collect(Collectors.toSet());
        List<CompanyDrive> related = companyDriveRepository.findAllByOrderByVisitDateAsc().stream()
                .filter(d -> d.getRequiredSkills().stream()
                        .anyMatch(s -> pathKeys.contains(s.getName().toLowerCase())))
                .limit(4)
                .collect(Collectors.toList());

        return new RoadmapResult(path, statuses, readiness, strong, improving, missing, related);
    }
}
