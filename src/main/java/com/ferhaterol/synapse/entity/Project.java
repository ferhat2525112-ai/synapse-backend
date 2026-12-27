package com.ferhaterol.synapse.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "projects")
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Proje başlığı boş bırakılamaz")
    @Column(nullable = false)
    private String title;

    @NotBlank(message = "Proje açıklaması boş bırakılamaz")
    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;
    @Column(length = 2000)
    private String secretDetails;
    private String neededRole; // ANY veya Belbin rolü


    // SHA-256 zaman damgası özeti (fikir koruma için)
    @Column(length = 64)
    private String timestampHash;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    // Projeyi oluşturan kullanıcı (öğrenci veya akademisyen)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    // Projenin ihtiyaç duyduğu yetenekler (Jaccard eşleştirmesi için)
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "project_required_skills",
            joinColumns = @JoinColumn(name = "project_id"),
            inverseJoinColumns = @JoinColumn(name = "skill_id")
    )
    private Set<Skill> requiredSkills = new HashSet<>();

    public Project() {
        this.createdAt = LocalDateTime.now();
    }

    public Project(String title, String description, User owner) {
        this.title = title;
        this.description = description;
        this.owner = owner;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getTimestampHash() { return timestampHash; }
    public void setTimestampHash(String timestampHash) { this.timestampHash = timestampHash; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public User getOwner() { return owner; }
    public void setOwner(User owner) { this.owner = owner; }
    public Set<Skill> getRequiredSkills() { return requiredSkills; }
    public void setRequiredSkills(Set<Skill> requiredSkills) { this.requiredSkills = requiredSkills; }
    public String getSecretDetails() { return secretDetails; }
    public void setSecretDetails(String secretDetails) { this.secretDetails = secretDetails; }
    public String getNeededRole() { return neededRole; }
    public void setNeededRole(String neededRole) { this.neededRole = neededRole; }
}