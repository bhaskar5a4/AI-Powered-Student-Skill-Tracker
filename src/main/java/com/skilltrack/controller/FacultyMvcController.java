package com.skilltrack.controller;

import com.skilltrack.entity.*;
import com.skilltrack.enums.*;
import com.skilltrack.repository.*;
import com.skilltrack.service.WeeklyPerformanceService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/faculty")
@RequiredArgsConstructor
public class FacultyMvcController {

    private final FacultyRepository facultyRepository;
    private final StudentRepository studentRepository;
    private final SkillRepository skillRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final ResourceRepository resourceRepository;
    private final DailyChallengeRepository dailyChallengeRepository;
    private final AssessmentRepository assessmentRepository;
    private final WeeklyGoalRepository weeklyGoalRepository;
    private final WeeklyPerformanceService weeklyPerformanceService;
    private final CompanyDriveRepository companyDriveRepository;

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        Optional<Faculty> facultyOpt = facultyRepository.findByUser_Email(user.getEmail());

        long totalStudents = studentRepository.count();
        Double avgReadinessRaw = studentRepository.findOverallAveragePlacementReadiness();
        double avgReadiness = avgReadinessRaw != null ? Math.round(avgReadinessRaw * 10.0) / 10.0 : 0.0;

        List<Student> allStudents = studentRepository.findTopPerformers();
        long readyCount = allStudents.stream().filter(s -> s.getPlacementReadiness() >= 80.0).count();
        long needsHelpCount = allStudents.stream().filter(s -> s.getPlacementReadiness() < 40.0).count();

        // Readiness distribution for Chart.js [0-20, 20-40, 40-60, 60-80, 80-100]
        long[] dist = {0, 0, 0, 0, 0};
        for (Student s : allStudents) {
            double r = s.getPlacementReadiness();
            if (r < 20) dist[0]++;
            else if (r < 40) dist[1]++;
            else if (r < 60) dist[2]++;
            else if (r < 80) dist[3]++;
            else dist[4]++;
        }
        String distributionJson = "[" + dist[0] + "," + dist[1] + "," + dist[2] + "," + dist[3] + "," + dist[4] + "]";

        // Skill gap: lowest avg proficiency skills first
        List<Map<String, Object>> skillGaps = new ArrayList<>();
        for (Skill skill : skillRepository.findAll()) {
            Double avg = studentSkillRepository.findAverageProficiencyBySkillId(skill.getId());
            if (avg != null) {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("skillName", skill.getName());
                entry.put("avgScore", Math.round(avg * 10.0) / 10.0);
                entry.put("icon", skill.getIcon());
                skillGaps.add(entry);
            }
        }
        skillGaps.sort(Comparator.comparingDouble(e -> (Double) e.get("avgScore")));

        List<DailyChallenge> todayList = dailyChallengeRepository.findByDate(LocalDate.now());
        DailyChallenge todayChallenge = todayList.isEmpty() ? null : todayList.get(0);

        List<Resource> myResources = resourceRepository.findByCreatedBy_IdOrderByCreatedAtDesc(user.getId());

        model.addAttribute("user", user);
        facultyOpt.ifPresent(f -> model.addAttribute("faculty", f));
        model.addAttribute("totalStudents", totalStudents);
        model.addAttribute("avgReadiness", avgReadiness);
        model.addAttribute("readyCount", readyCount);
        model.addAttribute("needsHelpCount", needsHelpCount);
        model.addAttribute("distributionJson", distributionJson);
        model.addAttribute("skillGaps", skillGaps.stream().limit(6).toList());
        model.addAttribute("todayChallenge", todayChallenge);
        model.addAttribute("myResources", myResources.stream().limit(5).toList());
        model.addAttribute("recentStudents", allStudents.stream().limit(8).toList());
        model.addAttribute("totalResources", resourceRepository.countByCreatedBy_Id(user.getId()));
        model.addAttribute("totalAssessments", assessmentRepository.countByActiveTrue());
        return "faculty/dashboard";
    }

    @GetMapping("/students")
    public String students(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        List<Student> students = studentRepository.findTopPerformers();
        model.addAttribute("user", user);
        model.addAttribute("students", students);
        return "faculty/students";
    }

    @GetMapping("/students/{id}")
    public String studentDetail(@PathVariable Long id, HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        Optional<Student> studentOpt = studentRepository.findById(id);
        if (studentOpt.isEmpty()) return "redirect:/faculty/students";

        Student student = studentOpt.get();
        List<StudentSkill> studentSkills = studentSkillRepository
                .findByStudent_IdOrderByProficiencyScoreDesc(student.getId());

        Set<Long> trackedSkillIds = studentSkills.stream()
                .map(ss -> ss.getSkill().getId()).collect(Collectors.toSet());

        List<Map<String, Object>> driveMatches = new ArrayList<>();
        for (CompanyDrive drive : companyDriveRepository.findAllByOrderByVisitDateAsc()) {
            Set<Long> driveSkillIds = drive.getRequiredSkills().stream()
                    .map(Skill::getId).collect(Collectors.toSet());
            boolean cgpaOk = drive.getMinCgpa() == null || student.getCgpa() == null
                    || student.getCgpa() >= drive.getMinCgpa();
            long matched = driveSkillIds.stream().filter(trackedSkillIds::contains).count();
            boolean skillOk = driveSkillIds.isEmpty() || matched > 0;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("drive", drive);
            m.put("cgpaOk", cgpaOk);
            m.put("matchedSkills", matched);
            m.put("totalRequired", (long) driveSkillIds.size());
            m.put("eligible", cgpaOk && skillOk);
            driveMatches.add(m);
        }
        driveMatches.sort((a, b) ->
                Boolean.compare(!(Boolean) b.get("eligible"), !(Boolean) a.get("eligible")));

        model.addAttribute("user", user);
        model.addAttribute("student", student);
        model.addAttribute("studentSkills", studentSkills);
        model.addAttribute("driveMatches", driveMatches);
        return "faculty/student-detail";
    }

    @GetMapping("/resources")
    public String resources(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        List<Resource> allResources = resourceRepository.findByActiveTrueOrderByCreatedAtDesc();
        List<Skill> skills = skillRepository.findAll();

        model.addAttribute("user", user);
        model.addAttribute("resources", allResources);
        model.addAttribute("skills", skills);
        model.addAttribute("resourceTypes", ResourceType.values());
        model.addAttribute("difficultyLevels", DifficultyLevel.values());
        return "faculty/resources";
    }

    @PostMapping("/resources/add")
    public String addResource(HttpSession session,
                              @RequestParam String title,
                              @RequestParam String url,
                              @RequestParam String type,
                              @RequestParam(required = false) String description,
                              @RequestParam(required = false) String difficulty,
                              @RequestParam(required = false) Long skillId,
                              RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");

        Resource resource = Resource.builder()
                .title(title.trim())
                .url(url.trim())
                .type(ResourceType.valueOf(type))
                .description(description)
                .difficulty(difficulty != null && !difficulty.isBlank() ? DifficultyLevel.valueOf(difficulty) : null)
                .createdBy(user)
                .active(true)
                .build();

        if (skillId != null) {
            skillRepository.findById(skillId).ifPresent(resource::setSkill);
        }

        resourceRepository.save(resource);
        ra.addFlashAttribute("successMessage", "Resource \"" + title + "\" shared successfully!");
        return "redirect:/faculty/resources";
    }

    @PostMapping("/resources/{id}/delete")
    public String deleteResource(@PathVariable Long id, RedirectAttributes ra) {
        resourceRepository.findById(id).ifPresent(r -> {
            r.setActive(false);
            resourceRepository.save(r);
        });
        ra.addFlashAttribute("successMessage", "Resource removed.");
        return "redirect:/faculty/resources";
    }

    @GetMapping("/challenges")
    public String challenges(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        List<DailyChallenge> challenges = dailyChallengeRepository.findAllByOrderByChallengeDateDescCreatedAtDesc();
        List<DailyChallenge> todayList = dailyChallengeRepository.findByDate(LocalDate.now());

        model.addAttribute("user", user);
        model.addAttribute("challenges", challenges);
        model.addAttribute("todayChallenge", todayList.isEmpty() ? null : todayList.get(0));
        model.addAttribute("difficultyLevels", DifficultyLevel.values());
        return "faculty/challenges";
    }

    @PostMapping("/challenges/add")
    public String addChallenge(HttpSession session,
                               @RequestParam String title,
                               @RequestParam String problemUrl,
                               @RequestParam(required = false, defaultValue = "OTHER") String platform,
                               @RequestParam(required = false) String difficulty,
                               @RequestParam(required = false) String tags,
                               @RequestParam(required = false) String description,
                               @RequestParam(required = false) String challengeDate,
                               RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");

        DailyChallenge challenge = DailyChallenge.builder()
                .title(title.trim())
                .problemUrl(problemUrl.trim())
                .platform(platform)
                .difficulty(difficulty != null && !difficulty.isBlank() ? DifficultyLevel.valueOf(difficulty) : null)
                .tags(tags)
                .description(description)
                .challengeDate(challengeDate != null && !challengeDate.isBlank()
                        ? LocalDate.parse(challengeDate) : LocalDate.now())
                .postedBy(user)
                .build();

        dailyChallengeRepository.save(challenge);
        ra.addFlashAttribute("successMessage", "Challenge \"" + title + "\" posted!");
        return "redirect:/faculty/challenges";
    }

    @PostMapping("/challenges/schedule-week")
    public String scheduleWeek(HttpSession session,
                               @RequestParam("title") List<String> titles,
                               @RequestParam("problemUrl") List<String> problemUrls,
                               @RequestParam("platform") List<String> platforms,
                               @RequestParam(value = "difficulty", required = false) List<String> difficulties,
                               @RequestParam("challengeDate") List<String> challengeDates,
                               @RequestParam(value = "tags", required = false) List<String> tags,
                               RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");
        int saved = 0;
        for (int i = 0; i < titles.size(); i++) {
            String title = titles.get(i);
            String url = problemUrls.get(i);
            if (title == null || title.isBlank() || url == null || url.isBlank()) continue;
            String diff = (difficulties != null && i < difficulties.size()) ? difficulties.get(i) : null;
            String tag  = (tags != null && i < tags.size()) ? tags.get(i) : null;
            String dateStr = challengeDates.get(i);
            DailyChallenge ch = DailyChallenge.builder()
                    .title(title.trim())
                    .problemUrl(url.trim())
                    .platform(platforms.get(i))
                    .difficulty(diff != null && !diff.isBlank() ? DifficultyLevel.valueOf(diff) : null)
                    .challengeDate(dateStr != null && !dateStr.isBlank() ? LocalDate.parse(dateStr) : LocalDate.now().plusDays(i))
                    .tags(tag)
                    .postedBy(user)
                    .build();
            dailyChallengeRepository.save(ch);
            saved++;
        }
        ra.addFlashAttribute("successMessage", saved + " challenge(s) scheduled successfully!");
        return "redirect:/faculty/challenges";
    }

    @PostMapping("/challenges/{id}/delete")
    public String deleteChallenge(@PathVariable Long id, RedirectAttributes ra) {
        dailyChallengeRepository.deleteById(id);
        ra.addFlashAttribute("successMessage", "Challenge removed.");
        return "redirect:/faculty/challenges";
    }

    // ── Weekly Performance ────────────────────────────────────────────────────

    @GetMapping("/weekly")
    public String weekly(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        model.addAttribute("user", user);
        model.addAttribute("allGoals", weeklyGoalRepository.findAllByOrderByCreatedAtDesc());
        model.addAttribute("activeGoal", weeklyGoalRepository.findTopByActiveTrueOrderByCreatedAtDesc().orElse(null));
        model.addAttribute("totalStudents", studentRepository.count());
        return "faculty/weekly";
    }

    @PostMapping("/weekly/add")
    public String addWeeklyGoal(HttpSession session,
                                @RequestParam String title,
                                @RequestParam String description,
                                @RequestParam String weekStart,
                                @RequestParam String weekEnd,
                                @RequestParam int targetLeetcodeProblems,
                                @RequestParam int targetGithubRepos,
                                @RequestParam double targetSkillScore,
                                RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");

        // Deactivate previous goals
        weeklyGoalRepository.findAllByOrderByCreatedAtDesc().forEach(g -> {
            g.setActive(false);
            weeklyGoalRepository.save(g);
        });

        weeklyGoalRepository.save(WeeklyGoal.builder()
                .title(title)
                .description(description)
                .weekStart(LocalDate.parse(weekStart))
                .weekEnd(LocalDate.parse(weekEnd))
                .targetLeetcodeProblems(targetLeetcodeProblems)
                .targetGithubRepos(targetGithubRepos)
                .targetSkillScore(targetSkillScore)
                .active(true)
                .createdBy(user)
                .build());

        ra.addFlashAttribute("successMessage", "Weekly goal set! It will be auto-sent every Monday at 8 AM.");
        return "redirect:/faculty/weekly";
    }

    @PostMapping("/weekly/send-now")
    public String sendNow(RedirectAttributes ra) {
        int count = weeklyPerformanceService.triggerNow();
        if (count < 0) {
            ra.addFlashAttribute("errorMessage", "No active weekly goal found. Create one first.");
        } else {
            ra.addFlashAttribute("successMessage",
                    "Performance reports sent to " + count + " student(s)! They'll see it in Notifications.");
        }
        return "redirect:/faculty/weekly";
    }
}
