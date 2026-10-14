package dev.magadiflo.organization.app.model.dto;

import java.util.UUID;

public record OrganizationChangeModel(String action,
                                      UUID organizationId,
                                      String correlationId) {
}
