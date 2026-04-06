package com.nbr.lpco.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// NEW FILE (Task 8): Applicant entity representing the applicants table.
// Holds reusable applicant information linked to many applications via @OneToMany.
@Entity
@Table(name = "applicants")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Applicant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    // UNIQUE constraint enforced at DB level; existsByEmail() check in service prevents 409 before hitting DB
    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(length = 20)
    private String phone; // optional field
}
