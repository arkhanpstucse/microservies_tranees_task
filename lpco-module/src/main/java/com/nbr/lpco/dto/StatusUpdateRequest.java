package com.nbr.lpco.dto;

import com.nbr.lpco.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// NEW FILE (Task 5): Replaces Map<String,String> in updateToApproved endpoint.
// Using enum type means Jackson rejects any unknown string value with a 400 automatically.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StatusUpdateRequest {

    @NotNull(message = "Status must not be null")
    private ApplicationStatus status;
}
