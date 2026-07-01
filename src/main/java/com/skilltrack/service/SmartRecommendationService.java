package com.skilltrack.service;

import com.skilltrack.entity.*;
import com.skilltrack.enums.DriveStatus;
import com.skilltrack.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SmartRecommendationService {

    private final RecommendationRepository recommendationRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final CompanyDriveRepository companyDriveRepository;

    @Transactional
    public List<Recommendation> refresh(Student student) {
        recommendationRepository.deleteByStudent_Id(student.getId());

        List<Recommendation> recs = new ArrayList<>();
        List<StudentSkill> skills = studentSkillRepository.findByStudent_IdOrderByProficiencyScoreDesc(student.getId());
        Set<Long> trackedSkillIds = skills.stream().map(ss -> ss.getSkill().getId()).collect(Collectors.toSet());
        List<CompanyDrive> drives = companyDriveRepository.findAllByOrderByVisitDateAsc();

        boolean hasLeetcode   = notBlank(student.getLeetcodeUsername());
        boolean hasGithub     = notBlank(student.getGithubUsername());
        boolean hasHackerrank = notBlank(student.getHackerrankUsername());
        boolean hasCodechef   = notBlank(student.getCodechefUsername());

        // ── Platform connection recommendations ──────────────────────────────
        if (!hasLeetcode) {
            recs.add(build(student, null, "PRACTICE", "HIGH",
                "Connect LeetCode to track DSA progress",
                "LeetCode is the gold standard for Data Structures & Algorithms. Connect your account to auto-import your solved problems and get DSA skills tracked automatically.",
                "/student/skills"));
        }
        if (!hasGithub) {
            recs.add(build(student, null, "PRACTICE", "MEDIUM",
                "Connect GitHub to showcase your projects",
                "Recruiters check GitHub during placements. Connect your account to track public repos, detect your top language, and get your Git skill verified automatically.",
                "/student/skills"));
        }
        if (!hasHackerrank) {
            recs.add(build(student, null, "PRACTICE", "MEDIUM",
                "Connect HackerRank to import your badges",
                "HackerRank badges are industry-recognized certifications. Connect your account to import Python, Java, SQL, and Algorithms badges into your skill profile.",
                "/student/skills"));
        }
        if (!hasCodechef) {
            recs.add(build(student, null, "PRACTICE", "LOW",
                "Connect CodeChef to track competitive rating",
                "Your CodeChef rating shows companies your competitive programming level. Connect to sync your rating, stars, and problems solved.",
                "/student/skills"));
        }

        // ── Skill gaps vs active placement drives ────────────────────────────
        Set<String> seen = new HashSet<>();
        for (CompanyDrive drive : drives) {
            if (drive.getStatus() == DriveStatus.UPCOMING || drive.getStatus() == DriveStatus.OPEN) {
                for (Skill req : drive.getRequiredSkills()) {
                    if (!trackedSkillIds.contains(req.getId())) {
                        String key = req.getId() + "|" + drive.getCompanyName();
                        if (seen.add(key)) {
                            String role = drive.getJobRole() != null ? drive.getJobRole() : "placement";
                            recs.add(build(student, req, "CAREER", "HIGH",
                                "Learn " + req.getName() + " for " + drive.getCompanyName(),
                                drive.getCompanyName() + " (" + role + ") requires " + req.getName() + ". This skill is missing from your profile — add it now to improve your eligibility.",
                                "/student/skills"));
                        }
                    }
                }
            }
        }

        // ── Improve low-proficiency tracked skills ───────────────────────────
        for (StudentSkill ss : skills) {
            if (ss.getProficiencyScore() < 50) {
                recs.add(build(student, ss.getSkill(), "PRACTICE", "MEDIUM",
                    "Boost your " + ss.getSkill().getName() + " score",
                    "Your " + ss.getSkill().getName() + " proficiency is " + ss.getProficiencyScore() + "/100. Practice more to reach Intermediate (65+) and improve your overall skill score.",
                    "/student/resources"));
            }
        }

        // ── Assessment recommendation ─────────────────────────────────────────
        if (student.getCompletedAssessments() == 0) {
            recs.add(build(student, null, "ASSESSMENT", "MEDIUM",
                "Take your first skill assessment",
                "Assessments give you a verified score that faculty and placement coordinators can trust. Take one in your strongest skill to stand out.",
                "/student/assessments"));
        }

        // ── Profile completeness ──────────────────────────────────────────────
        if (!notBlank(student.getLinkedinUrl())) {
            recs.add(build(student, null, "CAREER", "LOW",
                "Add your LinkedIn profile URL",
                "Companies look at LinkedIn before shortlisting candidates. Add your profile URL in the Profile section to complete your placement readiness checklist.",
                "/student/profile"));
        }
        if (!notBlank(student.getResumeUrl()) && student.isResumeUploaded() == false) {
            recs.add(build(student, null, "CAREER", "LOW",
                "Upload your resume",
                "A resume is required for most placement drives. Update your profile to add a resume link so recruiters can access it.",
                "/student/profile"));
        }

        // ── Good progress encouragement ───────────────────────────────────────
        if (skills.size() >= 5 && student.getCompletedAssessments() >= 1) {
            recs.add(build(student, null, "CAREER", "LOW",
                "You're placement-ready — check active drives",
                "Great work! You have " + skills.size() + " skills and " + student.getCompletedAssessments() + " assessment(s) completed. See which companies are visiting and check your skill match.",
                "/student/drives"));
        }

        recommendationRepository.saveAll(recs);
        return recs;
    }

    private Recommendation build(Student student, Skill skill, String type, String priority,
                                  String title, String description, String url) {
        return Recommendation.builder()
                .student(student)
                .skill(skill)
                .type(type)
                .priority(priority)
                .title(title)
                .description(description)
                .resourceUrl(url)
                .build();
    }

    private boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
