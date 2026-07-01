package com.skilltrack.controller;

import com.skilltrack.entity.*;
import com.skilltrack.enums.SkillLevel;
import com.skilltrack.repository.*;
import com.skilltrack.service.CareerRoadmapService;
import com.skilltrack.service.CodingPlatformService;
import com.skilltrack.service.SmartRecommendationService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/student")
@RequiredArgsConstructor
public class StudentMvcController {

    private final StudentRepository studentRepository;
    private final SkillRepository skillRepository;
    private final AssessmentRepository assessmentRepository;
    private final AssessmentResultRepository assessmentResultRepository;
    private final NotificationRepository notificationRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final RecommendationRepository recommendationRepository;
    private final CompanyDriveRepository companyDriveRepository;
    private final DepartmentRepository departmentRepository;
    private final ResourceRepository resourceRepository;
    private final DailyChallengeRepository dailyChallengeRepository;
    private final CodingPlatformService codingPlatformService;
    private final SmartRecommendationService recommendationService;
    private final CareerRoadmapService careerRoadmapService;

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        Optional<Student> studentOpt = studentRepository.findByUser_Email(user.getEmail());

        if (studentOpt.isEmpty()) {
            model.addAttribute("user", user);
            model.addAttribute("totalSkills", 0);
            model.addAttribute("skillScore", 0.0);
            model.addAttribute("assessmentsDone", 0);
            model.addAttribute("rank", 0);
            model.addAttribute("unreadNotifications", 0);
            model.addAttribute("recentSkills", List.of());
            model.addAttribute("leaderboard", List.of());
            model.addAttribute("skillLabels", "[]");
            model.addAttribute("skillScores", "[]");
            return "student/dashboard";
        }

        Student student = studentOpt.get();
        List<StudentSkill> studentSkills = studentSkillRepository.findByStudent_IdOrderByProficiencyScoreDesc(student.getId());
        long unreadCount = notificationRepository.countByUser_IdAndReadFalse(user.getId());
        List<Student> leaderboard = studentRepository.findTopPerformers();

        List<StudentSkill> topSkills = studentSkills.stream().limit(6).collect(Collectors.toList());
        String skillLabels = topSkills.stream()
                .map(ss -> "\"" + ss.getSkill().getName() + "\"")
                .collect(Collectors.joining(",", "[", "]"));
        String skillScoresJson = topSkills.stream()
                .map(ss -> String.valueOf(ss.getProficiencyScore()))
                .collect(Collectors.joining(",", "[", "]"));

        model.addAttribute("user", user);
        model.addAttribute("student", student);
        model.addAttribute("totalSkills", student.getTotalSkillsTracked());
        model.addAttribute("skillScore", student.getSkillScore());
        model.addAttribute("assessmentsDone", student.getCompletedAssessments());
        model.addAttribute("rank", student.getGlobalRank());
        model.addAttribute("unreadNotifications", unreadCount);
        model.addAttribute("recentSkills", studentSkills.stream().limit(5).collect(Collectors.toList()));
        model.addAttribute("leaderboard", leaderboard.stream().limit(5).collect(Collectors.toList()));
        model.addAttribute("skillLabels", skillLabels);
        model.addAttribute("skillScores", skillScoresJson);
        model.addAttribute("placementReadiness", student.getPlacementReadiness());
        return "student/dashboard";
    }

    @GetMapping("/skills")
    public String skills(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        Optional<Student> studentOpt = studentRepository.findByUser_Email(user.getEmail());
        Student student = studentOpt.orElse(null);

        List<StudentSkill> studentSkills = studentOpt
                .map(s -> studentSkillRepository.findByStudent_IdOrderByProficiencyScoreDesc(s.getId()))
                .orElse(List.of());

        Set<Long> trackedIds = studentSkills.stream()
                .map(ss -> ss.getSkill().getId())
                .collect(Collectors.toSet());
        List<Skill> availableSkills = skillRepository.findAll().stream()
                .filter(sk -> sk.isActive() && !trackedIds.contains(sk.getId()))
                .collect(Collectors.toList());

        model.addAttribute("user", user);
        model.addAttribute("student", student);
        model.addAttribute("studentSkills", studentSkills);
        model.addAttribute("availableSkills", availableSkills);
        model.addAttribute("beginnerCount",
                studentSkills.stream().filter(ss -> ss.getLevel() == SkillLevel.BEGINNER).count());
        model.addAttribute("intermediateCount",
                studentSkills.stream().filter(ss -> ss.getLevel() == SkillLevel.INTERMEDIATE).count());
        model.addAttribute("advancedCount",
                studentSkills.stream().filter(ss -> ss.getLevel() == SkillLevel.ADVANCED).count());
        return "student/skills";
    }

    @PostMapping("/skills/sync-platform")
    public String syncPlatform(HttpSession session,
                               @RequestParam String platform,
                               @RequestParam(required = false) String username,
                               RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        Optional<Student> studentOpt = studentRepository.findByUser_Email(user.getEmail());
        if (studentOpt.isEmpty()) {
            ra.addFlashAttribute("errorMessage", "Student profile not found.");
            return "redirect:/student/skills";
        }
        Student student = studentOpt.get();

        // Save the username if provided (strip leading @ characters)
        if (username != null && !username.isBlank()) {
            String cleanUsername = username.trim().replaceAll("^@+", "");
            switch (platform.toLowerCase()) {
                case "leetcode"   -> student.setLeetcodeUsername(cleanUsername);
                case "github"     -> student.setGithubUsername(cleanUsername);
                case "hackerrank" -> student.setHackerrankUsername(cleanUsername);
                case "codechef"   -> student.setCodechefUsername(cleanUsername);
            }
            studentRepository.save(student);
        }

        String result = codingPlatformService.sync(student, platform);
        recalculateStudentSkillStats(student);

        if (result.toLowerCase().contains("fail") || result.toLowerCase().contains("error")
                || result.toLowerCase().contains("not found")) {
            ra.addFlashAttribute("errorMessage", result);
        } else {
            ra.addFlashAttribute("successMessage", result);
        }
        return "redirect:/student/skills";
    }

    @PostMapping("/skills/add")
    public String addSkill(HttpSession session,
                           @RequestParam Long skillId,
                           @RequestParam String level,
                           RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        Optional<Student> studentOpt = studentRepository.findByUser_Email(user.getEmail());
        if (studentOpt.isEmpty()) {
            ra.addFlashAttribute("errorMessage", "Student profile not found.");
            return "redirect:/student/skills";
        }
        Student student = studentOpt.get();

        List<StudentSkill> existing = studentSkillRepository.findByStudent_IdOrderByProficiencyScoreDesc(student.getId());
        boolean alreadyTracked = existing.stream().anyMatch(ss -> ss.getSkill().getId().equals(skillId));
        if (alreadyTracked) {
            ra.addFlashAttribute("errorMessage", "You've already added this skill.");
            return "redirect:/student/skills";
        }

        Optional<Skill> skillOpt = skillRepository.findById(skillId);
        if (skillOpt.isEmpty()) {
            ra.addFlashAttribute("errorMessage", "Skill not found.");
            return "redirect:/student/skills";
        }

        SkillLevel skillLevel = SkillLevel.valueOf(level);
        int proficiency = switch (skillLevel) {
            case BEGINNER -> 35;
            case INTERMEDIATE -> 65;
            case ADVANCED -> 90;
        };

        StudentSkill ss = StudentSkill.builder()
                .student(student)
                .skill(skillOpt.get())
                .level(skillLevel)
                .proficiencyScore(proficiency)
                .progressPercentage(proficiency)
                .build();
        studentSkillRepository.save(ss);
        recalculateStudentSkillStats(student);

        ra.addFlashAttribute("successMessage", skillOpt.get().getName() + " added to your skills!");
        return "redirect:/student/skills";
    }

    @PostMapping("/skills/{id}/remove")
    public String removeSkill(HttpSession session,
                              @PathVariable Long id,
                              RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        Optional<Student> studentOpt = studentRepository.findByUser_Email(user.getEmail());
        if (studentOpt.isEmpty()) return "redirect:/student/skills";
        studentSkillRepository.deleteById(id);
        recalculateStudentSkillStats(studentOpt.get());
        ra.addFlashAttribute("successMessage", "Skill removed.");
        return "redirect:/student/skills";
    }

    private void recalculateStudentSkillStats(Student student) {
        List<StudentSkill> skills = studentSkillRepository.findByStudent_IdOrderByProficiencyScoreDesc(student.getId());
        student.setTotalSkillsTracked(skills.size());
        double avg = skills.isEmpty() ? 0.0
                : skills.stream().mapToInt(StudentSkill::getProficiencyScore).average().orElse(0.0);
        student.setSkillScore(Math.round(avg * 10.0) / 10.0);
        studentRepository.save(student);
    }

    @GetMapping("/career")
    public String career(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        Optional<Student> studentOpt = studentRepository.findByUser_Email(user.getEmail());
        Student student = studentOpt.orElse(null);

        String role = (student != null && student.getTargetRole() != null)
                ? student.getTargetRole()
                : CareerRoadmapService.ALL_PATHS.get(0).name();

        CareerRoadmapService.RoadmapResult result = student != null
                ? careerRoadmapService.compute(student, role)
                : null;

        model.addAttribute("user", user);
        model.addAttribute("student", student);
        model.addAttribute("allPaths", CareerRoadmapService.ALL_PATHS);
        model.addAttribute("selectedRole", role);
        model.addAttribute("roadmap", result);
        return "student/career";
    }

    @PostMapping("/career/select")
    public String selectCareerRole(HttpSession session,
                                   @RequestParam String roleName,
                                   RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        studentRepository.findByUser_Email(user.getEmail()).ifPresent(student -> {
            student.setTargetRole(roleName);
            studentRepository.save(student);
        });
        return "redirect:/student/career";
    }

    @GetMapping("/leaderboard")
    public String leaderboard(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        List<Student> students = studentRepository.findTopPerformers();

        model.addAttribute("user", user);
        model.addAttribute("students", students);
        return "student/leaderboard";
    }

    @GetMapping("/notifications")
    public String notifications(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        List<Notification> notifications = notificationRepository.findByUser_IdOrderByCreatedAtDesc(user.getId());

        // Mark all as read when the page is opened
        notifications.stream().filter(n -> !n.isRead()).forEach(n -> {
            n.setRead(true);
            notificationRepository.save(n);
        });

        model.addAttribute("user", user);
        model.addAttribute("notifications", notifications);
        return "student/notifications";
    }

    @GetMapping("/profile")
    public String profile(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        Optional<Student> studentOpt = studentRepository.findByUser_Email(user.getEmail());
        List<StudentSkill> studentSkills = studentOpt
                .map(s -> studentSkillRepository.findByStudent_IdOrderByProficiencyScoreDesc(s.getId()))
                .orElse(List.of());

        model.addAttribute("user", user);
        studentOpt.ifPresent(s -> model.addAttribute("student", s));
        model.addAttribute("studentSkills", studentSkills);
        model.addAttribute("departments", departmentRepository.findAll());
        return "student/profile";
    }

    @PostMapping("/profile/update")
    public String updateProfile(HttpSession session,
                                @RequestParam(required = false) String registrationNumber,
                                @RequestParam(required = false) Long departmentId,
                                @RequestParam(required = false) String batch,
                                @RequestParam(required = false) Integer currentSemester,
                                @RequestParam(required = false) Double cgpa,
                                @RequestParam(required = false) String linkedinUrl,
                                @RequestParam(required = false) String githubUrl,
                                @RequestParam(required = false) String portfolioUrl,
                                RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        Optional<Student> studentOpt = studentRepository.findByUser_Email(user.getEmail());

        if (studentOpt.isEmpty()) {
            ra.addFlashAttribute("errorMessage", "Student profile not found.");
            return "redirect:/student/profile";
        }

        Student student = studentOpt.get();
        if (registrationNumber != null && !registrationNumber.isBlank()) student.setRegistrationNumber(registrationNumber.trim());
        if (batch != null && !batch.isBlank()) student.setBatch(batch.trim());
        if (currentSemester != null) student.setCurrentSemester(currentSemester);
        if (cgpa != null) student.setCgpa(cgpa);
        if (linkedinUrl != null && !linkedinUrl.isBlank()) { student.setLinkedinUrl(linkedinUrl.trim()); student.setLinkedinConnected(true); }
        if (githubUrl != null && !githubUrl.isBlank()) { student.setGithubUrl(githubUrl.trim()); student.setGithubConnected(true); }
        if (portfolioUrl != null && !portfolioUrl.isBlank()) student.setPortfolioUrl(portfolioUrl.trim());
        if (departmentId != null) departmentRepository.findById(departmentId).ifPresent(student::setDepartment);

        studentRepository.save(student);
        ra.addFlashAttribute("successMessage", "Profile updated successfully!");
        return "redirect:/student/profile";
    }

    @GetMapping("/recommendations")
    public String recommendations(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        Optional<Student> studentOpt = studentRepository.findByUser_Email(user.getEmail());

        List<Recommendation> recs = studentOpt
                .map(s -> recommendationService.refresh(s))
                .orElse(List.of());

        model.addAttribute("user", user);
        model.addAttribute("recommendations", recs);
        return "student/recommendations";
    }

    @GetMapping("/resources")
    public String resources(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        List<Resource> allResources = resourceRepository.findByActiveTrueOrderByCreatedAtDesc();
        List<Skill> skills = skillRepository.findAll();

        model.addAttribute("user", user);
        model.addAttribute("resources", allResources);
        model.addAttribute("skills", skills);
        return "student/resources";
    }

    @GetMapping("/challenges")
    public String challenges(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        List<DailyChallenge> todayList = dailyChallengeRepository.findByDate(java.time.LocalDate.now());
        List<DailyChallenge> allChallenges = dailyChallengeRepository.findAllByOrderByChallengeDateDescCreatedAtDesc();

        model.addAttribute("user", user);
        model.addAttribute("todayChallenge", todayList.isEmpty() ? null : todayList.get(0));
        model.addAttribute("challenges", allChallenges);
        return "student/challenges";
    }

    @GetMapping("/drives")
    public String drives(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        List<CompanyDrive> drives = companyDriveRepository.findAllByOrderByVisitDateAsc();

        Optional<Student> studentOpt = studentRepository.findByUser_Email(user.getEmail());
        Set<Long> studentSkillIds = new HashSet<>();
        if (studentOpt.isPresent()) {
            studentSkillIds = studentSkillRepository
                    .findByStudent_IdOrderByProficiencyScoreDesc(studentOpt.get().getId())
                    .stream()
                    .map(ss -> ss.getSkill().getId())
                    .collect(Collectors.toSet());
        }

        final Set<Long> finalStudentSkillIds = studentSkillIds;
        Map<Long, Map<String, Object>> skillGap = new LinkedHashMap<>();
        for (CompanyDrive drive : drives) {
            List<Skill> met = drive.getRequiredSkills().stream()
                    .filter(s -> finalStudentSkillIds.contains(s.getId()))
                    .toList();
            List<Skill> gap = drive.getRequiredSkills().stream()
                    .filter(s -> !finalStudentSkillIds.contains(s.getId()))
                    .toList();
            Map<String, Object> gapData = new LinkedHashMap<>();
            gapData.put("met", met);
            gapData.put("gap", gap);
            skillGap.put(drive.getId(), gapData);
        }

        model.addAttribute("user", user);
        model.addAttribute("drives", drives);
        model.addAttribute("skillGap", skillGap);
        return "student/drives";
    }
}
