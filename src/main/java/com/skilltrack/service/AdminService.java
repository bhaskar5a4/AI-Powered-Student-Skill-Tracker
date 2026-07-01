package com.skilltrack.service;

import com.skilltrack.dto.response.AdminDashboardResponse;
import com.skilltrack.entity.*;
import com.skilltrack.enums.Role;
import com.skilltrack.exception.ResourceNotFoundException;
import com.skilltrack.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final DepartmentRepository departmentRepository;
    private final SkillRepository skillRepository;
    private final AssessmentRepository assessmentRepository;
    private final AssessmentResultRepository assessmentResultRepository;
    private final StudentSkillRepository studentSkillRepository;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboard() {
        long totalStudents = studentRepository.count();
        long totalFaculty = facultyRepository.count();
        long totalSkills = skillRepository.count();
        long totalAssessments = assessmentRepository.count();
        long totalResults = assessmentResultRepository.count();

        Double avgReadiness = studentRepository.findOverallAveragePlacementReadiness();
        double avgSkill = studentRepository.findAll().stream()
                .mapToDouble(s -> s.getSkillScore() != null ? s.getSkillScore() : 0.0)
                .average().orElse(0.0);

        // Department stats
        List<AdminDashboardResponse.DeptStat> deptStats = departmentRepository.findAll().stream()
                .map(d -> AdminDashboardResponse.DeptStat.builder()
                        .departmentId(d.getId())
                        .departmentName(d.getName())
                        .code(d.getCode())
                        .studentCount(studentRepository.countByDepartmentId(d.getId()))
                        .avgSkillScore(round(studentRepository.findAverageSkillScoreByDepartment(d.getId())))
                        .avgPlacementReadiness(round(
                                ofNullable(assessmentResultRepository.findAveragePercentageByDepartmentId(d.getId()))))
                        .build())
                .collect(Collectors.toList());

        // Top skills by usage
        List<AdminDashboardResponse.SkillStat> topSkills = skillRepository.findAll().stream()
                .map(s -> {
                    List<StudentSkill> ss = studentSkillRepository.findBySkill_Id(s.getId());
                    return AdminDashboardResponse.SkillStat.builder()
                            .skillId(s.getId())
                            .skillName(s.getName())
                            .category(s.getCategory().name())
                            .icon(s.getIcon())
                            .trackedByCount((long) ss.size())
                            .avgScore(round(ss.stream().mapToInt(StudentSkill::getProficiencyScore).average().orElse(0.0)))
                            .build();
                })
                .sorted(Comparator.comparingLong(AdminDashboardResponse.SkillStat::getTrackedByCount).reversed())
                .limit(8)
                .collect(Collectors.toList());

        // Top performers
        List<AdminDashboardResponse.StudentSummary> top = studentRepository.findTopPerformers().stream()
                .limit(5)
                .map(s -> AdminDashboardResponse.StudentSummary.builder()
                        .studentId(s.getId())
                        .name(s.getUser().getName())
                        .email(s.getUser().getEmail())
                        .department(s.getDepartment() != null ? s.getDepartment().getName() : "N/A")
                        .skillScore(s.getSkillScore())
                        .placementReadiness(s.getPlacementReadiness())
                        .xpPoints(s.getTotalXpPoints())
                        .rank(s.getGlobalRank())
                        .build())
                .collect(Collectors.toList());

        // Recent users
        List<AdminDashboardResponse.UserSummary> recent = userRepository.findAll().stream()
                .filter(u -> u.getCreatedAt() != null)
                .sorted(Comparator.comparing(User::getCreatedAt).reversed())
                .limit(10)
                .map(u -> AdminDashboardResponse.UserSummary.builder()
                        .userId(u.getId())
                        .name(u.getName())
                        .email(u.getEmail())
                        .role(u.getRole().name())
                        .enabled(u.isEnabled())
                        .createdAt(u.getCreatedAt().format(FMT))
                        .build())
                .collect(Collectors.toList());

        return AdminDashboardResponse.builder()
                .totalStudents(totalStudents)
                .totalFaculty(totalFaculty)
                .totalSkills(totalSkills)
                .totalAssessments(totalAssessments)
                .avgPlacementReadiness(round(ofNullable(avgReadiness)))
                .avgSkillScore(round(avgSkill))
                .totalAssessmentResults(totalResults)
                .departmentStats(deptStats)
                .topSkills(topSkills)
                .topPerformers(top)
                .recentUsers(recent)
                .build();
    }

    @Transactional(readOnly = true)
    public List<AdminDashboardResponse.UserSummary> getAllUsers() {
        return userRepository.findAll().stream()
                .map(u -> AdminDashboardResponse.UserSummary.builder()
                        .userId(u.getId())
                        .name(u.getName())
                        .email(u.getEmail())
                        .role(u.getRole().name())
                        .enabled(u.isEnabled())
                        .createdAt(u.getCreatedAt() != null ? u.getCreatedAt().format(FMT) : "—")
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional
    public AdminDashboardResponse.UserSummary toggleUserStatus(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        user.setEnabled(!user.isEnabled());
        userRepository.save(user);
        return AdminDashboardResponse.UserSummary.builder()
                .userId(user.getId()).name(user.getName()).email(user.getEmail())
                .role(user.getRole().name()).enabled(user.isEnabled())
                .createdAt(user.getCreatedAt() != null ? user.getCreatedAt().format(FMT) : "—")
                .build();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAllSkills() {
        return skillRepository.findAll().stream()
                .map(s -> Map.<String, Object>of(
                        "id", s.getId(), "name", s.getName(),
                        "category", s.getCategory().name(), "icon", s.getIcon() != null ? s.getIcon() : "📚",
                        "active", s.isActive(),
                        "trackedBy", studentSkillRepository.findBySkill_Id(s.getId()).size()
                ))
                .collect(Collectors.toList());
    }

    @Transactional
    public Map<String, Object> toggleSkillStatus(Long skillId) {
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill", "id", skillId));
        skill.setActive(!skill.isActive());
        skillRepository.save(skill);
        return Map.of("id", skill.getId(), "name", skill.getName(), "active", skill.isActive());
    }

    private double round(double v) { return Math.round(v * 10.0) / 10.0; }
    private double ofNullable(Double v) { return v != null ? v : 0.0; }
}
