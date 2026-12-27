package com.ferhaterol.synapse.service;

import com.ferhaterol.synapse.entity.Project;
import com.ferhaterol.synapse.entity.ProjectApplication;
import com.ferhaterol.synapse.entity.ProjectMessage;
import com.ferhaterol.synapse.entity.Skill;
import com.ferhaterol.synapse.entity.User;
import com.ferhaterol.synapse.repository.ProjectApplicationRepository;
import com.ferhaterol.synapse.repository.ProjectMessageRepository;
import com.ferhaterol.synapse.repository.ProjectRepository;
import com.ferhaterol.synapse.repository.SkillRepository;
import com.ferhaterol.synapse.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class SynapseService {

    public record MatchResult(
            Long projectId,
            String title,
            String description,
            String secretDetails,
            boolean unlocked,
            String neededRole,
            boolean roleMatched,
            String timestampHash,
            double matchScore
    ) {}

    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final SkillRepository skillRepository;
    private final ProjectApplicationRepository applicationRepository;
    private final ProjectMessageRepository messageRepository;

    public SynapseService(UserRepository userRepository,
                          ProjectRepository projectRepository,
                          SkillRepository skillRepository,
                          ProjectApplicationRepository applicationRepository,
                          ProjectMessageRepository messageRepository) {
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
        this.skillRepository = skillRepository;
        this.applicationRepository = applicationRepository;
        this.messageRepository = messageRepository;
    }

    // 1. Yeni Kullanıcı Oluştur
    public User createUser(String fullName, String email, String department, String role, Set<String> skillNames) {
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setDepartment(department);
        user.setRole(role);
        user.setBelbinRole("IMPLEMENTER");
        user.setSkills(resolveSkills(skillNames));
        return userRepository.save(user);
    }

    // 2. Yeni Proje Oluştur (SHA-256 Zaman Damgalı + Gizli Detaylı + Belbin Rolü)
    public Project createProject(String title, String description, String secretDetails, String neededRole, Long ownerId, Set<String> requiredSkillNames) {
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı: " + ownerId));

        Project project = new Project();
        project.setTitle(title);
        project.setDescription(description);
        project.setSecretDetails(secretDetails);
        project.setNeededRole(neededRole != null && !neededRole.isBlank() ? neededRole : "ANY");
        project.setOwner(owner);
        project.setRequiredSkills(resolveSkills(requiredSkillNames));
        project.setCreatedAt(LocalDateTime.now());

        String hashInput = title + description + (secretDetails != null ? secretDetails : "") + ownerId + project.getCreatedAt().toString();
        project.setTimestampHash(generateSha256(hashInput));

        return projectRepository.save(project);
    }

    // 3. Akıllı Eşleştirme (%70 Jaccard + %30 Belbin Rolü) + 3 Aşamalı Fikir Gizliliği
    public List<MatchResult> matchProjectsForUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı: " + userId));

        Set<String> userSkills = new HashSet<>();
        if (user.getSkills() != null) {
            for (Skill s : user.getSkills()) {
                userSkills.add(s.getName().toLowerCase());
            }
        }

        // Kullanıcının ONAYLANAN (ACCEPTED) projelerini bul
        Set<Long> acceptedProjectIds = new HashSet<>();
        for (ProjectApplication app : applicationRepository.findByUserId(userId)) {
            if ("ACCEPTED".equalsIgnoreCase(app.getStatus()) && app.getProject() != null) {
                acceptedProjectIds.add(app.getProject().getId());
            }
        }

        List<Project> allProjects = projectRepository.findAll();
        List<MatchResult> results = new ArrayList<>();

        for (Project project : allProjects) {
            Set<String> projectSkills = new HashSet<>();
            if (project.getRequiredSkills() != null) {
                for (Skill s : project.getRequiredSkills()) {
                    projectSkills.add(s.getName().toLowerCase());
                }
            }

            Set<String> intersection = new HashSet<>(userSkills);
            intersection.retainAll(projectSkills);

            Set<String> union = new HashSet<>(userSkills);
            union.addAll(projectSkills);

            double jaccard = union.isEmpty() ? 0.0 : (double) intersection.size() / union.size();

            String pRole = project.getNeededRole() != null ? project.getNeededRole() : "ANY";
            String uRole = user.getBelbinRole() != null ? user.getBelbinRole() : "";
            boolean roleMatched = "ANY".equalsIgnoreCase(pRole) || pRole.equalsIgnoreCase(uRole);

            double totalScore = (jaccard * 70.0) + (roleMatched ? 30.0 : 0.0);
            double roundedScore = Math.round(totalScore * 100.0) / 100.0;

            boolean isOwner = project.getOwner() != null && project.getOwner().getId().equals(userId);
            boolean isUnlocked = isOwner || acceptedProjectIds.contains(project.getId());

            results.add(new MatchResult(
                    project.getId(),
                    project.getTitle(),
                    project.getDescription(),
                    isUnlocked ? project.getSecretDetails() : null,
                    isUnlocked,
                    pRole,
                    roleMatched,
                    project.getTimestampHash(),
                    roundedScore
            ));
        }

        results.sort(Comparator.comparingDouble(MatchResult::matchScore).reversed());
        return results;
    }

    // 4. Skill nesnelerini veritabanından bul veya oluştur
    private Set<Skill> resolveSkills(Set<String> skillNames) {
        Set<Skill> skills = new HashSet<>();
        if (skillNames == null) {
            return skills;
        }

        for (String name : skillNames) {
            String trimmed = name.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            Skill skill = skillRepository.findByNameIgnoreCase(trimmed)
                    .orElseGet(() -> {
                        Skill newSkill = new Skill();
                        newSkill.setName(trimmed);
                        return skillRepository.save(newSkill);
                    });
            skills.add(skill);
        }
        return skills;
    }

    // 5. SHA-256 Özet (Hash) Üretici
    private String generateSha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedHash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : encodedHash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algoritması bulunamadı", e);
        }
    }

    // 6. Tüm Projeleri Listele
    public List<Project> getAllProjects() {
        return projectRepository.findAll();
    }

    // 7. ID'ye Göre Proje Sil
    public void deleteProject(Long id) {
        projectRepository.deleteById(id);
    }

    // 8. Tüm Kullanıcıları Listele
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // 9. Projeye Başvur (Dijital NDA Onaylı + SHA-256 İmzalı)
    public ProjectApplication applyToProject(Long userId, Long projectId, boolean ndaAccepted) {
        if (!ndaAccepted) {
            throw new RuntimeException("Başvuru yapabilmek için Gizlilik Sözleşmesini (NDA) onaylamalısınız!");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı: " + userId));
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Proje bulunamadı: " + projectId));

        LocalDateTime now = LocalDateTime.now();
        ProjectApplication app = new ProjectApplication();
        app.setUser(user);
        app.setProject(project);
        app.setStatus("PENDING");
        app.setAppliedAt(now);
        app.setNdaAccepted(true);
        app.setNdaAcceptedAt(now);

        String sigInput = "SYNAPSE_NDA_V1|" + userId + "|" + projectId + "|" + now.toString();
        app.setNdaSignatureHash(generateSha256(sigInput));

        return applicationRepository.save(app);
    }

    // 10. Kullanıcının Başvurularını Listele
    public List<ProjectApplication> getApplicationsByUser(Long userId) {
        return applicationRepository.findByUserId(userId);
    }

    // 11. Tüm Başvuruları Listele
    public List<ProjectApplication> getAllApplications() {
        return applicationRepository.findAll();
    }

    // 12. Başvuru Durumunu Güncelle (ACCEPTED / REJECTED)
    public ProjectApplication updateApplicationStatus(Long applicationId, String status) {
        ProjectApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new RuntimeException("Başvuru bulunamadı: " + applicationId));
        app.setStatus(status);
        return applicationRepository.save(app);
    }

    // 13. Kayıt Ol (Şifre SHA-256 ile saklanır + Belbin Rolü)
    public User registerUser(String fullName, String email, String password, String department, String role, String belbinRole, Set<String> skillNames) {
        if (userRepository.findByEmail(email).isPresent()) {
            throw new RuntimeException("Bu e-posta adresi zaten kayıtlı!");
        }
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPassword(generateSha256(password));
        user.setDepartment(department);
        user.setRole(role);
        user.setBelbinRole(belbinRole != null && !belbinRole.isBlank() ? belbinRole : "IMPLEMENTER");
        user.setSkills(resolveSkills(skillNames));
        return userRepository.save(user);
    }

    // 14. Giriş Yap
    public User loginUser(String email, String password) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("E-posta veya şifre hatalı!"));
        String hashedInput = generateSha256(password);
        if (user.getPassword() == null || !user.getPassword().equals(hashedInput)) {
            throw new RuntimeException("E-posta veya şifre hatalı!");
        }
        return user;
    }

    // 15. Sadece Proje Sahibinin Projelerine Gelen Başvurular
    public List<ProjectApplication> getApplicationsForOwner(Long ownerId) {
        return applicationRepository.findByProjectOwnerId(ownerId);
    }

    // 16. Proje Sohbetine Erişim Kontrolü (Sahip veya Onaylı Üye)
    private boolean hasProjectAccess(Project project, Long userId) {
        if (project.getOwner() != null && project.getOwner().getId().equals(userId)) {
            return true;
        }
        return applicationRepository.findByUserId(userId).stream()
                .anyMatch(app -> app.getProject() != null
                        && app.getProject().getId().equals(project.getId())
                        && "ACCEPTED".equalsIgnoreCase(app.getStatus()));
    }

    // 17. Projeye Mesaj Gönder
    public ProjectMessage sendMessage(Long projectId, Long senderId, String content) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Proje bulunamadı: " + projectId));
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı: " + senderId));

        if (!hasProjectAccess(project, senderId)) {
            throw new RuntimeException("Bu projenin sohbetine erişim yetkiniz yok!");
        }

        ProjectMessage msg = new ProjectMessage();
        msg.setProject(project);
        msg.setSender(sender);
        msg.setContent(content);
        msg.setSentAt(LocalDateTime.now());
        return messageRepository.save(msg);
    }

    // 18. Proje Mesajlarını Getir
    public List<ProjectMessage> getProjectMessages(Long projectId, Long userId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Proje bulunamadı: " + projectId));

        if (!hasProjectAccess(project, userId)) {
            throw new RuntimeException("Bu projenin sohbetini görme yetkiniz yok!");
        }
        return messageRepository.findByProjectIdOrderBySentAtAsc(projectId);
    }
}