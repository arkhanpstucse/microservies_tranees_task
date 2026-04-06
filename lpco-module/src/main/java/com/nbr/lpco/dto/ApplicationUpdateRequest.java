package com.nbr.lpco.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// NEW FILE (Task 3.5): PATCH DTO — only productName is patchable while status is PENDING.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationUpdateRequest {

    @NotBlank(message = "Product name must not be blank")
    @Size(min = 2, max = 100)
    private String productName;
}
