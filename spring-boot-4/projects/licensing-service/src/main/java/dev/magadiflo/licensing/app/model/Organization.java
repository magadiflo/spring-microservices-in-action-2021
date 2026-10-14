package dev.magadiflo.licensing.app.model;

import java.util.UUID;

public record Organization(UUID organizationId,
                           String name,
                           String contactName,
                           String contactEmail,
                           String contactPhone,
                           Integer port) {
}
