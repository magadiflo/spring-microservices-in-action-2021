package dev.magadiflo.organization.app.repository;

import dev.magadiflo.organization.app.model.Organization;
import org.springframework.data.repository.CrudRepository;

import java.util.UUID;

public interface OrganizationRepository extends CrudRepository<Organization, UUID> {
}
