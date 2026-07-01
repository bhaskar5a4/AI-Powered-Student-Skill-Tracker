package com.skilltrack.service;

import com.skilltrack.dto.request.CreateAssessmentRequest;
import com.skilltrack.dto.request.SubmitAssessmentRequest;
import com.skilltrack.dto.response.AssessmentDetailResponse;
import com.skilltrack.dto.response.AssessmentListResponse;
import com.skilltrack.dto.response.AssessmentResultResponse;
import com.skilltrack.entity.*;
import com.skilltrack.enums.*;
import com.skilltrack.exception.ResourceNotFoundException;
import com.skilltrack.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AssessmentService {

    private final AssessmentRepository assessmentRepository;
    private final QuestionRepository questionRepository;
    private final AssessmentResultRepository assessmentResultRepository;
    private final StudentRepository studentRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final UserRepository userRepository;
    private final BadgeRepository badgeRepository;
    private final StudentBadgeRepository studentBadgeRepository;
    private final NotificationRepository notificationRepository;
    private final SkillRepository skillRepository;
    private final FacultyRepository facultyRepository;

    // ── List available assessments ────────────────────────────────

    @Transactional(readOnly = true)
    public List<AssessmentListResponse> getAvailableAssessments(String email) {
        Student student = studentRepository.findByUser_Email(email)
                .orElseThrow(() -> new ResourceNotFoundException("Student", "email", email));

        return assessmentRepository.findByActiveTrueOrderByCreatedAtDesc().stream()
                .map(a -> toListResponse(a, student))
                .collect(Collectors.toList());
    }

    // For faculty — own assessments
    @Transactional(readOnly = true)
    public List<AssessmentListResponse> getAssessmentsByCreator(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
        return assessmentRepository.findByCreatedBy_Id(user.getId()).stream()
                .map(a -> toListResponse(a, null))
                .collect(Collectors.toList());
    }

    // All assessments for admin
    @Transactional(readOnly = true)
    public List<AssessmentListResponse> getAllAssessments() {
        return assessmentRepository.findAll().stream()
                .map(a -> toListResponse(a, null))
                .collect(Collectors.toList());
    }

    // ── Get assessment for taking (no answers) ────────────────────

    @Transactional(readOnly = true)
    public AssessmentDetailResponse getAssessmentForTaking(Long assessmentId) {
        Assessment assessment = assessmentRepository.findById(assessmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment", "id", assessmentId));

        List<Question> questions = new ArrayList<>(questionRepository.findByAssessment_Id(assessmentId));
        Collections.shuffle(questions);

        return AssessmentDetailResponse.builder()
                .id(assessment.getId())
                .title(assessment.getTitle())
                .description(assessment.getDescription())
                .type(assessment.getType())
                .difficulty(assessment.getDifficulty())
                .durationMinutes(assessment.getDurationMinutes())
                .totalMarks(assessment.getTotalMarks())
                .passingMarks(assessment.getPassingMarks())
                .questions(questions.stream().map(q -> AssessmentDetailResponse.QuestionDto.builder()
                        .id(q.getId())
                        .questionText(q.getQuestionText())
                        .optionA(q.getOptionA())
                        .optionB(q.getOptionB())
                        .optionC(q.getOptionC())
                        .optionD(q.getOptionD())
                        .marks(q.getMarks())
                        .difficulty(q.getDifficulty())
                        .build()).collect(Collectors.toList()))
                .build();
    }

    // ── Submit assessment ─────────────────────────────────────────

    @Transactional
    public AssessmentResultResponse submitAssessment(Long assessmentId, String email,
                                                      SubmitAssessmentRequest req) {
        Student student = studentRepository.findByUser_Email(email)
                .orElseThrow(() -> new ResourceNotFoundException("Student", "email", email));
        Assessment assessment = assessmentRepository.findById(assessmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment", "id", assessmentId));

        List<Question> questions = questionRepository.findByAssessment_Id(assessmentId);
        Map<Long, String> answers = req.getAnswers() != null ? req.getAnswers() : Collections.emptyMap();

        // Evaluate
        int score = 0;
        int totalMarks = 0;
        int correctCount = 0;
        List<AssessmentResultResponse.QuestionResultDto> questionResults = new ArrayList<>();

        for (Question q : questions) {
            String selected = answers.get(q.getId());
            boolean correct = q.getCorrectOption().equals(selected);
            if (correct) { score += q.getMarks(); correctCount++; }
            totalMarks += q.getMarks();
            questionResults.add(AssessmentResultResponse.QuestionResultDto.builder()
                    .questionId(q.getId())
                    .questionText(q.getQuestionText())
                    .optionA(q.getOptionA()).optionB(q.getOptionB())
                    .optionC(q.getOptionC()).optionD(q.getOptionD())
                    .selectedOption(selected)
                    .correctOption(q.getCorrectOption())
                    .isCorrect(correct)
                    .explanation(q.getExplanation())
                    .marks(q.getMarks())
                    .build());
        }

        double percentage = totalMarks > 0 ? (double) score / totalMarks * 100.0 : 0.0;
        double accuracy = questions.isEmpty() ? 0.0 : (double) correctCount / questions.size() * 100.0;
        double passingPct = assessment.getTotalMarks() > 0
                ? (double) assessment.getPassingMarks() / assessment.getTotalMarks() * 100.0 : 60.0;
        boolean passed = percentage >= passingPct;

        int xpEarned = calcXp(percentage, assessment.getDifficulty());
        int timeTaken = req.getTimeTakenMinutes() != null ? req.getTimeTakenMinutes() : 0;

        AssessmentResult result = assessmentResultRepository.save(AssessmentResult.builder()
                .student(student).assessment(assessment)
                .startedAt(LocalDateTime.now().minusMinutes(timeTaken))
                .submittedAt(LocalDateTime.now())
                .score(score).totalMarks(totalMarks)
                .percentage(round(percentage)).accuracy(round(accuracy))
                .xpEarned(xpEarned).timeTakenMinutes(timeTaken).passed(passed)
                .build());

        // Update student stats
        student.setTotalXpPoints(student.getTotalXpPoints() + xpEarned);
        student.setCompletedAssessments((int) assessmentResultRepository.countByStudentId(student.getId()));
        studentRepository.save(student);

        // Awards
        checkAndAwardBadges(student, assessment, percentage, passed);

        // Notification
        notificationRepository.save(Notification.builder()
                .user(student.getUser())
                .title("Assessment Complete — " + assessment.getTitle())
                .message(String.format("Score: %d/%d (%.1f%%). %s +%d XP",
                        score, totalMarks, percentage, passed ? "Passed ✓" : "Not passed", xpEarned))
                .type(NotificationType.ASSESSMENT).read(false).build());

        return AssessmentResultResponse.builder()
                .resultId(result.getId())
                .assessmentId(assessment.getId())
                .assessmentTitle(assessment.getTitle())
                .assessmentType(assessment.getType())
                .score(score).totalMarks(totalMarks)
                .percentage(round(percentage)).accuracy(round(accuracy))
                .passed(passed).xpEarned(xpEarned).timeTakenMinutes(timeTaken)
                .submittedAt(result.getSubmittedAt())
                .questionResults(questionResults)
                .build();
    }

    // ── Result history ────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<AssessmentResultResponse.Summary> getMyResults(String email) {
        Student student = studentRepository.findByUser_Email(email)
                .orElseThrow(() -> new ResourceNotFoundException("Student", "email", email));
        return assessmentResultRepository
                .findByStudent_IdOrderByCreatedAtDesc(student.getId()).stream()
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
                .collect(Collectors.toList());
    }

    // ── Create assessment (faculty) ───────────────────────────────

    @Transactional
    public AssessmentListResponse createAssessment(String email, CreateAssessmentRequest req) {
        User creator = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));

        Set<Skill> skills = new HashSet<>();
        if (req.getSkillIds() != null) {
            skills.addAll(skillRepository.findAllById(req.getSkillIds()));
        }

        int totalMarks = req.getQuestions().stream().mapToInt(q -> q.getMarks() != null ? q.getMarks() : 1).sum();
        int passingMarks = (int) Math.ceil(totalMarks * 0.6);

        Assessment assessment = assessmentRepository.save(Assessment.builder()
                .title(req.getTitle()).description(req.getDescription())
                .type(req.getType()).difficulty(req.getDifficulty())
                .durationMinutes(req.getDurationMinutes() != null ? req.getDurationMinutes() : 30)
                .totalMarks(totalMarks).passingMarks(passingMarks)
                .active(true).createdBy(creator).skills(skills)
                .build());

        req.getQuestions().forEach(qr -> questionRepository.save(Question.builder()
                .assessment(assessment)
                .questionText(qr.getQuestionText())
                .optionA(qr.getOptionA()).optionB(qr.getOptionB())
                .optionC(qr.getOptionC()).optionD(qr.getOptionD())
                .correctOption(qr.getCorrectOption())
                .explanation(qr.getExplanation())
                .marks(qr.getMarks() != null ? qr.getMarks() : 1)
                .difficulty(qr.getDifficulty() != null ? qr.getDifficulty() : DifficultyLevel.MEDIUM)
                .build()));

        return toListResponse(assessment, null);
    }

    // ── Helpers ───────────────────────────────────────────────────

    private AssessmentListResponse toListResponse(Assessment a, Student student) {
        Optional<AssessmentResult> best = student == null ? Optional.empty() :
                assessmentResultRepository.findTopByStudent_IdAndAssessment_IdOrderByCreatedAtDesc(
                        student.getId(), a.getId());
        return AssessmentListResponse.builder()
                .id(a.getId())
                .title(a.getTitle())
                .description(a.getDescription())
                .type(a.getType())
                .typeLabel(fmtType(a.getType()))
                .difficulty(a.getDifficulty())
                .difficultyLabel(cap(a.getDifficulty().name()))
                .durationMinutes(a.getDurationMinutes())
                .totalMarks(a.getTotalMarks())
                .passingMarks(a.getPassingMarks())
                .questionCount(questionRepository.countByAssessment_Id(a.getId()))
                .skillNames(a.getSkills().stream().map(Skill::getName).collect(Collectors.toList()))
                .alreadyAttempted(best.isPresent())
                .bestScore(best.map(AssessmentResult::getPercentage).orElse(null))
                .passed(best.map(AssessmentResult::isPassed).orElse(null))
                .build();
    }

    private void checkAndAwardBadges(Student student, Assessment assessment,
                                      double percentage, boolean passed) {
        long totalDone = assessmentResultRepository.countByStudentId(student.getId());
        if (totalDone == 1) award(student, "First Step");
        if (totalDone >= 5) award(student, "Fast Learner");
        if (percentage > 90 && assessment.getType() == AssessmentType.CODING) award(student, "Code Warrior");

        studentSkillRepository.findByStudent_Id(student.getId()).forEach(ss -> {
            if ("Java".equals(ss.getSkill().getName()) && ss.getProficiencyScore() >= 80) award(student, "Java Master");
            if ("SQL".equals(ss.getSkill().getName()) && ss.getProficiencyScore() >= 80) award(student, "SQL Ninja");
        });
    }

    private void award(Student student, String badgeName) {
        badgeRepository.findByName(badgeName).ifPresent(badge -> {
            if (studentBadgeRepository.existsByStudent_IdAndBadge_Id(student.getId(), badge.getId())) return;
            studentBadgeRepository.save(StudentBadge.builder().student(student).badge(badge).build());
            student.setTotalXpPoints(student.getTotalXpPoints() + badge.getXpReward());
            studentRepository.save(student);
            notificationRepository.save(Notification.builder()
                    .user(student.getUser())
                    .title("Badge Earned: " + badge.getName() + " " + badge.getIcon())
                    .message(badge.getDescription() + " +" + badge.getXpReward() + " XP!")
                    .type(NotificationType.ACHIEVEMENT).read(false).build());
        });
    }

    private int calcXp(double pct, DifficultyLevel diff) {
        int base = (int) (pct / 2);
        return base * switch (diff) { case EASY -> 1; case MEDIUM -> 2; case HARD -> 3; };
    }

    private double round(double v) { return Math.round(v * 10.0) / 10.0; }

    private String cap(String s) {
        if (s == null || s.isBlank()) return s;
        return s.charAt(0) + s.substring(1).toLowerCase();
    }

    private String fmtType(AssessmentType t) {
        return switch (t) {
            case MCQ -> "MCQ";
            case CODING -> "Coding";
            case APTITUDE -> "Aptitude";
            case COMMUNICATION -> "Communication";
            case DEBUGGING -> "Debugging";
            case PROJECT -> "Project";
        };
    }
}
