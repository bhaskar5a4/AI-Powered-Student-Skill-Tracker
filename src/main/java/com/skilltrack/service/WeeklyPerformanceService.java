package com.skilltrack.service;

import com.skilltrack.entity.*;
import com.skilltrack.enums.NotificationType;
import com.skilltrack.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class WeeklyPerformanceService {

    private final StudentRepository studentRepository;
    private final WeeklyGoalRepository weeklyGoalRepository;
    private final NotificationRepository notificationRepository;
    private final StudentSkillRepository studentSkillRepository;

    // ── Runs every Monday at 8:00 AM ──────────────────────────────────────────

    @Scheduled(cron = "0 0 8 * * MON")
    public void runWeeklyReport() {
        log.info("WeeklyPerformanceService: running scheduled weekly report");
        weeklyGoalRepository.findTopByActiveTrueOrderByCreatedAtDesc()
                .ifPresentOrElse(
                        goal -> {
                            List<Student> students = studentRepository.findAll();
                            int count = 0;
                            for (Student student : students) {
                                if (student.getUser() != null) {
                                    processStudent(student, goal);
                                    count++;
                                }
                            }
                            log.info("Weekly report sent to {} students", count);
                        },
                        () -> log.warn("No active weekly goal found — skipping weekly report")
                );
    }

    // ── Manual trigger (faculty "Send Now" button) ────────────────────────────

    public int triggerNow() {
        WeeklyGoal goal = weeklyGoalRepository.findTopByActiveTrueOrderByCreatedAtDesc()
                .orElse(null);
        if (goal == null) return -1;

        List<Student> students = studentRepository.findAll();
        int count = 0;
        for (Student student : students) {
            if (student.getUser() != null) {
                processStudent(student, goal);
                count++;
            }
        }
        return count;
    }

    // ── Per-student scoring + notification ────────────────────────────────────

    private void processStudent(Student student, WeeklyGoal goal) {
        int score = calculateScore(student, goal);
        String feedback = generateFeedback(student, score, goal);

        student.setLastWeeklyScore(score);
        student.setLastWeeklyFeedback(feedback);
        student.setLastWeeklyScoreDate(LocalDate.now());
        studentRepository.save(student);

        String week = goal.getWeekStart().format(DateTimeFormatter.ofPattern("dd MMM"));
        String title = "Weekly Performance Report — " + score + "/100";
        notificationRepository.save(Notification.builder()
                .user(student.getUser())
                .title(title)
                .message(feedback)
                .type(NotificationType.SYSTEM)
                .actionUrl("/student/dashboard")
                .build());
    }

    // ── Score calculation (0–100) ─────────────────────────────────────────────

    public int calculateScore(Student student, WeeklyGoal goal) {
        double leetcodeScore  = calcComponent(student.getLcTotalSolved(),  goal.getTargetLeetcodeProblems(), 35);
        double githubScore    = calcComponent(student.getGhPublicRepos(),  goal.getTargetGithubRepos(),      25);
        double skillScore     = (student.getSkillScore() / Math.max(goal.getTargetSkillScore(), 1.0)) * 30;
        skillScore = Math.min(skillScore, 30);

        int connected = 0;
        if (student.getLeetcodeUsername()   != null && !student.getLeetcodeUsername().isBlank())   connected++;
        if (student.getGithubUsername()     != null && !student.getGithubUsername().isBlank())     connected++;
        if (student.getHackerrankUsername() != null && !student.getHackerrankUsername().isBlank()) connected++;
        if (student.getCodechefUsername()   != null && !student.getCodechefUsername().isBlank())   connected++;
        double platformScore = (connected / 4.0) * 10;

        return (int) Math.round(leetcodeScore + githubScore + skillScore + platformScore);
    }

    private double calcComponent(Integer actual, int target, int maxPoints) {
        if (target <= 0 || actual == null) return 0;
        return Math.min(1.0, actual / (double) target) * maxPoints;
    }

    // ── Smart AI-style feedback generation ────────────────────────────────────

    public String generateFeedback(Student student, int score, WeeklyGoal goal) {
        String name = student.getUser() != null ? student.getUser().getName().split(" ")[0] : "Student";

        // Identify specific gaps
        boolean leetcodeGap = (student.getLcTotalSolved() == null || student.getLcTotalSolved() < goal.getTargetLeetcodeProblems());
        boolean githubGap   = (student.getGhPublicRepos() == null || student.getGhPublicRepos() < goal.getTargetGithubRepos());
        boolean skillGap    = student.getSkillScore() < goal.getTargetSkillScore();
        boolean noLeetcode  = student.getLeetcodeUsername() == null || student.getLeetcodeUsername().isBlank();
        boolean noGithub    = student.getGithubUsername()   == null || student.getGithubUsername().isBlank();

        String gap = buildGapMessage(student, goal, leetcodeGap, githubGap, skillGap, noLeetcode, noGithub);

        if (score >= 90) {
            return String.format(
                "Outstanding work this week, %s! You scored %d/100 — well above the weekly target. " +
                "Your consistency is what separates good developers from great ones. " +
                "Keep this momentum and you'll be placement-ready ahead of schedule. %s",
                name, score, score == 100 ? "Perfect score! 🏆" : "Almost perfect — keep pushing! 💪"
            );
        } else if (score >= 75) {
            return String.format(
                "Great effort this week, %s! Your score of %d/100 puts you in the top tier. " +
                "You're clearly putting in the work. %s " +
                "Keep refining your weak spots and you'll hit 90+ next week.",
                name, score, gap
            );
        } else if (score >= 55) {
            return String.format(
                "Good progress this week, %s — you scored %d/100. You're on track but there's room to grow. " +
                "%s " +
                "Set a daily coding habit (even 30 minutes) and your score will jump significantly next week.",
                name, score, gap
            );
        } else if (score >= 35) {
            return String.format(
                "Hi %s, your weekly score is %d/100 — below the target set by your faculty. " +
                "Don't get discouraged; here's exactly what to focus on: %s " +
                "Small consistent steps every day lead to big results. You can turn this around next week!",
                name, score, gap
            );
        } else {
            return String.format(
                "Urgent action needed, %s — your weekly score is %d/100. " +
                "This week's goal requires immediate attention. %s " +
                "Start today: open LeetCode or GitHub right now and complete at least ONE task. " +
                "Every journey starts with a single step — make yours today.",
                name, score, gap
            );
        }
    }

    private String buildGapMessage(Student student, WeeklyGoal goal,
                                   boolean leetcodeGap, boolean githubGap, boolean skillGap,
                                   boolean noLeetcode, boolean noGithub) {
        StringBuilder sb = new StringBuilder();

        if (noLeetcode) {
            sb.append("Connect your LeetCode account to track DSA progress. ");
        } else if (leetcodeGap) {
            int solved = student.getLcTotalSolved() != null ? student.getLcTotalSolved() : 0;
            sb.append(String.format("LeetCode: %d/%d problems solved — solve %d more to hit target. ",
                    solved, goal.getTargetLeetcodeProblems(), goal.getTargetLeetcodeProblems() - solved));
        }

        if (noGithub) {
            sb.append("Link your GitHub account to showcase your projects. ");
        } else if (githubGap) {
            int repos = student.getGhPublicRepos() != null ? student.getGhPublicRepos() : 0;
            sb.append(String.format("GitHub: %d/%d repos — push %d more project(s) this week. ",
                    repos, goal.getTargetGithubRepos(), goal.getTargetGithubRepos() - repos));
        }

        if (skillGap) {
            sb.append(String.format("Skill Score: %.1f/%.1f — sync your platforms or add skills to improve. ",
                    student.getSkillScore(), goal.getTargetSkillScore()));
        }

        return sb.length() > 0 ? "Focus areas: " + sb.toString().trim() : "Keep up the excellent work across all areas!";
    }
}
