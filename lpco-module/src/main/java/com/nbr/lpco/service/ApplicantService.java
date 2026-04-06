package com.nbr.lpco.service;

import com.nbr.lpco.dto.ApplicantRequest;
import com.nbr.lpco.entity.Applicant;
import com.nbr.lpco.exception.EntityNotFoundException;
import com.nbr.lpco.repository.ApplicantRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

// NEW FILE (Task 8): CRUD service for Applicant entity.
// Email uniqueness enforced here (409 Conflict) before reaching the DB unique constraint.
@Service
public class ApplicantService {

    private final ApplicantRepository applicantRepository;

    @Autowired
    public ApplicantService(ApplicantRepository applicantRepository) {
        this.applicantRepository = applicantRepository;
    }

    public Applicant createApplicant(ApplicantRequest request) {
        if (applicantRepository.existsByEmail(request.getEmail())) {
            throw new IllegalStateException(
                "An applicant with email '" + request.getEmail() + "' already exists");
        }
        Applicant applicant = new Applicant();
        applicant.setName(request.getName());
        applicant.setEmail(request.getEmail());
        applicant.setPhone(request.getPhone());
        return applicantRepository.save(applicant);
    }

    public Applicant getApplicant(Long id) {
        return applicantRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Applicant", id));
    }

    public List<Applicant> getAllApplicants() {
        return applicantRepository.findAll();
    }

    public Applicant updateApplicant(Long id, ApplicantRequest request) {
        Applicant applicant = getApplicant(id);
        // Allow updating to the same email (equalsIgnoreCase self-check); block stealing another applicant's email
        if (!applicant.getEmail().equalsIgnoreCase(request.getEmail())
                && applicantRepository.existsByEmail(request.getEmail())) {
            throw new IllegalStateException(
                "Email '" + request.getEmail() + "' is already used by another applicant");
        }
        applicant.setName(request.getName());
        applicant.setEmail(request.getEmail());
        applicant.setPhone(request.getPhone());
        return applicantRepository.save(applicant);
    }
}
