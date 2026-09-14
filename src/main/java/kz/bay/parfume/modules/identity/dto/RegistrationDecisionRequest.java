package kz.bay.parfume.modules.identity.dto;

import jakarta.validation.constraints.Size;

public record RegistrationDecisionRequest(
        @Size(max = 500) String adminComment
) {
}
