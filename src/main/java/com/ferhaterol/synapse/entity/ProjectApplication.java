package com.ferhaterol.synapse.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "project_applications")
public class ProjectApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    private String status = "PENDING"; // PENDING, ACCEPTED, REJECTED
    private LocalDateTime appliedAt = LocalDateTime.now();
    private boolean ndaAccepted = false;
    private LocalDateTime ndaAcceptedAt;
    private String ndaSignatureHash;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getAppliedAt() { return appliedAt; }
    public void setAppliedAt(LocalDateTime appliedAt) { this.appliedAt = appliedAt; }
    public boolean isNdaAccepted() { return ndaAccepted; }
    public void setNdaAccepted(boolean ndaAccepted) { this.ndaAccepted = ndaAccepted; }

    public LocalDateTime getNdaAcceptedAt() { return ndaAcceptedAt; }
    public void setNdaAcceptedAt(LocalDateTime ndaAcceptedAt) { this.ndaAcceptedAt = ndaAcceptedAt; }

    public String getNdaSignatureHash() { return ndaSignatureHash; }
    public void setNdaSignatureHash(String ndaSignatureHash) { this.ndaSignatureHash = ndaSignatureHash; }
}