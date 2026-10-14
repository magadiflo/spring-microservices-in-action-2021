package dev.magadiflo.licensing.app.repository;

import dev.magadiflo.licensing.app.model.License;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LicenseRepository extends CrudRepository<License, UUID> {
    List<License> findByOrganizationId(UUID organizationId);

    Optional<License> findByOrganizationIdAndLicenseId(UUID organizationId, UUID licenseId);
}
