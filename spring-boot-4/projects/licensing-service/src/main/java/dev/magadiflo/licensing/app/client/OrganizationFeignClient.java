package dev.magadiflo.licensing.app.client;

import dev.magadiflo.licensing.app.model.Organization;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

@FeignClient(name = "organization-service", path = "/api/v1/organizations")
public interface OrganizationFeignClient {

    @GetMapping(path = "/{organizationId}")
    Organization getOrganization(@PathVariable UUID organizationId);
}
