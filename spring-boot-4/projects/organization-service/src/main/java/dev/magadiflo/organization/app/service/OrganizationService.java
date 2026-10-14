package dev.magadiflo.organization.app.service;

import dev.magadiflo.organization.app.kafka.OrganizationProducer;
import dev.magadiflo.organization.app.model.Organization;
import dev.magadiflo.organization.app.model.enums.ActionEnum;
import dev.magadiflo.organization.app.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.UUID;

@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final Environment environment;
    private final OrganizationProducer organizationProducer;

    public Organization findById(UUID organizationId) {
        Organization organization = this.findOrganizationOrThrow(organizationId);
        int port = Integer.parseInt(Objects.requireNonNull(this.environment.getProperty("local.server.port")));
        organization.setPort(port);
        this.organizationProducer.publishOrganizationChange(ActionEnum.GET, organizationId);
        return organization;
    }

    @Transactional
    public Organization create(Organization organization) {
        Organization savedOrganization = this.organizationRepository.save(organization);
        this.organizationProducer.publishOrganizationChange(ActionEnum.CREATED, organization.getOrganizationId());
        return savedOrganization;
    }

    @Transactional
    public Organization update(Organization organization, UUID organizationId) {
        Organization organizationDB = this.findOrganizationOrThrow(organizationId);
        organizationDB.setName(organization.getName());
        organizationDB.setContactName(organization.getContactName());
        organizationDB.setContactEmail(organization.getContactEmail());
        organizationDB.setContactPhone(organization.getContactPhone());
        Organization updatedOrganization = this.organizationRepository.save(organizationDB);
        this.organizationProducer.publishOrganizationChange(ActionEnum.UPDATED, organizationId);
        return updatedOrganization;
    }

    @Transactional
    public void delete(UUID organizationId) {
        Organization organization = this.findOrganizationOrThrow(organizationId);
        this.organizationRepository.deleteById(organization.getOrganizationId());
        this.organizationProducer.publishOrganizationChange(ActionEnum.DELETED, organizationId);
    }

    private Organization findOrganizationOrThrow(UUID organizationId) {
        return this.organizationRepository.findById(organizationId)
                .orElseThrow(() -> new NoSuchElementException(
                        "No existe la organización con id %s".formatted(organizationId)
                ));
    }
}
