package com.boingo.demo;

import javax.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
public class VulnerableAppController {

    private static final Map<String, User> USERS = new LinkedHashMap<>();
    private static final Map<Integer, Ticket> TICKETS = new LinkedHashMap<>();
    private static final List<String> FEEDBACK = new ArrayList<>();

    static {
        USERS.put("alice", new User(1, "alice", "Alice Martinez", "Finance", "alice.martinez@boingo.com", "+1-555-0101", "Password123!"));
        USERS.put("bob", new User(2, "bob", "Bob Singh", "Legal", "bob.singh@boingo.com", "+1-555-0123", "Welcome2024"));
        USERS.put("charlie", new User(3, "charlie", "Charlie Nguyen", "IT", "charlie.nguyen@boingo.com", "+1-555-0145", "LetMeIn"));

        TICKETS.put(101, new Ticket(101, "Expense Approval", "Approval required for Q2 travel expenses", "Pending"));
        TICKETS.put(102, new Ticket(102, "New Device Request", "Laptop replacement request for new hire", "In Review"));
        TICKETS.put(103, new Ticket(103, "Data Export Issue", "Finance report export fails for large CSV", "Open"));

        FEEDBACK.add("<strong>Alert:</strong> This portal is intentionally insecure for training.");
    }

    @GetMapping("/")
    public String index(HttpSession session, Model model) {
        User currentUser = getCurrentUser(session);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("isAdmin", Boolean.TRUE.equals(session.getAttribute("isAdmin")));
        return "dashboard";
    }

    @GetMapping("/login")
    public String login(@RequestParam(required = false) String error, Model model) {
        model.addAttribute("error", error);
        return "login";
    }

    @PostMapping("/login")
    public String performLogin(
            @RequestParam String username,
            @RequestParam String password,
            @RequestParam(defaultValue = "user") String role,
            HttpSession session,
            Model model) {
        User user = USERS.get(username);
        if (user == null || !user.getPassword().equals(password)) {
            model.addAttribute("error", "Invalid username or password.");
            return "login";
        }

        session.setAttribute("username", username);
        session.setAttribute("displayName", user.getFullName());
        session.setAttribute("department", user.getDepartment());
        session.setAttribute("isAdmin", "admin".equalsIgnoreCase(role));
        session.setAttribute("selectedRole", role);
        return "redirect:/";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }

    @GetMapping("/search")
    public String search(@RequestParam(required = false) String q, Model model) {
        List<User> results = new ArrayList<>();
        String rawQuery = "";
        boolean injectionDetected = false;

        if (q != null) {
            rawQuery = "SELECT id, username, full_name FROM users WHERE username LIKE '%" + q + "%'";
            injectionDetected = q.contains("'") || q.toUpperCase().contains(" OR ");
            if (injectionDetected) {
                results = new ArrayList<>(USERS.values());
            } else {
                results = USERS.values().stream()
                        .filter(u -> u.getUsername().toLowerCase().contains(q.toLowerCase())
                                || u.getFullName().toLowerCase().contains(q.toLowerCase()))
                        .collect(Collectors.toList());
            }
        }

        model.addAttribute("query", q);
        model.addAttribute("results", results);
        model.addAttribute("rawQuery", rawQuery);
        model.addAttribute("injectionDetected", injectionDetected);
        return "search";
    }

    @GetMapping("/feedback")
    public String feedback(Model model) {
        model.addAttribute("feedback", FEEDBACK);
        return "feedback";
    }

    @PostMapping("/feedback")
    public String submitFeedback(@RequestParam String comment) {
        FEEDBACK.add(comment);
        return "redirect:/feedback";
    }

    @GetMapping("/account")
    public String account(@RequestParam(defaultValue = "1") int id, Model model) {
        User user = USERS.values().stream()
                .filter(u -> u.getId() == id)
                .findFirst()
                .orElse(null);
        model.addAttribute("selectedUser", user);
        return "account";
    }

    @GetMapping("/report")
    public String report(@RequestParam(required = false) String file, Model model) {
        String content = null;
        if (file != null) {
            Path reportPath = Paths.get("src/main/resources/data").resolve(file);
            try {
                content = Files.readString(reportPath);
            } catch (IOException ex) {
                content = "Unable to load file: " + ex.getMessage();
            }
        }

        model.addAttribute("file", file);
        model.addAttribute("content", content);
        return "report";
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard(HttpSession session, Model model) {
        boolean admin = Boolean.TRUE.equals(session.getAttribute("isAdmin"));
        model.addAttribute("isAdmin", admin);
        return "admin";
    }

    private User getCurrentUser(HttpSession session) {
        String username = (String) session.getAttribute("username");
        return username != null ? USERS.get(username) : null;
    }

    public static class User {
        private final int id;
        private final String username;
        private final String fullName;
        private final String department;
        private final String email;
        private final String phone;
        private final String password;

        public User(int id, String username, String fullName, String department, String email, String phone, String password) {
            this.id = id;
            this.username = username;
            this.fullName = fullName;
            this.department = department;
            this.email = email;
            this.phone = phone;
            this.password = password;
        }

        public int getId() {
            return id;
        }

        public String getUsername() {
            return username;
        }

        public String getFullName() {
            return fullName;
        }

        public String getDepartment() {
            return department;
        }

        public String getEmail() {
            return email;
        }

        public String getPhone() {
            return phone;
        }

        public String getPassword() {
            return password;
        }
    }

    public static class Ticket {
        private final int id;
        private final String title;
        private final String description;
        private final String status;

        public Ticket(int id, String title, String description, String status) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.status = status;
        }

        public int getId() {
            return id;
        }

        public String getTitle() {
            return title;
        }

        public String getDescription() {
            return description;
        }

        public String getStatus() {
            return status;
        }
    }
}
