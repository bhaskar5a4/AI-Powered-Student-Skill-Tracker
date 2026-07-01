package com.skilltrack.config;

import com.skilltrack.entity.*;
import com.skilltrack.enums.*;
import com.skilltrack.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final FacultyRepository facultyRepository;
    private final DepartmentRepository departmentRepository;
    private final SkillRepository skillRepository;
    private final AssessmentRepository assessmentRepository;
    private final QuestionRepository questionRepository;
    private final BadgeRepository badgeRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("Data already initialized — skipping seed.");
            return;
        }
        log.info("Initializing SkillTrack base data...");

        List<Department> depts = createDepartments();
        createSkills();
        createBadges();
        createAdmin();
        List<User> facultyUsers = createFaculty(depts);
        List<Assessment> assessments = createAssessments(facultyUsers.get(0));
        createJavaQuestions(assessments.get(0));
        createDsaQuestions(assessments.get(1));
        createSqlQuestions(assessments.get(2));

        log.info("Base data ready. Admin: admin@skilltrack.com / Admin@123 | Faculty: rajesh@skilltrack.com / Faculty@123");
    }

    private List<Department> createDepartments() {
        Department cs = departmentRepository.save(Department.builder()
                .name("Computer Science").code("CS")
                .description("B.Tech Computer Science & Engineering")
                .hodName("Dr. Amit Sharma").build());
        Department it = departmentRepository.save(Department.builder()
                .name("Information Technology").code("IT")
                .description("B.Tech Information Technology")
                .hodName("Dr. Sunita Patel").build());
        Department ec = departmentRepository.save(Department.builder()
                .name("Electronics & Communication").code("EC")
                .description("B.Tech Electronics & Communication Engineering")
                .hodName("Dr. Rakesh Gupta").build());
        Department me = departmentRepository.save(Department.builder()
                .name("Mechanical Engineering").code("ME")
                .description("B.Tech Mechanical Engineering")
                .hodName("Dr. Pradeep Nair").build());
        return List.of(cs, it, ec, me);
    }

    private void createSkills() {
        skill("Java",             SkillCategory.PROGRAMMING, "☕", "#f89820");
        skill("Python",           SkillCategory.PROGRAMMING, "🐍", "#3572A5");
        skill("C++",              SkillCategory.PROGRAMMING, "⚡", "#f34b7d");
        skill("C",                SkillCategory.PROGRAMMING, "🔷", "#555577");
        skill("Data Structures",  SkillCategory.DSALGO,     "🌳", "#6366f1");
        skill("Algorithms",       SkillCategory.DSALGO,     "🔁", "#8b5cf6");
        skill("React",            SkillCategory.WEBDEV,     "⚛️", "#61DAFB");
        skill("Node.js",          SkillCategory.WEBDEV,     "🟩", "#68A063");
        skill("Spring Boot",      SkillCategory.WEBDEV,     "🍃", "#6DB33F");
        skill("HTML/CSS",         SkillCategory.WEBDEV,     "🌐", "#e34c26");
        skill("SQL",              SkillCategory.DATABASE,   "🗄️", "#00758F");
        skill("MongoDB",          SkillCategory.DATABASE,   "🍃", "#47A248");
        skill("AWS Basics",       SkillCategory.CLOUD,      "☁️", "#FF9900");
        skill("Docker",           SkillCategory.DEVOPS,     "🐳", "#0db7ed");
        skill("Git",              SkillCategory.DEVOPS,     "🔀", "#f05032");
        skill("Communication",    SkillCategory.SOFTSKILLS, "🗣️", "#10b981");
        skill("Problem Solving",  SkillCategory.SOFTSKILLS, "🧩", "#f59e0b");
        skill("Team Leadership",  SkillCategory.SOFTSKILLS, "👥", "#ef4444");
    }

    private void skill(String name, SkillCategory cat, String icon, String color) {
        skillRepository.save(Skill.builder()
                .name(name).category(cat).icon(icon).color(color)
                .description("Master " + name + " with hands-on practice")
                .active(true).build());
    }

    private void createBadges() {
        badge("First Step",            "Complete your first assessment",           "🎯", 50,  "COMMON");
        badge("Java Master",           "Achieve Java proficiency score >= 80",     "☕", 200, "RARE");
        badge("SQL Ninja",             "Achieve SQL proficiency score >= 80",      "🗄️", 200, "RARE");
        badge("Consistency Champion",  "Maintain a 7-day learning streak",         "🔥", 300, "EPIC");
        badge("Fast Learner",          "Complete 5 assessments",                   "⚡", 100, "COMMON");
        badge("Top Performer",         "Reach Top 3 in the leaderboard",           "🏆", 500, "LEGENDARY");
        badge("All-Rounder",           "Track skills in 5+ categories",            "🌟", 250, "RARE");
        badge("Code Warrior",          "Score > 90% in a coding assessment",       "⚔️", 350, "EPIC");
        badge("Placement Ready",       "Reach 80%+ placement readiness",           "🎓", 400, "EPIC");
    }

    private void badge(String name, String desc, String icon, int xp, String rarity) {
        badgeRepository.save(Badge.builder()
                .name(name).description(desc).icon(icon)
                .xpReward(xp).rarity(rarity).category("ACHIEVEMENT").build());
    }

    private void createAdmin() {
        userRepository.save(User.builder()
                .name("System Admin").email("admin@skilltrack.com")
                .password("Admin@123").role(Role.ADMIN).build());
    }

    private List<User> createFaculty(List<Department> depts) {
        User f1u = userRepository.save(User.builder()
                .name("Dr. Rajesh Kumar").email("rajesh@skilltrack.com")
                .password("Faculty@123").role(Role.FACULTY).build());
        facultyRepository.save(Faculty.builder().user(f1u).department(depts.get(0))
                .employeeId("FAC001").designation("Professor")
                .specialization("Data Structures & Algorithms").build());

        User f2u = userRepository.save(User.builder()
                .name("Dr. Meena Patel").email("meena@skilltrack.com")
                .password("Faculty@123").role(Role.FACULTY).build());
        facultyRepository.save(Faculty.builder().user(f2u).department(depts.get(1))
                .employeeId("FAC002").designation("Associate Professor")
                .specialization("Web Technologies").build());

        return List.of(f1u, f2u);
    }

    private List<Assessment> createAssessments(User creator) {
        List<Skill> skills = skillRepository.findAll();
        Skill javaSkill = skills.stream().filter(s -> s.getName().equals("Java")).findFirst().orElse(null);
        Skill dsSkill   = skills.stream().filter(s -> s.getName().equals("Data Structures")).findFirst().orElse(null);
        Skill algoSkill = skills.stream().filter(s -> s.getName().equals("Algorithms")).findFirst().orElse(null);
        Skill sqlSkill  = skills.stream().filter(s -> s.getName().equals("SQL")).findFirst().orElse(null);

        Assessment a1 = assessmentRepository.save(Assessment.builder()
                .title("Java Programming Fundamentals").type(AssessmentType.MCQ)
                .description("Test your Java core concepts: OOP, Collections, Streams, and more.")
                .difficulty(DifficultyLevel.MEDIUM).durationMinutes(30)
                .totalMarks(10).passingMarks(6).active(true).createdBy(creator)
                .skills(javaSkill != null ? Set.of(javaSkill) : Set.of()).build());

        Assessment a2 = assessmentRepository.save(Assessment.builder()
                .title("Data Structures & Algorithms").type(AssessmentType.MCQ)
                .description("Deep dive into Arrays, Trees, Graphs, Sorting and Dynamic Programming.")
                .difficulty(DifficultyLevel.HARD).durationMinutes(40)
                .totalMarks(10).passingMarks(6).active(true).createdBy(creator)
                .skills(dsSkill != null && algoSkill != null ? Set.of(dsSkill, algoSkill) : Set.of()).build());

        Assessment a3 = assessmentRepository.save(Assessment.builder()
                .title("SQL & Database Mastery").type(AssessmentType.MCQ)
                .description("Master SQL queries, joins, indexing, normalization, and transactions.")
                .difficulty(DifficultyLevel.MEDIUM).durationMinutes(30)
                .totalMarks(10).passingMarks(6).active(true).createdBy(creator)
                .skills(sqlSkill != null ? Set.of(sqlSkill) : Set.of()).build());

        return List.of(a1, a2, a3);
    }

    private void createJavaQuestions(Assessment a) {
        q(a, "Which keyword is used to inherit a class in Java?", "implements", "extends", "inherits", "super", "B", "Java uses 'extends' for class inheritance.");
        q(a, "What is the default value of an int in Java?", "null", "-1", "0", "1", "C", "Primitive int defaults to 0.");
        q(a, "Which collection allows duplicate keys?", "HashMap", "TreeMap", "LinkedHashMap", "None of these", "D", "Map implementations do not allow duplicate keys.");
        q(a, "What does JVM stand for?", "Java Virtual Memory", "Java Virtual Machine", "Java Variable Model", "Just VM", "B", "JVM is the Java Virtual Machine.");
        q(a, "Which access modifier makes a member visible only within its class?", "public", "protected", "default", "private", "D", "'private' restricts access to the declaring class.");
        q(a, "What is autoboxing in Java?", "Converting object to primitive", "Converting primitive to Object wrapper", "Both", "Neither", "B", "Autoboxing converts primitive to its Object wrapper automatically.");
        q(a, "Which interface does ArrayList implement?", "List", "Set", "Queue", "Map", "A", "ArrayList implements the List interface.");
        q(a, "What is the output of: System.out.println(10/3)?", "3.33", "3", "4", "Error", "B", "Integer division truncates decimals: 10/3 = 3.");
        q(a, "Which Java keyword prevents method overriding?", "static", "abstract", "final", "native", "C", "'final' methods cannot be overridden.");
        q(a, "What is a lambda expression?", "A loop", "An anonymous function", "A class", "An interface", "B", "Lambda expressions are anonymous functions introduced in Java 8.");
    }

    private void createDsaQuestions(Assessment a) {
        q(a, "What is the time complexity of binary search?", "O(n)", "O(n²)", "O(log n)", "O(1)", "C", "Binary search halves the search space each step: O(log n).");
        q(a, "Which data structure uses LIFO order?", "Queue", "Stack", "LinkedList", "Heap", "B", "Stack follows Last-In-First-Out (LIFO).");
        q(a, "What is the worst-case time for Quick Sort?", "O(n log n)", "O(n)", "O(n²)", "O(log n)", "C", "QuickSort degrades to O(n²) when pivot is always min/max.");
        q(a, "A complete binary tree with n nodes has height:", "log2(n)", "n", "n/2", "n²", "A", "Height of a complete binary tree is floor(log2(n)).");
        q(a, "Which traversal visits root LAST?", "Pre-order", "In-order", "Post-order", "Level-order", "C", "Post-order: Left -> Right -> Root.");
        q(a, "What is the space complexity of merge sort?", "O(1)", "O(log n)", "O(n)", "O(n²)", "C", "Merge sort needs O(n) auxiliary space.");
        q(a, "Dijkstra's algorithm solves:", "Minimum spanning tree", "Shortest path", "Maximum flow", "Topological sort", "B", "Dijkstra finds shortest paths from a source vertex.");
        q(a, "Which structure is used for BFS?", "Stack", "Priority Queue", "Queue", "Deque", "C", "BFS uses a Queue (FIFO).");
        q(a, "Dynamic programming uses:", "Recursion only", "Iteration only", "Memoization / tabulation", "Greedy approach", "C", "DP stores results of subproblems to avoid recomputation.");
        q(a, "Time complexity of inserting into a balanced BST:", "O(1)", "O(log n)", "O(n)", "O(n log n)", "B", "Balanced BST maintains O(log n) height.");
    }

    private void createSqlQuestions(Assessment a) {
        q(a, "Which SQL clause filters grouped results?", "WHERE", "HAVING", "ORDER BY", "GROUP BY", "B", "HAVING filters after grouping; WHERE filters before.");
        q(a, "What does INNER JOIN return?", "All rows from left", "All rows from right", "Matching rows from both", "All rows from both", "C", "INNER JOIN returns only rows with matches in both tables.");
        q(a, "Which command removes a table completely?", "DELETE", "DROP", "TRUNCATE", "REMOVE", "B", "DROP TABLE removes the table and its structure.");
        q(a, "Which normal form eliminates transitive dependencies?", "1NF", "2NF", "3NF", "BCNF", "C", "3NF removes transitive functional dependencies.");
        q(a, "What is an index used for?", "Data encryption", "Faster query retrieval", "Backup", "Constraints", "B", "Indexes speed up SELECT queries.");
        q(a, "Which aggregate function returns the count of rows?", "SUM", "AVG", "COUNT", "MAX", "C", "COUNT() returns number of rows.");
        q(a, "What does ACID stand for in databases?", "Async, Consistent, Isolated, Durable", "Atomic, Consistent, Isolated, Durable", "Atomic, Correct, Isolated, Distributed", "Automated, Consistent, Indexed, Durable", "B", "ACID = Atomicity, Consistency, Isolation, Durability.");
        q(a, "LEFT JOIN returns:", "Only matching rows", "All rows from left + matched from right", "All rows from right", "All rows from both", "B", "LEFT JOIN keeps all left rows, NULLs for unmatched right rows.");
        q(a, "Which SQL type stores large text?", "VARCHAR", "CHAR", "TEXT", "BLOB", "C", "TEXT is used for large character data.");
        q(a, "A PRIMARY KEY is always:", "Nullable and unique", "Not null and unique", "Not null only", "Unique only", "B", "Primary key must be NOT NULL and UNIQUE.");
    }

    private void q(Assessment a, String text, String opA, String opB, String opC, String opD,
                   String correct, String explanation) {
        questionRepository.save(Question.builder()
                .assessment(a).questionText(text)
                .optionA(opA).optionB(opB).optionC(opC).optionD(opD)
                .correctOption(correct).explanation(explanation).marks(1)
                .difficulty(DifficultyLevel.MEDIUM).build());
    }
}
