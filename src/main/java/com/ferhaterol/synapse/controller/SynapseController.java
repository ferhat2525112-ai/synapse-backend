package com.ferhaterol.synapse.controller;

import com.ferhaterol.synapse.service.SynapseService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/api")
public class SynapseController {

    private final SynapseService synapseService;

    public SynapseController(SynapseService synapseService) {
        this.synapseService = synapseService;
    }

    // 1. Yeni Kullanıcı Ekle (POST /api/users)
    @PostMapping("/users")
    public ResponseEntity<?> createUser(@RequestBody Map<String, Object> body) {
        String fullName = (String) body.get("fullName");
        String email = (String) body.get("email");
        String department = (String) body.get("department");
        String role = (String) body.get("role");

        List<String> rawSkills = (List<String>) body.get("skills");
        Set<String> skillNames = new HashSet<>();
        if (rawSkills != null) {
            skillNames.addAll(rawSkills);
        }

        return ResponseEntity.ok(
                synapseService.createUser(fullName, email, department, role, skillNames)
        );
    }

    // 2. Tüm Kullanıcıları Listele (GET /api/users)
    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers() {
        return ResponseEntity.ok(synapseService.getAllUsers());
    }

    // 3. Yeni Proje Ekle ve SHA-256 Zaman Damgası Üret (POST /api/projects)
    @PostMapping("/projects")
    public ResponseEntity<?> createProject(@RequestBody Map<String, Object> body) {
        String title = (String) body.get("title");
        String description = (String) body.get("description");
        String secretDetails = (String) body.get("secretDetails");
        String neededRole = (String) body.get("neededRole");
        Long ownerId = Long.valueOf(body.get("ownerId").toString());

        List<String> rawSkills = (List<String>) body.get("requiredSkills");
        Set<String> requiredSkills = new HashSet<>();
        if (rawSkills != null) {
            requiredSkills.addAll(rawSkills);
        }

        return ResponseEntity.ok(
                synapseService.createProject(title, description, secretDetails, neededRole, ownerId, requiredSkills)
        );
    }

    // 4. Tüm Projeleri Listele (GET /api/projects)
    @GetMapping("/projects")
    public ResponseEntity<?> getAllProjects() {
        return ResponseEntity.ok(synapseService.getAllProjects());
    }

    // 5. ID'ye Göre Proje Sil (DELETE /api/projects/{id})
    @DeleteMapping("/projects/{id}")
    public ResponseEntity<?> deleteProject(@PathVariable Long id) {
        synapseService.deleteProject(id);
        return ResponseEntity.ok().build();
    }

    // 6. Kullanıcıya Göre Jaccard Eşleşmesi Getir (GET /api/match/{userId})
    @GetMapping("/match/{userId}")
    public ResponseEntity<?> matchProjects(@PathVariable Long userId) {
        return ResponseEntity.ok(synapseService.matchProjectsForUser(userId));
    }

    // 7.Projeye Başvur (POST /api/applications)
    @PostMapping("/applications")
    public ResponseEntity<?> applyToProject(@RequestBody Map<String, Object> body) {
        try {
            Long userId = Long.valueOf(body.get("userId").toString());
            Long projectId = Long.valueOf(body.get("projectId").toString());
            boolean ndaAccepted = Boolean.TRUE.equals(body.get("ndaAccepted"));
            return ResponseEntity.ok(synapseService.applyToProject(userId, projectId, ndaAccepted));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // 8. Kullanıcının Başvurularını Getir (GET /api/applications/{userId})
    @GetMapping("/applications/{userId}")
    public ResponseEntity<?> getUserApplications(@PathVariable Long userId) {
        return ResponseEntity.ok(synapseService.getApplicationsByUser(userId));
    }
    // 9. Tüm Başvuruları Listele (GET /api/applications)
    @GetMapping("/applications")
    public ResponseEntity<?> getAllApplications() {
        return ResponseEntity.ok(synapseService.getAllApplications());
    }

    // 10. Başvuru Durumunu Güncelle (PUT /api/applications/{id})
    @PutMapping("/applications/{id}")
    public ResponseEntity<?> updateApplicationStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        String status = body.get("status");
        return ResponseEntity.ok(synapseService.updateApplicationStatus(id, status));
    }
    // 11. Kayıt Ol (POST /api/auth/register)
    @PostMapping("/auth/register")
    public ResponseEntity<?> register(@RequestBody Map<String, Object> body) {
        try {
            String fullName = (String) body.get("fullName");
            String email = (String) body.get("email");
            String password = (String) body.get("password");
            String department = (String) body.get("department");
            String role = (String) body.get("role");
            String belbinRole = (String) body.get("belbinRole");

            List<String> rawSkills = (List<String>) body.get("skills");
            Set<String> skillNames = new HashSet<>();
            if (rawSkills != null) {
                skillNames.addAll(rawSkills);
            }

            return ResponseEntity.ok(
                    synapseService.registerUser(fullName, email, password, department, role, belbinRole, skillNames)
            );
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // 12. Giriş Yap (POST /api/auth/login)
    @PostMapping("/auth/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        try {
            String email = body.get("email");
            String password = body.get("password");
            return ResponseEntity.ok(synapseService.loginUser(email, password));
        } catch (RuntimeException e) {
            return ResponseEntity.status(401).body(Map.of("error", e.getMessage()));
        }
    }

    // 13. Proje Sahibine Gelen Başvurular (GET /api/applications/owner/{ownerId})
    @GetMapping("/applications/owner/{ownerId}")
    public ResponseEntity<?> getOwnerApplications(@PathVariable Long ownerId) {
        return ResponseEntity.ok(synapseService.getApplicationsForOwner(ownerId));
    }
    // 14. Proje Mesajlarını Getir (GET /api/projects/{projectId}/messages?userId=1)
    @GetMapping("/projects/{projectId}/messages")
    public ResponseEntity<?> getProjectMessages(
            @PathVariable Long projectId,
            @RequestParam Long userId) {
        try {
            return ResponseEntity.ok(synapseService.getProjectMessages(projectId, userId));
        } catch (RuntimeException e) {
            return ResponseEntity.status(403).body(Map.of("error", e.getMessage()));
        }
    }

    // 15. Projeye Mesaj Gönder (POST /api/projects/{projectId}/messages)
    @PostMapping("/projects/{projectId}/messages")
    public ResponseEntity<?> sendProjectMessage(
            @PathVariable Long projectId,
            @RequestBody Map<String, Object> body) {
        try {
            Long senderId = Long.valueOf(body.get("senderId").toString());
            String content = (String) body.get("content");
            return ResponseEntity.ok(synapseService.sendMessage(projectId, senderId, content));
        } catch (RuntimeException e) {
            return ResponseEntity.status(403).body(Map.of("error", e.getMessage()));
        }
    }
}