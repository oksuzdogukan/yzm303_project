package com.localready.organization;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "organizations")
public class Organization {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrganizationType type;

    private String sector;
    private String city;

    @Column(name = "founded_year")
    private Integer foundedYear;

    @Column(name = "employee_count")
    private Integer employeeCount;

    // filled by the database default, never written by the application
    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Organization() {
        // required by JPA
    }

    public Organization(String name, OrganizationType type) {
        this.name = name;
        this.type = type;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public OrganizationType getType() { return type; }
    public String getSector() { return sector; }
    public String getCity() { return city; }
    public Integer getFoundedYear() { return foundedYear; }
    public Integer getEmployeeCount() { return employeeCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void updateProfile(String name, String sector, String city,
                              Integer foundedYear, Integer employeeCount) {
        this.name = name;
        this.sector = sector;
        this.city = city;
        this.foundedYear = foundedYear;
        this.employeeCount = employeeCount;
    }
}
