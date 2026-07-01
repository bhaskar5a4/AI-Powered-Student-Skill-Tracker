package com.skilltrack.controller;

import com.skilltrack.entity.*;
import com.skilltrack.repository.*;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/student")
@RequiredArgsConstructor
public class ChatbotController {

    private final StudentRepository studentRepository;
    private final CompanyDriveRepository companyDriveRepository;

    @PostMapping("/chat")
    public ResponseEntity<Map<String, String>> chat(
            HttpSession session,
            @RequestBody Map<String, String> body) {

        User user = (User) session.getAttribute("user");
        if (user == null) {
            return ResponseEntity.ok(Map.of("reply", "Please log in to use the assistant."));
        }

        String message = body.getOrDefault("message", "").toLowerCase().trim();
        Optional<Student> studentOpt = studentRepository.findByUser_Email(user.getEmail());
        List<CompanyDrive> allDrives = companyDriveRepository.findAllByOrderByVisitDateAsc();
        String reply = generateReply(message, studentOpt.orElse(null), user, allDrives);

        return ResponseEntity.ok(Map.of("reply", reply));
    }

    private String generateReply(String msg, Student student, User user, List<CompanyDrive> allDrives) {

        if (student == null) {
            if (msg.contains("hello") || msg.contains("hi")) {
                return "Hello " + user.getName().split(" ")[0] + "! Your student profile isn't set up yet. Please complete registration.";
            }
            return "I couldn't find your student profile. Please complete your registration first.";
        }

        String firstName = user.getName().split(" ")[0];

        // ── Greetings ──────────────────────────────────────────────────────────
        if (msg.contains("hello") || msg.contains("hi") || msg.contains("hey") || msg.isEmpty()) {
            return "Hello " + firstName + "! I'm your SkillTrack assistant.\nAsk me about your skills, placement readiness, any company in the Drives section, or coding tips!";
        }

        // ── Company-specific lookup from database ──────────────────────────────
        // Check message against every drive company name in DB
        Optional<CompanyDrive> matchedDrive = allDrives.stream()
                .filter(d -> msg.contains(d.getCompanyName().toLowerCase()))
                .findFirst();

        if (matchedDrive.isPresent()) {
            return buildDriveInfo(matchedDrive.get(), student);
        }

        // ── All drives / upcoming companies ────────────────────────────────────
        if (msg.contains("drive") || msg.contains("campus") || msg.contains("company visit")
                || msg.contains("hiring") || msg.contains("companies coming")
                || msg.contains("upcoming companies") || msg.contains("which companies")
                || msg.contains("all companies") || msg.contains("placement drive")) {
            return buildAllDrivesSummary(allDrives, student);
        }

        // ── Placement readiness ────────────────────────────────────────────────
        if (msg.contains("placement") || msg.contains("ready") || msg.contains("readiness")) {
            double r = student.getPlacementReadiness();
            if (r >= 80) return "Your placement readiness is " + (int) r + "%. Excellent — you're well-prepared! Apply confidently to drives in the Drives section.";
            if (r >= 60) return "Your placement readiness is " + (int) r + "%. You're on track! Complete more assessments and add missing skills to push above 80%.";
            return "Your placement readiness is " + (int) r + "%. Focus on completing assessments regularly and filling in your profile (LinkedIn, GitHub, CGPA) to improve this.";
        }

        // ── Skill score ────────────────────────────────────────────────────────
        if (msg.contains("skill score")) {
            double s = student.getSkillScore();
            return "Your skill score is " + String.format("%.1f", s) + "/100. " +
                    (s >= 70 ? "Great score! Keep taking assessments to push it higher." :
                     "Practice regularly and take skill assessments to improve this.");
        }

        // ── CGPA ───────────────────────────────────────────────────────────────
        if (msg.contains("cgpa") || msg.contains("gpa") || msg.contains("marks")) {
            double cgpa = student.getCgpa() != null ? student.getCgpa() : 0;
            // Check eligible vs ineligible drives
            long eligible = allDrives.stream()
                    .filter(d -> d.getMinCgpa() == null || cgpa >= d.getMinCgpa())
                    .count();
            String driveInfo = allDrives.isEmpty() ? "" : "\nYou're eligible for " + eligible + "/" + allDrives.size() + " scheduled drives.";
            if (cgpa >= 8.0) return "Your CGPA is " + cgpa + " — excellent! Eligible for top product companies." + driveInfo;
            if (cgpa >= 6.5) return "Your CGPA is " + cgpa + ". Good — eligible for most service companies." + driveInfo;
            if (cgpa >= 6.0) return "Your CGPA is " + cgpa + ". Meets the minimum for service companies. Aim for 7.0+ for better options." + driveInfo;
            return "Your CGPA is " + cgpa + ". Many companies require 6.0+. Prioritize academics alongside skills." + driveInfo;
        }

        // ── Eligibility check ──────────────────────────────────────────────────
        if (msg.contains("eligible") || msg.contains("can i apply") || msg.contains("qualify")) {
            return buildEligibilitySummary(allDrives, student);
        }

        // ── DSA / Algorithms ───────────────────────────────────────────────────
        if (msg.contains("dsa") || msg.contains("data structure") || msg.contains("algorithm")) {
            return "To master DSA:\n1. Start with Arrays, Strings, Linked Lists\n2. Solve 2-3 LeetCode problems daily\n3. Learn Big-O complexity analysis\n4. Progress: Arrays → Trees → Graphs → DP\n5. Target 150+ problems before placements\n\nCheck the Daily Challenges section for today's problem!";
        }

        // ── Java ───────────────────────────────────────────────────────────────
        if (msg.contains("java") && !msg.contains("javascript")) {
            return "To improve Java:\n1. Practice on LeetCode & HackerRank\n2. Build a REST API project with Spring Boot\n3. Master OOP, Collections, Streams\n4. Take the Java assessment in Assessments tab\n5. Learn design patterns — valued in interviews!";
        }

        // ── Python ─────────────────────────────────────────────────────────────
        if (msg.contains("python")) {
            return "To improve Python:\n1. Practice on HackerRank & CodeChef\n2. Learn pandas & numpy for data analysis\n3. Build automation or web scraping scripts\n4. Explore Django or Flask\n5. Take the Python assessment here in SkillTrack!";
        }

        // ── JavaScript / Frontend ──────────────────────────────────────────────
        if (msg.contains("javascript") || msg.contains(" js") || msg.contains("react") || msg.contains("frontend")) {
            return "For Frontend/JavaScript:\n1. Master HTML, CSS, JS fundamentals\n2. Learn React.js or Vue.js\n3. Build 2-3 portfolio projects\n4. Integrate REST APIs\n5. Host on GitHub Pages or Vercel";
        }

        // ── SQL / Database ─────────────────────────────────────────────────────
        if (msg.contains("sql") || msg.contains("database") || msg.contains("mysql")) {
            return "To improve SQL/Database skills:\n1. Practice on HackerRank SQL track\n2. Master JOINs, subqueries, window functions\n3. Understand indexing and query optimization\n4. Study normalization (1NF → 3NF)\n5. Build a project with MySQL";
        }

        // ── Assessments ────────────────────────────────────────────────────────
        if (msg.contains("assessment") || msg.contains("test") || msg.contains("exam")) {
            int done = student.getCompletedAssessments();
            return "You've completed " + done + " assessment" + (done != 1 ? "s" : "") + ". " +
                    (done < 3 ? "Take more — each one boosts your placement readiness and demonstrates consistent learning!" :
                     "Good progress! Regular assessments show recruiters you're actively improving.");
        }

        // ── XP / Streak ────────────────────────────────────────────────────────
        if (msg.contains("xp") || msg.contains("points") || msg.contains("gamif")) {
            return "You have " + student.getTotalXpPoints() + " XP — Rank #" + student.getGlobalRank() + "!\nEarn more XP by completing assessments and maintaining your daily streak!";
        }

        if (msg.contains("streak")) {
            int streak = student.getStreakDays();
            if (streak >= 14) return "Incredible " + streak + "-day streak! Consistency is the key to placement success!";
            if (streak >= 7) return "Great " + streak + "-day streak! Keep going — 14 days unlocks the consistency badge!";
            return "Your current streak is " + streak + " days. Log in daily and solve challenges to build a strong streak!";
        }

        // ── Profile ────────────────────────────────────────────────────────────
        if (msg.contains("profile") || msg.contains("linkedin") || msg.contains("github") || msg.contains("resume")) {
            List<String> missing = new ArrayList<>();
            if (!student.isLinkedinConnected()) missing.add("LinkedIn");
            if (!student.isGithubConnected()) missing.add("GitHub");
            if (!student.isResumeUploaded()) missing.add("Resume");
            if (missing.isEmpty()) return "Your profile is complete! A complete profile boosts visibility to recruiters.";
            return "Your profile is missing: " + String.join(", ", missing) + ". Complete these in the Profile section to boost placement readiness!";
        }

        // ── Improve / tips ─────────────────────────────────────────────────────
        if (msg.contains("improve") || msg.contains("better") || msg.contains("tips") || msg.contains("how to")) {
            return "Personalized tips for " + firstName + ":\n" +
                    "1. Complete 1 assessment per week\n" +
                    "2. Practice DSA daily (LeetCode / Daily Challenges)\n" +
                    "3. Update LinkedIn & GitHub profiles\n" +
                    "4. Aim for skill score above 70\n" +
                    "5. Target placement readiness above 80%\n" +
                    "6. Check Drives for company requirements and JDs";
        }

        // ── Thanks ─────────────────────────────────────────────────────────────
        if (msg.contains("thank") || msg.contains("thanks")) {
            return "You're welcome, " + firstName + "! Keep learning and stay consistent. You've got this!";
        }

        // ── Default ────────────────────────────────────────────────────────────
        String driveHint = allDrives.isEmpty() ? "" : "\n• Ask about a specific company (e.g. \"Tell me about " + allDrives.get(0).getCompanyName() + "\")";
        return "I can help you with:\n• Placement readiness & CGPA check\n• Skill improvement (Java, DSA, SQL…)\n• Upcoming campus drives & eligibility" + driveHint + "\n• Profile & resume tips\n• XP, streaks & assessments\n\nWhat would you like to know?";
    }

    private String buildDriveInfo(CompanyDrive d, Student student) {
        StringBuilder sb = new StringBuilder();
        sb.append(d.getCompanyName());
        if (d.getJobRole() != null) sb.append(" — ").append(d.getJobRole());
        sb.append("\n");

        sb.append("Status: ").append(d.getStatus().name()).append("\n");
        if (d.getVisitDate() != null) sb.append("Visit Date: ").append(d.getVisitDate()).append("\n");
        if (d.getPackageRange() != null) sb.append("Package: ").append(d.getPackageRange()).append("\n");
        if (d.getMinCgpa() != null) sb.append("Min CGPA: ").append(d.getMinCgpa()).append("\n");
        if (d.getAllowedBranches() != null) sb.append("Branches: ").append(d.getAllowedBranches()).append("\n");

        if (!d.getRequiredSkills().isEmpty()) {
            String skills = d.getRequiredSkills().stream().map(Skill::getName).collect(Collectors.joining(", "));
            sb.append("Required Skills: ").append(skills).append("\n");
        }

        if (d.getDescription() != null && !d.getDescription().isBlank()) {
            sb.append("\n").append(d.getDescription().trim()).append("\n");
        }

        if (d.getJdUrl() != null) sb.append("\nJD available — check the Drives section to download it.\n");
        if (d.getApplyUrl() != null) sb.append("Apply link available in the Drives section.\n");

        // Eligibility check
        if (student != null) {
            double cgpa = student.getCgpa() != null ? student.getCgpa() : 0;
            sb.append("\n");
            if (d.getMinCgpa() != null) {
                if (cgpa >= d.getMinCgpa()) {
                    sb.append("Your CGPA (" + cgpa + ") meets the requirement — you're eligible!");
                } else {
                    sb.append("Your CGPA (" + cgpa + ") is below the minimum (" + d.getMinCgpa() + ") for this drive.");
                }
            } else {
                sb.append("No CGPA cutoff listed — check the Drives section for full eligibility details.");
            }
        }

        return sb.toString();
    }

    private String buildAllDrivesSummary(List<CompanyDrive> allDrives, Student student) {
        if (allDrives.isEmpty()) {
            return "No company drives are scheduled yet. Check back soon or visit the Drives section!";
        }

        double cgpa = (student != null && student.getCgpa() != null) ? student.getCgpa() : 0;

        StringBuilder sb = new StringBuilder("Upcoming campus drives:\n\n");
        allDrives.stream()
                .filter(d -> d.getStatus().name().equals("UPCOMING") || d.getStatus().name().equals("OPEN"))
                .limit(6)
                .forEach(d -> {
                    boolean eligible = d.getMinCgpa() == null || cgpa >= d.getMinCgpa();
                    sb.append(eligible ? "✓ " : "✗ ").append(d.getCompanyName());
                    if (d.getJobRole() != null) sb.append(" (").append(d.getJobRole()).append(")");
                    if (d.getVisitDate() != null) sb.append(" — ").append(d.getVisitDate());
                    if (d.getPackageRange() != null) sb.append(" | ").append(d.getPackageRange());
                    if (d.getJdUrl() != null) sb.append(" [JD available]");
                    sb.append("\n");
                });

        sb.append("\n✓ = CGPA eligible | ✗ = below cutoff");
        sb.append("\nAsk me about any specific company for details!");
        return sb.toString();
    }

    private String buildEligibilitySummary(List<CompanyDrive> allDrives, Student student) {
        if (allDrives.isEmpty()) return "No drives scheduled yet. Check back soon!";

        double cgpa = student.getCgpa() != null ? student.getCgpa() : 0;
        List<CompanyDrive> eligible = allDrives.stream()
                .filter(d -> d.getMinCgpa() == null || cgpa >= d.getMinCgpa())
                .collect(Collectors.toList());
        List<CompanyDrive> ineligible = allDrives.stream()
                .filter(d -> d.getMinCgpa() != null && cgpa < d.getMinCgpa())
                .collect(Collectors.toList());

        StringBuilder sb = new StringBuilder("Eligibility summary (CGPA: " + cgpa + "):\n\n");

        if (!eligible.isEmpty()) {
            sb.append("Eligible drives (" + eligible.size() + "):\n");
            eligible.forEach(d -> sb.append("✓ ").append(d.getCompanyName())
                    .append(d.getPackageRange() != null ? " — " + d.getPackageRange() : "").append("\n"));
        }
        if (!ineligible.isEmpty()) {
            sb.append("\nBelow CGPA cutoff (" + ineligible.size() + "):\n");
            ineligible.forEach(d -> sb.append("✗ ").append(d.getCompanyName())
                    .append(" (needs ").append(d.getMinCgpa()).append(")").append("\n"));
        }

        sb.append("\nVisit the Drives section for skill gap analysis and JD downloads!");
        return sb.toString();
    }
}
