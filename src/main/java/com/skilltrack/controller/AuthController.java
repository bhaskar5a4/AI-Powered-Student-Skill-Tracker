package com.skilltrack.controller;

import com.skilltrack.entity.Student;
import com.skilltrack.entity.User;
import com.skilltrack.enums.Role;
import com.skilltrack.repository.StudentRepository;
import com.skilltrack.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;

    @GetMapping("/")
    public String index(HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user != null) return redirectByRole(user.getRole());
        return "index";
    }

    @PostMapping("/auth/login")
    public String login(@RequestParam String email, @RequestParam String password,
                        HttpSession session, RedirectAttributes ra) {
        Optional<User> opt = userRepository.findByEmail(email.trim());
        if (opt.isPresent() && opt.get().getPassword().equals(password)) {
            User u = opt.get();
            if (!u.isEnabled()) {
                ra.addFlashAttribute("loginError", "Your account has been disabled.");
                return "redirect:/";
            }
            session.setAttribute("user", u);
            return redirectByRole(u.getRole());
        }
        ra.addFlashAttribute("loginError", "Invalid email or password.");
        return "redirect:/";
    }

    @PostMapping("/auth/register")
    public String register(@RequestParam String name, @RequestParam String email,
                           @RequestParam String password, @RequestParam String role,
                           RedirectAttributes ra) {
        if (userRepository.findByEmail(email.trim()).isPresent()) {
            ra.addFlashAttribute("registerError", "Email already registered.");
            return "redirect:/";
        }

        User user = User.builder()
                .name(name.trim())
                .email(email.trim())
                .password(password)
                .role(Role.valueOf(role.toUpperCase()))
                .enabled(true)
                .build();
        userRepository.save(user);

        if (user.getRole() == Role.STUDENT) {
            Student student = Student.builder()
                    .user(user)
                    .build();
            studentRepository.save(student);
        }

        ra.addFlashAttribute("registerSuccess", "Account created! Please sign in.");
        return "redirect:/";
    }

    @GetMapping("/auth/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    private String redirectByRole(Role role) {
        if (role == null) return "redirect:/student/dashboard";
        return switch (role) {
            case ADMIN -> "redirect:/admin/dashboard";
            case FACULTY -> "redirect:/faculty/dashboard";
            default -> "redirect:/student/dashboard";
        };
    }
}
