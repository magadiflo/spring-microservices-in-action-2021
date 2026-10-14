package dev.magadiflo.licensing.app.model.dto;

import java.util.UUID;

public record OrganizationChange(String action,
                                 UUID organizationId,
                                 String correlationId) {
}
