package dev.magadiflo.licensing.app.controller;

import dev.magadiflo.licensing.app.model.License;
import dev.magadiflo.licensing.app.service.LicenseService;
import dev.magadiflo.licensing.app.utils.UserContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.hateoas.server.mvc.WebMvcLinkBuilder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeoutException;

/**
 * {version} corresponde a la versión de la API (API Versioning Spring Boot 4) y se establece mediante el atributo
 * {@code version = "1"} de {@link RequestMapping}.
 * <p>
 * {organizationId} es un marcador de posición que representa el identificador de la
 * organización que se proporciona como parte de la URL en cada solicitud. Esto permite
 * identificar y diferenciar los datos asociados a las distintas organizaciones que
 * utilizan el servicio.
 */

/*
TODO: Los enlaces HATEOAS salen con "{version}" sin resolver (templated=true).
Motivo: methodOn() solo rellena parámetros @PathVariable del método, y "version"
no es un argumento del controller (se resuelve aparte vía version="1" del mapping,
feature nueva de Spring Boot 4). En Spring Boot 3.2.5 no pasaba esto porque no
usábamos versionado nativo. No es prioridad ahora (foco: microservicios), pero
si se retoma: revisar cómo resolver ese {version} en los enlaces, y verificar si
para entonces Spring ya ofrece alguna solución nativa a este problema. Actualmente
los enlaces se generan así:
http://localhost:8080/api/{version}/organization/optimaGrowth/licenses/0235431845
*/
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping(path = "/api/{version}/organization/{organizationId}/licenses", version = "1")
public class LicenseController {

    private final LicenseService licenseService;

    @GetMapping
    public ResponseEntity<List<License>> getLicenses(@PathVariable UUID organizationId,
                                                     @RequestParam(defaultValue = "success") String action) throws TimeoutException {
        log.info("LicenseServiceController Correlation ID: {}", UserContextHolder.getContext().getCorrelationId());
        return ResponseEntity.ok(this.licenseService.getLicensesByOrganization(organizationId, action));
    }

    @GetMapping(path = "/{licenseId}/{httpClientType}")
    public ResponseEntity<License> getLicenseWithClient(@PathVariable UUID organizationId,
                                                        @PathVariable UUID licenseId,
                                                        @PathVariable String httpClientType) {
        return ResponseEntity.ok(this.licenseService.getLicense(organizationId, licenseId, httpClientType));
    }

    @GetMapping(path = "/{licenseId}")
    public ResponseEntity<License> getLicense(@PathVariable UUID organizationId, @PathVariable UUID licenseId) {
        License license = this.licenseService.getLicense(licenseId, organizationId);

        license.add(
                WebMvcLinkBuilder
                        .linkTo(WebMvcLinkBuilder.methodOn(LicenseController.class)
                                .getLicense(organizationId, licenseId))
                        .withSelfRel(),
                WebMvcLinkBuilder
                        .linkTo(WebMvcLinkBuilder.methodOn(LicenseController.class)
                                .createLicense(license))
                        .withRel("createLicense"),
                WebMvcLinkBuilder
                        .linkTo(WebMvcLinkBuilder.methodOn(LicenseController.class)
                                .updateLicense(licenseId, license))
                        .withRel("updateLicense"),
                WebMvcLinkBuilder
                        .linkTo(WebMvcLinkBuilder.methodOn(LicenseController.class)
                                .deleteLicense(licenseId))
                        .withRel("deleteLicense")
        );

        return ResponseEntity.ok(license);
    }

    @PostMapping
    public ResponseEntity<License> createLicense(@RequestBody License license) {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.licenseService.createLicense(license));
    }

    @PutMapping(path = "/{licenseId}")
    public ResponseEntity<License> updateLicense(@PathVariable UUID licenseId, @RequestBody License license) {
        return ResponseEntity.ok(this.licenseService.updateLicense(licenseId, license));
    }

    @DeleteMapping(path = "/{licenseId}")
    public ResponseEntity<Void> deleteLicense(@PathVariable UUID licenseId) {
        this.licenseService.deleteLicense(licenseId);
        return ResponseEntity.noContent().build();
    }
}
