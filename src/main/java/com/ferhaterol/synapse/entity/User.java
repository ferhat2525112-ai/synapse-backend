package com.ferhaterol.synapse.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Ad soyad boş bırakılamaz")
    @Column(nullable = false)
    private String fullName;

    @Email(message = "Geçerli bir e-posta adresi giriniz")
    @NotBlank(message = "E-posta boş bırakılamaz")
    @Column(nullable = false, unique = true)
    private String email;

    @NotBlank(message = "Bölüm / Disiplin boş bırakılamaz")
    @Column(nullable = false)
    private String department;

    @Column(nullable = false)
    private String role; // "STUDENT" veya "ACADEMIC"
    private String password;
    private String belbinRole; // COORDINATOR, IMPLEMENTER, PLANT, ANALYST, TEAMWORKER

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "user_skills",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "skill_id")
    )
    private Set<Skill> skills = new HashSet<>();

    public User() {}

    public User(String fullName, String email, String department, String role) {
        this.fullName = fullName;
        this.email = email;
        this.department = department;
        this.role = role;
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public Set<Skill> getSkills() { return skills; }
    public void setSkills(Set<Skill> skills) { this.skills = skills; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getBelbinRole() { return belbinRole; }
    public void setBelbinRole(String belbinRole) { this.belbinRole = belbinRole; }
}