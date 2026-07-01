package com.skilltrack.service;

import com.skilltrack.dto.response.RecommendationResponse;
import com.skilltrack.entity.*;
import com.skilltrack.exception.ResourceNotFoundException;
import com.skilltrack.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecommendationService {

    private final RecommendationRepository recommendationRepository;
    private final StudentRepository studentRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final SkillRepository skillRepository;

    @Transactional(readOnly = true)
    public List<RecommendationResponse> getForStudent(String email) {
        Student student = studentRepository.findByUser_Email(email)
                .orElseThrow(() -> new ResourceNotFoundException("Student", "email", email));

        // Return existing + generate if few
        List<Recommendation> existing = recommendationRepository
                .findByStudent_IdOrderByPriorityAscCreatedAtDesc(student.getId());

        if (existing.size() < 3) {
            generateRuleBased(student);
            existing = recommendationRepository
                    .findByStudent_IdOrderByPriorityAscCreatedAtDesc(student.getId());
        }

        return existing.stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional
    public RecommendationResponse markComplete(Long id, String email) {
        Recommendation r = recommendationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Recommendation", "id", id));
        r.setCompleted(true);
        return toResponse(recommendationRepository.save(r));
    }

    // ── Rule-based engine ─────────────────────────────────────────

    private void generateRuleBased(Student student) {
        List<StudentSkill> skills = studentSkillRepository.findByStudent_Id(student.getId());
        List<StudentSkill> weak = studentSkillRepository.findWeakSkillsByStudentId(student.getId());

        List<Recommendation> toSave = new ArrayList<>();

        for (StudentSkill ss : weak) {
            String skillName = ss.getSkill().getName();
            String icon = ss.getSkill().getIcon();
            int score = ss.getProficiencyScore();

            // Avoid duplicates
            boolean exists = recommendationRepository.findByStudent_Id(student.getId())
                    .stream().anyMatch(r -> r.getSkill() != null &&
                            r.getSkill().getId().equals(ss.getSkill().getId()) && !r.isCompleted());
            if (exists) continue;

            toSave.add(Recommendation.builder()
                    .student(student).skill(ss.getSkill())
                    .type("PRACTICE")
                    .title(skillName + " Practice — Improve from " + score + " to 60+")
                    .description("Your " + skillName + " score is " + score + "/100. Practice regularly to reach Intermediate level and boost your placement readiness.")
                    .priority(score < 30 ? "HIGH" : "MEDIUM")
                    .completed(false).build());

            toSave.add(Recommendation.builder()
                    .student(student).skill(ss.getSkill())
                    .type("RESOURCE")
                    .title("Top Learning Resources for " + skillName)
                    .description("Curated resources to master " + skillName + ": tutorials, practice problems, and mock tests.")
                    .resourceUrl(getResourceUrl(skillName))
                    .priority("MEDIUM")
                    .completed(false).build());
        }

        // Career recommendation based on skill cluster
        String careerPath = inferCareerPath(skills);
        if (careerPath != null) {
            boolean careerExists = recommendationRepository.findByStudent_Id(student.getId())
                    .stream().anyMatch(r -> "CAREER".equals(r.getType()) && !r.isCompleted());
            if (!careerExists) {
                toSave.add(Recommendation.builder()
                        .student(student).type("CAREER")
                        .title(careerPath + " Career Path")
                        .description("Based on your skill profile, you're well-suited for a " + careerPath + " role. Focus on building a portfolio project and improving your weak skills.")
                        .priority("LOW").completed(false).build());
            }
        }

        // Profile completion tips
        if (!student.isLinkedinConnected()) {
            toSave.add(Recommendation.builder()
                    .student(student).type("PROFILE")
                    .title("Connect Your LinkedIn Profile")
                    .description("Adding your LinkedIn URL boosts profile completion by 20% and increases recruiter visibility.")
                    .priority("HIGH").completed(false).build());
        }
        if (!student.isGithubConnected()) {
            toSave.add(Recommendation.builder()
                    .student(student).type("PROFILE")
                    .title("Add Your GitHub Profile")
                    .description("Showcase your projects on GitHub. Recruiters look for active GitHub profiles.")
                    .priority("MEDIUM").completed(false).build());
        }
        if (!student.isResumeUploaded()) {
            toSave.add(Recommendation.builder()
                    .student(student).type("PROFILE")
                    .title("Upload Your Resume")
                    .description("An up-to-date resume is essential for placement. Upload it to complete your profile.")
                    .priority("HIGH").completed(false).build());
        }

        recommendationRepository.saveAll(toSave);
    }

    private String inferCareerPath(List<StudentSkill> skills) {
        long webSkills = skills.stream()
                .filter(ss -> ss.getSkill().getCategory().name().contains("WEBDEV")).count();
        long dataSkills = skills.stream()
                .filter(ss -> ss.getSkill().getCategory().name().contains("DSALGO")).count();
        long cloudSkills = skills.stream()
                .filter(ss -> ss.getSkill().getCategory().name().contains("CLOUD")
                        || ss.getSkill().getCategory().name().contains("DEVOPS")).count();

        if (webSkills >= 2) return "Full Stack Developer";
        if (dataSkills >= 2) return "Software Engineer";
        if (cloudSkills >= 1) return "Cloud/DevOps Engineer";
        return "Software Developer";
    }

    private String getResourceUrl(String skillName) {
        return switch (skillName) {
            case "Java" -> "https://docs.oracle.com/javase/tutorial/";
            case "Python" -> "https://docs.python.org/3/tutorial/";
            case "SQL" -> "https://www.w3schools.com/sql/";
            case "React" -> "https://react.dev/learn";
            case "Data Structures" -> "https://www.geeksforgeeks.org/data-structures/";
            case "Algorithms" -> "https://www.geeksforgeeks.org/fundamentals-of-algorithms/";
            case "Spring Boot" -> "https://spring.io/guides";
            case "Docker" -> "https://docs.docker.com/get-started/";
            case "AWS Basics" -> "https://aws.amazon.com/training/";
            default -> "https://www.geeksforgeeks.org/" + skillName.toLowerCase().replace(" ", "-") + "/";
        };
    }

    private RecommendationResponse toResponse(Recommendation r) {
        return RecommendationResponse.builder()
                .id(r.getId())
                .type(r.getType())
                .title(r.getTitle())
                .description(r.getDescription())
                .resourceUrl(r.getResourceUrl())
                .priority(r.getPriority())
                .completed(r.isCompleted())
                .skillName(r.getSkill() != null ? r.getSkill().getName() : null)
                .skillIcon(r.getSkill() != null ? r.getSkill().getIcon() : null)
                .createdAt(r.getCreatedAt())
                .build();
    }
}
