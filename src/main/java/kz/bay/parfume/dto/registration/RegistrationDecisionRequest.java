package kz.bay.parfume.dto.registration;

import jakarta.validation.constraints.Size;

public record RegistrationDecisionRequest(
        @Size(max = 500) String adminComment
) {
}
