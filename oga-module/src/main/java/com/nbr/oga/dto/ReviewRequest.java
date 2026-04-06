package com.nbr.oga.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Unchanged: internal DTO used by LPCO module to trigger review creation.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReviewRequest {
    private Long applicationId;
}
