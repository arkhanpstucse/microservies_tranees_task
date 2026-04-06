package com.nbr.oga.dto;

import com.nbr.oga.entity.ReviewStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// CHANGED (Task 10): Was just "private String status".
//   - status changed to ReviewStatus enum (Jackson rejects invalid values with 400 automatically).
//   - reviewerName added (@NotBlank — mandatory).
//   - remarks added (optional — no @NotBlank).
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalRequest {

    @NotNull(message = "Status must not be null")
    private ReviewStatus status;

    @NotBlank(message = "Reviewer name must not be blank")
    @Size(max = 100, message = "Reviewer name must not exceed 100 characters")
    private String reviewerName;

    @Size(max = 500, message = "Remarks must not exceed 500 characters")
    private String remarks; // optional
}
