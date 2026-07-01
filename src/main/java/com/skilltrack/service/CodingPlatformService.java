package com.skilltrack.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skilltrack.entity.*;
import com.skilltrack.enums.SkillLevel;
import com.skilltrack.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import jakarta.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class CodingPlatformService {

    private final StudentRepository studentRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final SkillRepository skillRepository;

    private RestTemplate rest;
    private RestTemplate slowRest;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @PostConstruct
    public void init() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);
        factory.setReadTimeout(15_000);
        rest = new RestTemplate(factory);

        // Longer timeout for CodeChef (Vercel free tier cold-starts can take 20-30s)
        SimpleClientHttpRequestFactory slowFactory = new SimpleClientHttpRequestFactory();
        slowFactory.setConnectTimeout(15_000);
        slowFactory.setReadTimeout(35_000);
        slowRest = new RestTemplate(slowFactory);
    }

    // ── Public entry point ────────────────────────────────────────────────────

    /**
     * Syncs one platform for a student. Returns a human-readable result message.
     */
    public String sync(Student student, String platform) {
        try {
            String msg = switch (platform.toLowerCase()) {
                case "leetcode"    -> syncLeetcode(student);
                case "github"      -> syncGithub(student);
                case "hackerrank"  -> syncHackerrank(student);
                case "codechef"    -> syncCodechef(student);
                default -> "Unknown platform: " + platform;
            };
            student.setPlatformSyncedAt(LocalDateTime.now());
            studentRepository.save(student);
            return msg;
        } catch (Exception e) {
            log.error("Platform sync error [{}]: {}", platform, e.getMessage());
            return "Error syncing " + platform + ": " + e.getMessage();
        }
    }

    // ── LeetCode ──────────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private String syncLeetcode(Student student) {
        String username = student.getLeetcodeUsername();
        if (username == null || username.isBlank()) return "LeetCode username not set.";

        String gql = "{\"query\":\"{ matchedUser(username: \\\"" + username + "\\\") "
                   + "{ submitStatsGlobal { acSubmissionNum { difficulty count } } "
                   + "profile { ranking } } }\"}";

        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.set("Referer", "https://leetcode.com/");
        h.set("User-Agent", "Mozilla/5.0 (compatible; SkillTrack/1.0)");

        try {
            ResponseEntity<Map> resp = rest.postForEntity(
                    "https://leetcode.com/graphql", new HttpEntity<>(gql, h), Map.class);

            Map<?, ?> data = (Map<?, ?>) resp.getBody().get("data");
            if (data == null) return "LeetCode: user not found or API unavailable.";

            Map<?, ?> matched = (Map<?, ?>) data.get("matchedUser");
            if (matched == null) return "LeetCode: username \"" + username + "\" not found.";

            // Parse submission stats
            Map<?, ?> stats = (Map<?, ?>) matched.get("submitStatsGlobal");
            List<Map<?, ?>> acNums = (List<Map<?, ?>>) stats.get("acSubmissionNum");
            for (Map<?, ?> item : acNums) {
                String diff = (String) item.get("difficulty");
                int count   = ((Number) item.get("count")).intValue();
                switch (diff) {
                    case "All"    -> student.setLcTotalSolved(count);
                    case "Easy"   -> student.setLcEasySolved(count);
                    case "Medium" -> student.setLcMediumSolved(count);
                    case "Hard"   -> student.setLcHardSolved(count);
                }
            }

            // Parse ranking
            Map<?, ?> profile = (Map<?, ?>) matched.get("profile");
            if (profile != null && profile.get("ranking") != null) {
                student.setLcRanking(((Number) profile.get("ranking")).intValue());
            }

            // Auto-derive DSA + Algorithms skills
            int total = student.getLcTotalSolved();
            int hard  = student.getLcHardSolved();
            int med   = student.getLcMediumSolved();

            SkillLevel dsaLevel = hard >= 50 ? SkillLevel.ADVANCED
                    : (med  >= 50 ? SkillLevel.INTERMEDIATE : SkillLevel.BEGINNER);
            int dsaScore = hard >= 50 ? 88 : (med >= 50 ? 65 : 35);

            upsertSkill(student, "Data Structures", dsaLevel, dsaScore);
            upsertSkill(student, "Algorithms",      dsaLevel, dsaScore);
            if (total >= 100) upsertSkill(student, "Problem Solving", dsaLevel, dsaScore);

            return String.format("LeetCode synced! %d problems solved (Easy:%d / Medium:%d / Hard:%d)",
                    total, student.getLcEasySolved(), med, hard);

        } catch (Exception e) {
            log.warn("LeetCode API error: {}", e.getMessage());
            return "LeetCode sync failed — check your username or try again later.";
        }
    }

    // ── GitHub ────────────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private String syncGithub(Student student) {
        String username = student.getGithubUsername();
        if (username == null || username.isBlank()) return "GitHub username not set.";

        HttpHeaders h = new HttpHeaders();
        h.set("Accept", "application/vnd.github.v3+json");
        h.set("User-Agent", "SkillTrack/1.0");

        try {
            // User profile
            ResponseEntity<Map> profResp = rest.exchange(
                    "https://api.github.com/users/" + username,
                    HttpMethod.GET, new HttpEntity<>(h), Map.class);
            Map<Object, Object> prof = profResp.getBody();
            if (prof == null) return "GitHub: user not found.";

            Object repos = prof.get("public_repos");
            Object followers = prof.get("followers");
            student.setGhPublicRepos(repos != null ? ((Number) repos).intValue() : 0);
            student.setGhFollowers(followers != null ? ((Number) followers).intValue() : 0);

            // Top language from repos
            ResponseEntity<List> repoResp = rest.exchange(
                    "https://api.github.com/users/" + username + "/repos?per_page=30&sort=updated",
                    HttpMethod.GET, new HttpEntity<>(h), List.class);

            if (repoResp.getBody() != null) {
                Map<String, Integer> langCount = new HashMap<>();
                for (Object repoObj : repoResp.getBody()) {
                    Map<?, ?> repo = (Map<?, ?>) repoObj;
                    String lang = (String) repo.get("language");
                    if (lang != null) langCount.merge(lang, 1, Integer::sum);
                }
                String topLang = langCount.entrySet().stream()
                        .max(Map.Entry.comparingByValue())
                        .map(Map.Entry::getKey).orElse(null);
                student.setGhTopLanguage(topLang);

                // Auto-derive skill from top language
                if (topLang != null) {
                    int repoCount = student.getGhPublicRepos();
                    SkillLevel lvl  = repoCount >= 15 ? SkillLevel.ADVANCED
                            : (repoCount >= 5 ? SkillLevel.INTERMEDIATE : SkillLevel.BEGINNER);
                    int score = repoCount >= 15 ? 85 : (repoCount >= 5 ? 65 : 40);
                    upsertSkill(student, mapGithubLanguage(topLang), lvl, score);
                }
                // Everyone who uses GitHub knows Git
                upsertSkill(student, "Git",
                        student.getGhPublicRepos() >= 5 ? SkillLevel.INTERMEDIATE : SkillLevel.BEGINNER,
                        student.getGhPublicRepos() >= 5 ? 65 : 35);
            }

            return String.format("GitHub synced! %d public repos, top language: %s",
                    student.getGhPublicRepos(),
                    student.getGhTopLanguage() != null ? student.getGhTopLanguage() : "—");

        } catch (Exception e) {
            log.warn("GitHub API error: {}", e.getMessage());
            return "GitHub sync failed — check your username or try again later.";
        }
    }

    // ── HackerRank ────────────────────────────────────────────────────────────

    private String syncHackerrank(Student student) {
        String username = student.getHackerrankUsername();
        if (username == null || username.isBlank()) return "HackerRank username not set.";

        HttpHeaders h = new HttpHeaders();
        h.set("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
        h.set("Accept", "application/json, text/plain, */*");
        h.set("X-Requested-With", "XMLHttpRequest");
        h.set("Referer", "https://www.hackerrank.com/" + username);

        try {
            // Use badges endpoint — more reliable than scores_elo
            ResponseEntity<String> resp = rest.exchange(
                    "https://www.hackerrank.com/rest/hackers/" + username + "/badges",
                    HttpMethod.GET, new HttpEntity<>(h), String.class);

            String body = resp.getBody();
            if (body == null || body.isBlank() || body.trim().startsWith("<")) {
                return "HackerRank: profile not accessible for \"" + username + "\". Ensure the profile is public.";
            }

            Map<String, Object> parsed = objectMapper.readValue(body, new TypeReference<Map<String, Object>>() {});
            Object modelsObj = parsed.get("models");
            if (modelsObj == null) {
                return "HackerRank: no badge data found for \"" + username + "\".";
            }

            List<Map<String, Object>> badges = objectMapper.convertValue(modelsObj, new TypeReference<List<Map<String, Object>>>() {});
            if (badges.isEmpty()) {
                return "HackerRank: no badges earned yet for \"" + username + "\".";
            }

            int totalSolved = 0;
            String bestBadge = null;
            int bestStars = 0;

            for (Map<String, Object> badge : badges) {
                String badgeName = (String) badge.get("badge_name");
                Number starsNum  = (Number) badge.get("stars");
                Number solvedNum = (Number) badge.get("solved");
                int stars  = starsNum != null ? starsNum.intValue() : 0;
                int solved = solvedNum != null ? solvedNum.intValue() : 0;
                totalSolved += solved;

                if (stars > bestStars) {
                    bestStars = stars;
                    bestBadge = badgeName + " " + "★".repeat(Math.min(stars, 5));
                }

                // Map badge name → skill catalog
                String skillName = mapHrBadge(badgeName);
                if (skillName != null && stars > 0) {
                    SkillLevel sl = stars >= 4 ? SkillLevel.ADVANCED
                            : (stars >= 2 ? SkillLevel.INTERMEDIATE : SkillLevel.BEGINNER);
                    int score = stars >= 4 ? 85 : (stars >= 2 ? 65 : 40);
                    upsertSkill(student, skillName, sl, score);
                }
            }

            student.setHrTotalSolved(totalSolved);
            student.setHrTopBadge(bestBadge);

            return String.format("HackerRank synced! %d challenges solved, top badge: %s",
                    totalSolved, bestBadge != null ? bestBadge : "—");

        } catch (Exception e) {
            log.warn("HackerRank API error for {}: {}", username, e.getMessage());
            return "HackerRank sync failed — check your username or try again later.";
        }
    }

    // ── CodeChef ──────────────────────────────────────────────────────────────

    private String syncCodechef(Student student) {
        String username = student.getCodechefUsername();
        if (username == null || username.isBlank()) return "CodeChef username not set.";

        try {
            // Use slowRest — Vercel free tier can cold-start in 20-30s
            ResponseEntity<String> resp = slowRest.getForEntity(
                    "https://codechef-api.vercel.app/handle/" + username, String.class);

            String body = resp.getBody();
            if (body == null || body.isBlank()) {
                return "CodeChef: no data returned for \"" + username + "\".";
            }

            Map<String, Object> data = objectMapper.readValue(body, new TypeReference<Map<String, Object>>() {});

            // API returns {"success": false} or {"error": ...} for unknown users
            Object success = data.get("success");
            if (Boolean.FALSE.equals(success) || data.containsKey("error")) {
                return "CodeChef: user \"" + username + "\" not found. Check your username.";
            }

            Number rating = (Number) data.get("currentRating");
            String stars  = (String) data.get("stars");
            Number solved = (Number) data.get("problemsSolved");

            student.setCcRating(rating != null ? rating.intValue() : null);
            student.setCcStars(stars != null ? stars.replaceAll("[^★☆0-9]", "").trim() : null);
            student.setCcProblemsSolved(solved != null ? solved.intValue() : 0);

            // Auto-derive skill from rating
            if (rating != null) {
                SkillLevel lvl = rating.intValue() >= 1800 ? SkillLevel.ADVANCED
                        : (rating.intValue() >= 1400 ? SkillLevel.INTERMEDIATE : SkillLevel.BEGINNER);
                int score = rating.intValue() >= 1800 ? 85 : (rating.intValue() >= 1400 ? 65 : 40);
                upsertSkill(student, "Problem Solving", lvl, score);
                upsertSkill(student, "Data Structures", lvl, score);
                upsertSkill(student, "Algorithms",      lvl, score);
            }

            return String.format("CodeChef synced! Rating: %s %s, %d problems solved",
                    rating != null ? String.valueOf(rating.intValue()) : "—",
                    stars != null ? stars : "",
                    student.getCcProblemsSolved());

        } catch (Exception e) {
            log.warn("CodeChef API error for {}: {}", username, e.getMessage());
            if (e.getMessage() != null && e.getMessage().contains("Read timed out")) {
                return "CodeChef API is waking up (cold start). Please try syncing again in 30 seconds.";
            }
            return "CodeChef sync failed — check your username or try again later.";
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void upsertSkill(Student student, String skillName, SkillLevel level, int score) {
        skillRepository.findAll().stream()
                .filter(sk -> sk.getName().equalsIgnoreCase(skillName) && sk.isActive())
                .findFirst()
                .ifPresent(skill -> {
                    List<StudentSkill> existing = studentSkillRepository
                            .findByStudent_IdOrderByProficiencyScoreDesc(student.getId());
                    Optional<StudentSkill> match = existing.stream()
                            .filter(ss -> ss.getSkill().getId().equals(skill.getId()))
                            .findFirst();
                    if (match.isPresent()) {
                        StudentSkill ss = match.get();
                        // Only upgrade level, never downgrade
                        if (score > ss.getProficiencyScore()) {
                            ss.setLevel(level);
                            ss.setProficiencyScore(score);
                            ss.setProgressPercentage(score);
                            studentSkillRepository.save(ss);
                        }
                    } else {
                        studentSkillRepository.save(StudentSkill.builder()
                                .student(student)
                                .skill(skill)
                                .level(level)
                                .proficiencyScore(score)
                                .progressPercentage(score)
                                .build());
                    }
                });
    }

    private String mapGithubLanguage(String lang) {
        if (lang == null) return null;
        return switch (lang.toLowerCase()) {
            case "javascript", "typescript" -> "React";
            case "python"  -> "Python";
            case "java"    -> "Java";
            case "c++"     -> "C++";
            case "c"       -> "C";
            case "html"    -> "HTML/CSS";
            case "css"     -> "HTML/CSS";
            default        -> lang;
        };
    }

    private String mapHrBadge(String badge) {
        if (badge == null) return null;
        return switch (badge.toLowerCase().trim()) {
            case "python"                               -> "Python";
            case "java"                                 -> "Java";
            case "c++"                                  -> "C++";
            case "c"                                    -> "C";
            case "sql"                                  -> "SQL";
            case "algorithms"                           -> "Algorithms";
            case "data structures"                      -> "Data Structures";
            case "problem solving"                      -> "Problem Solving";
            case "javascript"                           -> "React";
            case "react"                                -> "React";
            case "linux shell"                          -> "Linux";
            case "30 days of code"                      -> "Problem Solving";
            case "10 days of javascript"               -> "React";
            case "10 days of statistics"               -> "Algorithms";
            default -> null;
        };
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1).replace('-', ' ');
    }
}
