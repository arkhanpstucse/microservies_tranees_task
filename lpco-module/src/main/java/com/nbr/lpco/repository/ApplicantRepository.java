package com.nbr.lpco.repository;

import com.nbr.lpco.entity.Applicant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

// NEW FILE (Task 8): Repository for the applicants table.
@Repository
public interface ApplicantRepository extends JpaRepository<Applicant, Long> {

    Optional<Applicant> findByEmail(String email);

    boolean existsByEmail(String email);
}
