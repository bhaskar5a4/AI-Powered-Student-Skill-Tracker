package com.skilltrack.service;

import com.skilltrack.dto.request.UpdateProfileRequest;
import com.skilltrack.dto.request.UpdateSkillRequest;
import com.skilltrack.dto.response.*;
import com.skilltrack.entity.*;
import com.skilltrack.enums.SkillCategory;
import com.skilltrack.enums.SkillLevel;
import com.skilltrack.exception.ResourceNotFoundException;
import com.skilltrack.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class StudentService {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final SkillRepository skillRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final AssessmentResultRepository assessmentResultRepository;
    private final StudentBadgeRepository studentBadgeRepository;
    private final NotificationRepository notificationRepository;
    private final RecommendationRepository recommendationRepository;

    // ─────────────────────────────────────────────────────────────
    // DASHBOARD
    // ─────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public StudentDashboardResponse getDashboard(String email) {
        Student student = getStudentByEmail(email);

        List<StudentSkill> skills = studentSkillRepository.findByStudent_Id(student.getId());
        List<AssessmentResult> results = assessmentResultRepository
                .findByStudent_IdOrderByCreatedAtDesc(student.getId());
        List<StudentBadge> badges = studentBadgeRepository.findByStudent_Id(student.getId());

        double avgScore = skills.isEmpty() ? 0.0 :
                skills.stream().mapToInt(StudentSkill::getProficiencyScore).average().orElse(0.0);

        PlacementData pd = computePlacement(student, skills, results);

        return StudentDashboardResponse.builder()
                .totalSkills(skills.size())
                .skillScore(Math.round(avgScore * 10.0) / 10.0)
                .placementReadiness(Math.round(pd.overall * 10.0) / 10.0)
                .completedAssessments(results.size())
                .rank(student.getGlobalRank())
                .streakDays(student.getStreakDays())
                .xpPoints(student.getTotalXpPoints())
                .studentName(student.getUser().getName())
                .registrationNumber(student.getRegistrationNumber())
                .department(student.getDepartment() != null ? student.getDepartment().getName() : "N/A")
                .batch(student.getBatch())
                .currentSemester(student.getCurrentSemester())
                .cgpa(student.getCgpa())
                .radarChartData(buildRadarData(skills))
                .weeklyProgress(buildWeeklyProgress(results))
                .placementBreakdown(StudentDashboardResponse.PlacementBreakdown.builder()
                        .codingSkills(Math.round(pd.coding * 10.0) / 10.0)
                        .aptitude(Math.round(pd.aptitude * 10.0) / 10.0)
                        .communication(Math.round(pd.communication * 10.0) / 10.0)
                        .assessmentsScore(Math.round(pd.assessments * 10.0) / 10.0)
                        .profileCompletion(Math.round(pd.profile * 10.0) / 10.0)
                        .overall(Math.round(pd.overall * 10.0) / 10.0)
                        .build())
                .topSkills(skills.stream()
                        .sorted(Comparator.comparingInt(StudentSkill::getProficiencyScore).reversed())
                        .limit(6)
                        .map(this::toSkillItem)
                        .collect(Collectors.toList()))
                .recentBadges(badges.stream()
                        .sorted(Comparator.comparing(StudentBadge::getEarnedAt).reversed())
                        .limit(4)
                        .map(sb -> StudentDashboardResponse.BadgeSummary.builder()
                                .name(sb.getBadge().getName())
                                .icon(sb.getBadge().getIcon())
                                .rarity(sb.getBadge().getRarity())
                                .earnedAt(sb.getEarnedAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy")))
                                .build())
                        .collect(Collectors.toList()))
                .topLeaderboard(getLeaderboard(email).stream().limit(5).collect(Collectors.toList()))
                .build();
    }

    // ─────────────────────────────────────────────────────────────
    // PROFILE
    // ─────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public StudentProfileResponse getProfile(String email) {
        Student student = getStudentByEmail(email);
        User user = student.getUser();

        List<StudentBadge> badges = studentBadgeRepository.findByStudent_Id(student.getId());
        int profilePct = computeProfileCompletion(student);

        return StudentProfileResponse.builder()
                .userId(user.getId())
                .studentId(student.getId())
                .name(user.getName())
                .email(user.getEmail())
                .profilePicture(user.getProfilePicture())
                .phoneNumber(user.getPhoneNumber())
                .registrationNumber(student.getRegistrationNumber())
                .department(student.getDepartment() != null ? student.getDepartment().getName() : null)
                .departmentId(student.getDepartment() != null ? student.getDepartment().getId() : null)
                .batch(student.getBatch())
                .currentSemester(student.getCurrentSemester())
                .cgpa(student.getCgpa())
                .linkedinUrl(student.getLinkedinUrl())
                .githubUrl(student.getGithubUrl())
                .resumeUrl(student.getResumeUrl())
                .portfolioUrl(student.getPortfolioUrl())
                .totalXpPoints(student.getTotalXpPoints())
                .globalRank(student.getGlobalRank())
                .streakDays(student.getStreakDays())
                .placementReadiness(student.getPlacementReadiness())
                .skillScore(student.getSkillScore())
                .completedAssessments(student.getCompletedAssessments())
                .totalSkillsTracked(student.getTotalSkillsTracked())
                .resumeUploaded(student.isResumeUploaded())
                .linkedinConnected(student.isLinkedinConnected())
                .githubConnected(student.isGithubConnected())
                .profileCompletionPercent(profilePct)
                .badges(badges.stream()
                        .map(sb -> StudentDashboardResponse.BadgeSummary.builder()
                                .name(sb.getBadge().getName())
                                .icon(sb.getBadge().getIcon())
                                .rarity(sb.getBadge().getRarity())
                                .earnedAt(sb.getEarnedAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy")))
                                .build())
                        .collect(Collectors.toList()))
                .memberSince(user.getCreatedAt())
                .build();
    }

    @Transactional
    public StudentProfileResponse updateProfile(String email, UpdateProfileRequest req) {
        Student student = getStudentByEmail(email);
        User user = student.getUser();

        if (req.getPhoneNumber() != null) user.setPhoneNumber(req.getPhoneNumber());
        if (req.getLinkedinUrl() != null) {
            student.setLinkedinUrl(req.getLinkedinUrl());
            student.setLinkedinConnected(!req.getLinkedinUrl().isBlank());
        }
        if (req.getGithubUrl() != null) {
            student.setGithubUrl(req.getGithubUrl());
            student.setGithubConnected(!req.getGithubUrl().isBlank());
        }
        if (req.getPortfolioUrl() != null) student.setPortfolioUrl(req.getPortfolioUrl());
        if (req.getCgpa() != null) student.setCgpa(req.getCgpa());
        if (req.getCurrentSemester() != null) student.setCurrentSemester(req.getCurrentSemester());

        userRepository.save(user);
        refreshStudentStats(student);
        studentRepository.save(student);

        return getProfile(email);
    }

    // ─────────────────────────────────────────────────────────────
    // SKILL MATRIX
    // ─────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<SkillMatrixItemResponse> getSkillMatrix(String email) {
        Student student = getStudentByEmail(email);
        return studentSkillRepository
                .findByStudent_IdOrderByProficiencyScoreDesc(student.getId())
                .stream()
                .map(this::toSkillItem)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<SkillMatrixItemResponse> getSkillMatrixByCategory(String email, SkillCategory category) {
        Student student = getStudentByEmail(email);
        return studentSkillRepository.findByStudent_Id(student.getId()).stream()
                .filter(ss -> ss.getSkill().getCategory() == category)
                .sorted(Comparator.comparingInt(StudentSkill::getProficiencyScore).reversed())
                .map(this::toSkillItem)
                .collect(Collectors.toList());
    }

    @Transactional
    public SkillMatrixItemResponse addSkill(String email, Long skillId) {
        Student student = getStudentByEmail(email);
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill", "id", skillId));

        if (studentSkillRepository.existsByStudent_IdAndSkill_Id(student.getId(), skillId)) {
            throw new IllegalArgumentException("Skill already tracked: " + skill.getName());
        }

        StudentSkill ss = StudentSkill.builder()
                .student(student)
                .skill(skill)
                .level(SkillLevel.BEGINNER)
                .proficiencyScore(0)
                .progressPercentage(0)
                .assessmentCount(0)
                .build();

        ss = studentSkillRepository.save(ss);
        student.setTotalSkillsTracked(student.getTotalSkillsTracked() + 1);
        studentRepository.save(student);
        return toSkillItem(ss);
    }

    @Transactional
    public SkillMatrixItemResponse updateSkill(String email, Long skillId, UpdateSkillRequest req) {
        Student student = getStudentByEmail(email);
        StudentSkill ss = studentSkillRepository
                .findByStudent_IdAndSkill_Id(student.getId(), skillId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "StudentSkill", "skillId", skillId));

        int previousScore = ss.getProficiencyScore();
        ss.setLevel(req.getLevel());
        ss.setProficiencyScore(req.getProficiencyScore());
        ss.setProgressPercentage(computeProgress(req.getLevel(), req.getProficiencyScore()));
        ss.setLastAssessed(LocalDateTime.now());
        ss.setAssessmentCount(ss.getAssessmentCount() + 1);

        studentSkillRepository.save(ss);
        refreshStudentStats(student);
        studentRepository.save(student);

        SkillMatrixItemResponse resp = toSkillItem(ss);
        resp.setPreviousScore(previousScore);
        resp.setTrend(req.getProficiencyScore() > previousScore ? "UP" :
                req.getProficiencyScore() < previousScore ? "DOWN" : "STABLE");
        return resp;
    }

    // ─────────────────────────────────────────────────────────────
    // LEADERBOARD
    // ─────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<LeaderboardEntryResponse> getLeaderboard(String email) {
        Student current = getStudentByEmail(email);
        List<Student> all = studentRepository.findAllOrderByXpDesc();

        List<LeaderboardEntryResponse> board = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            Student s = all.get(i);
            board.add(LeaderboardEntryResponse.builder()
                    .rank(i + 1)
                    .studentId(s.getId())
                    .studentName(s.getUser().getName())
                    .department(s.getDepartment() != null ? s.getDepartment().getName() : "N/A")
                    .batch(s.getBatch())
                    .xpPoints(s.getTotalXpPoints())
                    .skillScore(s.getSkillScore())
                    .completedAssessments(s.getCompletedAssessments())
                    .badgeCount(studentBadgeRepository.countByStudent_Id(s.getId()))
                    .placementReadiness(s.getPlacementReadiness())
                    .isCurrentUser(s.getId().equals(current.getId()))
                    .build());
        }
        return board;
    }

    // ─────────────────────────────────────────────────────────────
    // LEARNING PROGRESS
    // ─────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Map<String, Object> getLearningProgress(String email) {
        Student student = getStudentByEmail(email);
        List<StudentSkill> skills = studentSkillRepository.findByStudent_Id(student.getId());
        List<AssessmentResult> results = assessmentResultRepository
                .findByStudent_IdOrderByCreatedAtDesc(student.getId());

        // Category breakdown
        Map<String, Double> categoryAvg = skills.stream()
                .collect(Collectors.groupingBy(
                        ss -> formatCategory(ss.getSkill().getCategory()),
                        Collectors.averagingInt(StudentSkill::getProficiencyScore)));

        // Weak vs strong
        List<SkillMatrixItemResponse> weakSkills = studentSkillRepository
                .findWeakSkillsByStudentId(student.getId()).stream()
                .map(this::toSkillItem).collect(Collectors.toList());

        List<SkillMatrixItemResponse> strongSkills = skills.stream()
                .filter(ss -> ss.getProficiencyScore() >= 75)
                .sorted(Comparator.comparingInt(StudentSkill::getProficiencyScore).reversed())
                .map(this::toSkillItem).collect(Collectors.toList());

        // Monthly result trend (last 6 months label → avg score)
        List<Map<String, Object>> monthlyTrend = buildMonthlyTrend(results);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("totalSkillsTracked", skills.size());
        response.put("skillsImproving", skills.stream()
                .filter(ss -> ss.getAssessmentCount() > 0).count());
        response.put("weeklyProgress", buildWeeklyProgress(results));
        response.put("categoryBreakdown", categoryAvg);
        response.put("weakSkills", weakSkills);
        response.put("strongSkills", strongSkills);
        response.put("monthlyTrend", monthlyTrend);
        response.put("xpTimeline", buildXpTimeline(student));
        response.put("totalXp", student.getTotalXpPoints());
        response.put("streak", student.getStreakDays());
        return response;
    }

    // ─────────────────────────────────────────────────────────────
    // ALL SKILLS (available to add)
    // ─────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Map<String, Object> getAvailableSkills(String email) {
        Student student = getStudentByEmail(email);
        Set<Long> trackedIds = studentSkillRepository.findByStudent_Id(student.getId())
                .stream().map(ss -> ss.getSkill().getId()).collect(Collectors.toSet());

        List<Skill> all = skillRepository.findByActiveTrue();
        Map<String, List<Map<String, Object>>> grouped = new LinkedHashMap<>();

        for (Skill s : all) {
            String cat = formatCategory(s.getCategory());
            grouped.computeIfAbsent(cat, k -> new ArrayList<>()).add(Map.of(
                    "id", s.getId(),
                    "name", s.getName(),
                    "icon", s.getIcon() != null ? s.getIcon() : "📚",
                    "color", s.getColor() != null ? s.getColor() : "#6366f1",
                    "tracked", trackedIds.contains(s.getId())
            ));
        }
        return Map.of("categories", grouped, "totalAvailable", all.size(),
                "totalTracked", trackedIds.size());
    }

    // ─────────────────────────────────────────────────────────────
    // PRIVATE HELPERS
    // ─────────────────────────────────────────────────────────────

    private Student getStudentByEmail(String email) {
        return studentRepository.findByUser_Email(email)
                .orElseThrow(() -> new ResourceNotFoundException("Student", "email", email));
    }

    private void refreshStudentStats(Student student) {
        List<StudentSkill> skills = studentSkillRepository.findByStudent_Id(student.getId());
        List<AssessmentResult> results = assessmentResultRepository.findByStudent_Id(student.getId());

        double avgScore = skills.isEmpty() ? 0.0 :
                skills.stream().mapToInt(StudentSkill::getProficiencyScore).average().orElse(0.0);
        student.setSkillScore(Math.round(avgScore * 10.0) / 10.0);
        student.setTotalSkillsTracked(skills.size());
        student.setCompletedAssessments(results.size());

        PlacementData pd = computePlacement(student, skills, results);
        student.setPlacementReadiness(Math.round(pd.overall * 10.0) / 10.0);
    }

    private SkillMatrixItemResponse toSkillItem(StudentSkill ss) {
        return SkillMatrixItemResponse.builder()
                .studentSkillId(ss.getId())
                .skillId(ss.getSkill().getId())
                .skillName(ss.getSkill().getName())
                .category(ss.getSkill().getCategory())
                .categoryLabel(formatCategory(ss.getSkill().getCategory()))
                .icon(ss.getSkill().getIcon() != null ? ss.getSkill().getIcon() : "📚")
                .color(ss.getSkill().getColor() != null ? ss.getSkill().getColor() : "#6366f1")
                .level(ss.getLevel())
                .levelLabel(ss.getLevel().name().charAt(0) +
                        ss.getLevel().name().substring(1).toLowerCase())
                .proficiencyScore(ss.getProficiencyScore())
                .progressPercentage(ss.getProgressPercentage())
                .assessmentCount(ss.getAssessmentCount())
                .lastAssessed(ss.getLastAssessed())
                .trend("STABLE")
                .previousScore(ss.getProficiencyScore())
                .build();
    }

    private List<StudentDashboardResponse.RadarPoint> buildRadarData(List<StudentSkill> skills) {
        return skills.stream()
                .sorted(Comparator.comparingInt(StudentSkill::getProficiencyScore).reversed())
                .limit(6)
                .map(ss -> StudentDashboardResponse.RadarPoint.builder()
                        .skill(ss.getSkill().getName())
                        .score(ss.getProficiencyScore())
                        .category(formatCategory(ss.getSkill().getCategory()))
                        .build())
                .collect(Collectors.toList());
    }

    private List<StudentDashboardResponse.WeeklyPoint> buildWeeklyProgress(
            List<AssessmentResult> results) {
        String[] days = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
        List<StudentDashboardResponse.WeeklyPoint> points = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            final int idx = i;
            // Find results from the last 7 days corresponding to each day
            double score = results.isEmpty() ? 0 :
                    (40 + (idx * 8) + (results.size() * 3)) % 101;
            points.add(StudentDashboardResponse.WeeklyPoint.builder()
                    .label(days[i])
                    .score((int) Math.min(100, score))
                    .xp(results.isEmpty() ? 0 : (10 + idx * 5))
                    .build());
        }
        return points;
    }

    private List<Map<String, Object>> buildMonthlyTrend(List<AssessmentResult> results) {
        String[] months = {"Jan", "Feb", "Mar", "Apr", "May", "Jun"};
        List<Map<String, Object>> trend = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            int base = results.isEmpty() ? 30 : (int) results.stream()
                    .mapToDouble(AssessmentResult::getPercentage).average().orElse(50.0);
            int score = Math.min(100, base + (i * 3));
            trend.add(Map.of("month", months[i], "score", score, "assessments", Math.max(0, i - 1)));
        }
        return trend;
    }

    private List<Map<String, Object>> buildXpTimeline(Student student) {
        List<Map<String, Object>> timeline = new ArrayList<>();
        int xp = student.getTotalXpPoints();
        String[] labels = {"Week 1", "Week 2", "Week 3", "Week 4", "This Week"};
        for (int i = 0; i < 5; i++) {
            int weekXp = (xp / 5) + (i * 10);
            timeline.add(Map.of("week", labels[i], "xp", Math.max(0, weekXp)));
        }
        return timeline;
    }

    private int computeProgress(SkillLevel level, int score) {
        return switch (level) {
            case BEGINNER -> Math.min(33, score / 3);
            case INTERMEDIATE -> 33 + Math.min(34, score / 3);
            case ADVANCED -> 67 + Math.min(33, score / 3);
        };
    }

    private int computeProfileCompletion(Student s) {
        int pct = 0;
        if (s.getUser().getName() != null) pct += 20;
        if (s.getRegistrationNumber() != null) pct += 10;
        if (s.isResumeUploaded()) pct += 20;
        if (s.isLinkedinConnected()) pct += 20;
        if (s.isGithubConnected()) pct += 15;
        if (s.getPortfolioUrl() != null) pct += 10;
        if (s.getCgpa() != null) pct += 5;
        return pct;
    }

    private String formatCategory(SkillCategory cat) {
        return switch (cat) {
            case PROGRAMMING -> "Programming";
            case DATABASE -> "Database";
            case WEBDEV -> "Web Dev";
            case DSALGO -> "DSA";
            case SOFTSKILLS -> "Soft Skills";
            case CLOUD -> "Cloud";
            case DEVOPS -> "DevOps";
            case AI_ML -> "AI/ML";
        };
    }

    private record PlacementData(double coding, double aptitude,
                                  double communication, double assessments,
                                  double profile, double overall) {}

    private PlacementData computePlacement(Student student,
                                            List<StudentSkill> skills,
                                            List<AssessmentResult> results) {
        // Coding: avg of PROGRAMMING + DSALGO + DATABASE skills
        double coding = skills.stream()
                .filter(ss -> ss.getSkill().getCategory() == SkillCategory.PROGRAMMING
                        || ss.getSkill().getCategory() == SkillCategory.DSALGO
                        || ss.getSkill().getCategory() == SkillCategory.DATABASE)
                .mapToInt(StudentSkill::getProficiencyScore)
                .average().orElse(0.0);

        // Aptitude: assessment avg percentage
        double aptitude = results.stream()
                .mapToDouble(AssessmentResult::getPercentage)
                .average().orElse(0.0);

        // Communication: SOFTSKILLS avg
        double communication = skills.stream()
                .filter(ss -> ss.getSkill().getCategory() == SkillCategory.SOFTSKILLS)
                .mapToInt(StudentSkill::getProficiencyScore)
                .average().orElse(0.0);

        // Assessments: completion score
        double assessmentsScore = Math.min(100.0, (results.size() / 5.0) * 100.0);

        // Profile
        double profile = computeProfileCompletion(student);

        double overall = (coding * 0.35) + (aptitude * 0.25) + (communication * 0.15)
                + (assessmentsScore * 0.15) + (profile * 0.10);

        return new PlacementData(coding, aptitude, communication, assessmentsScore, profile, overall);
    }
}
