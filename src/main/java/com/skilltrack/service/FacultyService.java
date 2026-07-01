package com.skilltrack.service;

import com.skilltrack.dto.response.AssessmentResultResponse;
import com.skilltrack.dto.response.FacultyDashboardResponse;
import com.skilltrack.dto.response.SkillMatrixItemResponse;
import com.skilltrack.entity.*;
import com.skilltrack.exception.ResourceNotFoundException;
import com.skilltrack.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FacultyService {

    private final FacultyRepository facultyRepository;
    private final StudentRepository studentRepository;
    private final AssessmentRepository assessmentRepository;
    private final AssessmentResultRepository assessmentResultRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final StudentBadgeRepository studentBadgeRepository;

    @Transactional(readOnly = true)
    public FacultyDashboardResponse getDashboard(String email) {
        Faculty faculty = facultyRepository.findByUser_Email(email)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty", "email", email));

        Long deptId = faculty.getDepartment() != null ? faculty.getDepartment().getId() : null;

        List<Student> students = deptId != null
                ? studentRepository.findByDepartment_Id(deptId)
                : studentRepository.findAll();

        double avgSkill = students.stream()
                .mapToDouble(s -> s.getSkillScore() != null ? s.getSkillScore() : 0.0)
                .average().orElse(0.0);
        double avgReadiness = students.stream()
                .mapToDouble(s -> s.getPlacementReadiness() != null ? s.getPlacementReadiness() : 0.0)
                .average().orElse(0.0);

        int weak = (int) students.stream().filter(s -> s.getSkillScore() != null && s.getSkillScore() < 50).count();
        int top  = (int) students.stream().filter(s -> s.getSkillScore() != null && s.getSkillScore() >= 75).count();

        List<FacultyDashboardResponse.StudentSummary> topStudents = students.stream()
                .sorted(Comparator.comparingDouble((Student s) -> s.getSkillScore() != null ? s.getSkillScore() : 0.0).reversed())
                .limit(5)
                .map(this::toStudentSummary)
                .collect(Collectors.toList());

        List<FacultyDashboardResponse.StudentSummary> weakStudents = students.stream()
                .filter(s -> s.getSkillScore() != null && s.getSkillScore() < 50)
                .sorted(Comparator.comparingDouble(s -> s.getSkillScore() != null ? s.getSkillScore() : 0.0))
                .limit(5)
                .map(this::toStudentSummary)
                .collect(Collectors.toList());

        long assessmentCount = assessmentRepository.findByCreatedBy_Id(faculty.getUser().getId()).size();

        List<FacultyDashboardResponse.AssessmentStat> assessmentStats =
                assessmentRepository.findByCreatedBy_Id(faculty.getUser().getId()).stream()
                        .map(a -> {
                            List<AssessmentResult> results = assessmentResultRepository.findByAssessment_Id(a.getId());
                            return FacultyDashboardResponse.AssessmentStat.builder()
                                    .assessmentId(a.getId())
                                    .title(a.getTitle())
                                    .type(a.getType().name())
                                    .difficulty(cap(a.getDifficulty().name()))
                                    .attemptCount((long) results.size())
                                    .avgScore(results.stream().mapToDouble(AssessmentResult::getPercentage).average().orElse(0.0))
                                    .passCount(results.stream().filter(AssessmentResult::isPassed).count())
                                    .build();
                        })
                        .collect(Collectors.toList());

        return FacultyDashboardResponse.builder()
                .facultyName(faculty.getUser().getName())
                .department(faculty.getDepartment() != null ? faculty.getDepartment().getName() : "All")
                .designation(faculty.getDesignation())
                .totalStudents(students.size())
                .avgSkillScore(round(avgSkill))
                .avgPlacementReadiness(round(avgReadiness))
                .totalAssessmentsCreated(assessmentCount)
                .weakStudentsCount(weak)
                .topStudentsCount(top)
                .topStudents(topStudents)
                .weakStudents(weakStudents)
                .assessmentStats(assessmentStats)
                .build();
    }

    @Transactional(readOnly = true)
    public List<FacultyDashboardResponse.StudentSummary> getStudents(String email) {
        Faculty faculty = facultyRepository.findByUser_Email(email)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty", "email", email));

        Long deptId = faculty.getDepartment() != null ? faculty.getDepartment().getId() : null;
        List<Student> students = deptId != null
                ? studentRepository.findByDepartment_Id(deptId)
                : studentRepository.findAll();

        return students.stream()
                .sorted(Comparator.comparingDouble((Student s) -> s.getSkillScore() != null ? s.getSkillScore() : 0.0).reversed())
                .map(this::toStudentSummary)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AssessmentResultResponse.Summary> getAssessmentResults(Long assessmentId) {
        return assessmentResultRepository.findByAssessment_Id(assessmentId).stream()
                .map(r -> AssessmentResultResponse.Summary.builder()
                        .resultId(r.getId())
                        .assessmentId(r.getAssessment().getId())
                        .assessmentTitle(r.getAssessment().getTitle())
                        .assessmentType(r.getAssessment().getType())
                        .difficultyLabel(cap(r.getAssessment().getDifficulty().name()))
                        .score(r.getScore()).totalMarks(r.getTotalMarks())
                        .percentage(r.getPercentage()).passed(r.isPassed())
                        .xpEarned(r.getXpEarned()).timeTakenMinutes(r.getTimeTakenMinutes())
                        .submittedAt(r.getSubmittedAt())
                        .build())
                .sorted(Comparator.comparing(AssessmentResultResponse.Summary::getSubmittedAt).reversed())
                .collect(Collectors.toList());
    }

    private FacultyDashboardResponse.StudentSummary toStudentSummary(Student s) {
        return FacultyDashboardResponse.StudentSummary.builder()
                .studentId(s.getId())
                .name(s.getUser().getName())
                .registrationNumber(s.getRegistrationNumber())
                .batch(s.getBatch())
                .skillScore(s.getSkillScore())
                .placementReadiness(s.getPlacementReadiness())
                .completedAssessments(s.getCompletedAssessments())
                .totalXp(s.getTotalXpPoints())
                .rank(s.getGlobalRank())
                .build();
    }

    private double round(double v) { return Math.round(v * 10.0) / 10.0; }

    private String cap(String s) {
        if (s == null || s.isBlank()) return s;
        return s.charAt(0) + s.substring(1).toLowerCase();
    }
}
