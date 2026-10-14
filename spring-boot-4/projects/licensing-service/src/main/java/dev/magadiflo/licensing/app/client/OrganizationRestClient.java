package dev.magadiflo.licensing.app.client;

import dev.magadiflo.licensing.app.model.Organization;
import dev.magadiflo.licensing.app.model.OrganizationModelRedis;
import dev.magadiflo.licensing.app.repository.OrganizationRedisRepository;
import dev.magadiflo.licensing.app.utils.UserContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Slf4j
@Service
public class OrganizationRestClient {

    private final RestClient restClient;
    private final OrganizationRedisRepository organizationRedisRepository;

    public OrganizationRestClient(@Qualifier("orgRestClient") RestClient.Builder builder,
                                  OrganizationRedisRepository organizationRedisRepository) {
        this.restClient = builder
                .baseUrl("http://organization-service/api/v1/organizations")
                .build();
        this.organizationRedisRepository = organizationRedisRepository;
    }

    public Organization getOrganization(UUID organizationId) {
        log.debug("Id de correlación: {}", UserContextHolder.getContext().getCorrelationId());

        OrganizationModelRedis organizationModelRedis = this.findOrganizationInCache(organizationId.toString());
        if (organizationModelRedis != null) {
            log.debug("Organización {} recuperada de Redis: {}", organizationId, organizationModelRedis);
            return this.mapToOrganization(organizationModelRedis);
        }

        log.debug("Organización {} no encontrada en Redis. Consultando organization-service", organizationId);
        Organization organization = this.restClient
                .get()
                .uri("/{organizationId}", organizationId)
                .retrieve()
                .body(Organization.class);

        if (organization != null) {
            this.saveOrganizationToRedis(this.mapToOrganizationModelRedis(organization));
        }
        return organization;
    }

    private Organization mapToOrganization(OrganizationModelRedis organizationModelRedis) {
        return new Organization(
                UUID.fromString(organizationModelRedis.getId()),
                organizationModelRedis.getName(),
                organizationModelRedis.getContactName(),
                organizationModelRedis.getContactEmail(),
                organizationModelRedis.getContactPhone(),
                organizationModelRedis.getPort()
        );
    }

    private OrganizationModelRedis mapToOrganizationModelRedis(Organization organization) {
        return OrganizationModelRedis.builder()
                .id(organization.organizationId().toString())
                .name(organization.name())
                .contactName(organization.contactName())
                .contactEmail(organization.contactEmail())
                .contactPhone(organization.contactPhone())
                .port(organization.port())
                .build();
    }

    private OrganizationModelRedis findOrganizationInCache(String organizationId) {
        try {
            return this.organizationRedisRepository.findById(organizationId).orElseGet(() -> null);
        } catch (Exception e) {
            log.error("Error al recuperar la organización {} de Redis: {}", organizationId, e.getMessage());
            return null;
        }
    }

    private void saveOrganizationToRedis(OrganizationModelRedis organizationModelRedis) {
        try {
            this.organizationRedisRepository.save(organizationModelRedis);
        } catch (Exception e) {
            log.error("Error al almacenar la organización {} en Redis: {}", organizationModelRedis.getId(), e.getMessage());
        }
    }
}
