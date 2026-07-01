package com.skilltrack.controller;

import com.skilltrack.entity.*;
import com.skilltrack.enums.DriveStatus;
import com.skilltrack.enums.NotificationType;
import com.skilltrack.enums.Role;
import com.skilltrack.enums.SkillCategory;
import com.skilltrack.repository.*;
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
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminMvcController {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final AssessmentRepository assessmentRepository;
    private final SkillRepository skillRepository;
    private final CompanyDriveRepository companyDriveRepository;
    private final NotificationRepository notificationRepository;
    private final StudentSkillRepository studentSkillRepository;

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");

        long totalStudents = userRepository.countByRole(Role.STUDENT);
        long totalFaculty = userRepository.countByRole(Role.FACULTY);
        long totalSkills = skillRepository.count();
        long totalAssessments = assessmentRepository.countByActiveTrue();
        List<Student> topPerformers = studentRepository.findTopPerformers();
        List<User> recentUsers = userRepository.findAll().stream()
                .sorted((a, b) -> {
                    if (a.getCreatedAt() == null || b.getCreatedAt() == null) return 0;
                    return b.getCreatedAt().compareTo(a.getCreatedAt());
                })
                .limit(5)
                .toList();

        model.addAttribute("user", user);
        model.addAttribute("totalStudents", totalStudents);
        model.addAttribute("totalFaculty", totalFaculty);
        model.addAttribute("totalSkills", totalSkills);
        model.addAttribute("totalAssessments", totalAssessments);
        model.addAttribute("topPerformers", topPerformers.stream().limit(5).toList());
        model.addAttribute("recentUsers", recentUsers);
        return "admin/dashboard";
    }

    @GetMapping("/users")
    public String users(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        List<User> allUsers = userRepository.findAll();

        model.addAttribute("user", user);
        model.addAttribute("users", allUsers);
        model.addAttribute("studentCount", userRepository.countByRole(Role.STUDENT));
        model.addAttribute("facultyCount", userRepository.countByRole(Role.FACULTY));
        model.addAttribute("adminCount", userRepository.countByRole(Role.ADMIN));
        return "admin/users";
    }

    @PostMapping("/users/{id}/toggle")
    public String toggleUser(@PathVariable Long id, RedirectAttributes ra) {
        Optional<User> userOpt = userRepository.findById(id);
        if (userOpt.isPresent()) {
            User u = userOpt.get();
            u.setEnabled(!u.isEnabled());
            userRepository.save(u);
            ra.addFlashAttribute("successMessage",
                    "User " + u.getName() + " has been " + (u.isEnabled() ? "enabled" : "disabled") + ".");
        }
        return "redirect:/admin/users";
    }

    @GetMapping("/drives")
    public String drives(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        List<CompanyDrive> drives = companyDriveRepository.findAllByOrderByVisitDateAsc();
        List<Skill> skills = skillRepository.findAll();

        // Preload all student skills once for efficient per-drive eligible counts
        Map<Long, Set<Long>> studentSkillMap = studentSkillRepository.findAll().stream()
                .collect(Collectors.groupingBy(
                        ss -> ss.getStudent().getId(),
                        Collectors.mapping(ss -> ss.getSkill().getId(), Collectors.toSet())));

        List<Student> allStudents = studentRepository.findTopPerformers();
        Map<Long, Long> driveEligibleCounts = new LinkedHashMap<>();
        for (CompanyDrive drive : drives) {
            Set<Long> driveSkillIds = drive.getRequiredSkills().stream()
                    .map(Skill::getId).collect(Collectors.toSet());
            long count = allStudents.stream().filter(s -> {
                if (drive.getMinCgpa() != null && s.getCgpa() != null && s.getCgpa() < drive.getMinCgpa())
                    return false;
                if (!driveSkillIds.isEmpty()) {
                    Set<Long> sSkills = studentSkillMap.getOrDefault(s.getId(), Collections.emptySet());
                    return driveSkillIds.stream().anyMatch(sSkills::contains);
                }
                return true;
            }).count();
            driveEligibleCounts.put(drive.getId(), count);
        }

        model.addAttribute("user", user);
        model.addAttribute("drives", drives);
        model.addAttribute("skills", skills);
        model.addAttribute("driveStatuses", DriveStatus.values());
        model.addAttribute("driveEligibleCounts", driveEligibleCounts);
        model.addAttribute("upcomingCount", companyDriveRepository.countByStatus(DriveStatus.UPCOMING));
        model.addAttribute("openCount", companyDriveRepository.countByStatus(DriveStatus.OPEN));
        model.addAttribute("closedCount",
                companyDriveRepository.countByStatus(DriveStatus.CLOSED) + companyDriveRepository.countByStatus(DriveStatus.COMPLETED));
        return "admin/drives";
    }

    @GetMapping("/students")
    public String students(HttpSession session, Model model,
                           @RequestParam(required = false) Long driveId) {
        User user = (User) session.getAttribute("user");
        List<Student> students;
        CompanyDrive filterDrive = null;

        if (driveId != null) {
            Optional<CompanyDrive> driveOpt = companyDriveRepository.findById(driveId);
            if (driveOpt.isPresent()) {
                filterDrive = driveOpt.get();
                Set<Long> driveSkillIds = filterDrive.getRequiredSkills().stream()
                        .map(Skill::getId).collect(Collectors.toSet());
                Map<Long, Set<Long>> studentSkillMap = studentSkillRepository.findAll().stream()
                        .collect(Collectors.groupingBy(
                                ss -> ss.getStudent().getId(),
                                Collectors.mapping(ss -> ss.getSkill().getId(), Collectors.toSet())));
                final CompanyDrive fd = filterDrive;
                students = studentRepository.findTopPerformers().stream().filter(s -> {
                    if (fd.getMinCgpa() != null && s.getCgpa() != null && s.getCgpa() < fd.getMinCgpa())
                        return false;
                    if (!driveSkillIds.isEmpty()) {
                        Set<Long> sSkills = studentSkillMap.getOrDefault(s.getId(), Collections.emptySet());
                        return driveSkillIds.stream().anyMatch(sSkills::contains);
                    }
                    return true;
                }).collect(Collectors.toList());
            } else {
                students = studentRepository.findTopPerformers();
            }
        } else {
            students = studentRepository.findTopPerformers();
        }

        model.addAttribute("user", user);
        model.addAttribute("students", students);
        model.addAttribute("filterDrive", filterDrive);
        return "admin/students";
    }

    @GetMapping("/students/{id}")
    public String studentDetail(@PathVariable Long id, HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        Optional<Student> studentOpt = studentRepository.findById(id);
        if (studentOpt.isEmpty()) return "redirect:/admin/students";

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
        return "admin/student-detail";
    }

    @PostMapping("/drives/add")
    public String addDrive(HttpSession session,
                           @RequestParam String companyName,
                           @RequestParam(required = false) String jobRole,
                           @RequestParam(required = false) String visitDate,
                           @RequestParam(required = false) String packageRange,
                           @RequestParam(required = false) Double minCgpa,
                           @RequestParam(required = false) String allowedBranches,
                           @RequestParam(required = false) String description,
                           @RequestParam(defaultValue = "UPCOMING") String status,
                           @RequestParam(required = false) List<Long> requiredSkillIds,
                           @RequestParam(required = false) String jdUrl,
                           @RequestParam(required = false) String companyWebsiteUrl,
                           @RequestParam(required = false) String applyUrl,
                           RedirectAttributes ra) {
        User user = (User) session.getAttribute("user");

        Set<Skill> requiredSkills = new HashSet<>();
        if (requiredSkillIds != null) {
            requiredSkills = new HashSet<>(skillRepository.findAllById(requiredSkillIds));
        }

        CompanyDrive drive = CompanyDrive.builder()
                .companyName(companyName)
                .jobRole(jobRole)
                .visitDate(visitDate != null && !visitDate.isEmpty() ? LocalDate.parse(visitDate) : null)
                .packageRange(packageRange)
                .minCgpa(minCgpa)
                .allowedBranches(allowedBranches)
                .description(description)
                .status(DriveStatus.valueOf(status))
                .requiredSkills(requiredSkills)
                .jdUrl(jdUrl != null && !jdUrl.isBlank() ? jdUrl.trim() : null)
                .companyWebsiteUrl(companyWebsiteUrl != null && !companyWebsiteUrl.isBlank() ? companyWebsiteUrl.trim() : null)
                .applyUrl(applyUrl != null && !applyUrl.isBlank() ? applyUrl.trim() : null)
                .createdBy(user)
                .build();

        companyDriveRepository.save(drive);

        // Notify all students about the new drive
        String notifTitle = "New placement drive: " + companyName;
        String notifMsg = companyName + (jobRole != null ? " (" + jobRole + ")" : "") +
                " placement drive is now listed. Check your eligibility and skill match in the Drives section.";
        userRepository.findByRole(Role.STUDENT).forEach(su -> {
            if (!notificationRepository.existsByUser_IdAndTitle(su.getId(), notifTitle)) {
                notificationRepository.save(Notification.builder()
                        .user(su)
                        .title(notifTitle)
                        .message(notifMsg)
                        .type(NotificationType.ANNOUNCEMENT)
                        .actionUrl("/student/drives")
                        .build());
            }
        });

        ra.addFlashAttribute("successMessage", "Company drive for " + companyName + " added successfully!");
        return "redirect:/admin/drives";
    }

    @PostMapping("/drives/{id}/delete")
    public String deleteDrive(@PathVariable Long id, RedirectAttributes ra) {
        companyDriveRepository.deleteById(id);
        ra.addFlashAttribute("successMessage", "Drive deleted successfully.");
        return "redirect:/admin/drives";
    }

    // ── Skill Catalog ─────────────────────────────────────────────────────────

    @GetMapping("/skills")
    public String skills(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        model.addAttribute("user", user);
        model.addAttribute("skills", skillRepository.findAll());
        model.addAttribute("categories", SkillCategory.values());
        return "admin/skills";
    }

    @PostMapping("/skills/add")
    public String addSkill(@RequestParam String name,
                           @RequestParam String category,
                           @RequestParam(required = false) String description,
                           @RequestParam(required = false) String icon,
                           @RequestParam(required = false) String color,
                           RedirectAttributes ra) {
        Skill skill = Skill.builder()
                .name(name.trim())
                .category(SkillCategory.valueOf(category))
                .description(description != null && !description.isBlank() ? description.trim() : null)
                .icon(icon != null && !icon.isBlank() ? icon.trim() : "💡")
                .color(color != null && !color.isBlank() ? color.trim() : "#6366f1")
                .active(true)
                .build();
        skillRepository.save(skill);
        ra.addFlashAttribute("successMessage", "Skill \"" + name + "\" added to the catalog.");
        return "redirect:/admin/skills";
    }

    @PostMapping("/skills/{id}/toggle")
    public String toggleSkill(@PathVariable Long id, RedirectAttributes ra) {
        skillRepository.findById(id).ifPresent(sk -> {
            sk.setActive(!sk.isActive());
            skillRepository.save(sk);
            ra.addFlashAttribute("successMessage",
                    "\"" + sk.getName() + "\" is now " + (sk.isActive() ? "active" : "hidden") + ".");
        });
        return "redirect:/admin/skills";
    }
}
