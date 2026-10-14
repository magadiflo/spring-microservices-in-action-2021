package dev.magadiflo.licensing.app.service;

import dev.magadiflo.licensing.app.client.OrganizationDiscoveryClient;
import dev.magadiflo.licensing.app.client.OrganizationFeignClient;
import dev.magadiflo.licensing.app.client.OrganizationRestClient;
import dev.magadiflo.licensing.app.client.OrganizationRestTemplateClient;
import dev.magadiflo.licensing.app.config.ServiceProperties;
import dev.magadiflo.licensing.app.model.Organization;
import dev.magadiflo.licensing.app.model.License;
import dev.magadiflo.licensing.app.repository.LicenseRepository;
import dev.magadiflo.licensing.app.utils.UserContextHolder;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class LicenseService {

    private final MessageSource message;
    private final LicenseRepository licenseRepository;
    private final ServiceProperties serviceProperties;

    private final OrganizationFeignClient organizationFeignClient;
    private final OrganizationRestTemplateClient organizationRestTemplateClient;
    private final OrganizationDiscoveryClient organizationDiscoveryClient;
    private final OrganizationRestClient organizationRestClient;

    @RateLimiter(name = "licenseService", fallbackMethod = "buildFallbackLicenseList")
    @Retry(name = "retryLicenseService", fallbackMethod = "buildFallbackLicenseList")
    @Bulkhead(name = "bulkheadLicenseService", fallbackMethod = "buildFallbackLicenseList")
    @CircuitBreaker(name = "licenseService", fallbackMethod = "buildFallbackLicenseList")
    public List<License> getLicensesByOrganization(UUID organizationId, String action) throws TimeoutException {
        log.debug("getLicensesByOrganization Correlation ID: {}", UserContextHolder.getContext().getCorrelationId());
        switch (action) {
            case "exception" -> this.timeoutException();
            case "sleep" -> this.sleep();
            case "random" -> this.randomlyRunLong();
        }
        return this.licenseRepository.findByOrganizationId(organizationId);
    }

    public List<License> buildFallbackLicenseList(UUID organizationId, String action, Throwable throwable) {
        log.info("Ejecutando método alternativo: buildFallbackLicenseList({}, {})", organizationId, action);
        log.info("Mensaje de error: {}", throwable.getMessage());
        return List.of(License.builder()
                .productName("No hay información de licencia disponible actualmente")
                .build());
    }

    public License getLicense(UUID organizationId, UUID licenseId, String httpClientType) {
        return this.licenseRepository.findByOrganizationIdAndLicenseId(organizationId, licenseId)
                .map(licenseDB -> {
                    Organization organization = this.retrieveOrganizationInfo(organizationId, httpClientType);
                    if (Objects.nonNull(organization)) {
                        licenseDB.setOrganizationName(organization.name());
                        licenseDB.setContactName(organization.contactName());
                        licenseDB.setContactEmail(organization.contactEmail());
                        licenseDB.setContactPhone(organization.contactPhone());
                        licenseDB.setPort(organization.port());
                    }
                    return licenseDB.withComments(this.serviceProperties.getProperty());
                }).orElseThrow(() -> new IllegalArgumentException(
                        this.message.getMessage("license.search.error.message", null, LocaleContextHolder.getLocale())
                                .formatted(licenseId, organizationId))
                );
    }

    public License getLicense(UUID licenseId, UUID organizationId) {
        return this.licenseRepository.findByOrganizationIdAndLicenseId(organizationId, licenseId)
                .map(license -> license.withComments(this.serviceProperties.getProperty()))
                .orElseThrow(() -> new NoSuchElementException(
                        this.message.getMessage("license.search.error.message", null, LocaleContextHolder.getLocale())
                                .formatted(licenseId, organizationId)
                ));
    }

    @Transactional
    public License createLicense(License license) {
        License licenseDB = this.licenseRepository.save(license);
        return licenseDB.withComments(this.serviceProperties.getProperty());
    }

    @Transactional
    public License updateLicense(UUID licenseId, License license) {
        return this.licenseRepository.findById(licenseId)
                .map(licenseDB -> {
                    licenseDB.setDescription(license.getDescription());
                    licenseDB.setLicenseType(license.getLicenseType());
                    licenseDB.setProductName(license.getProductName());
                    licenseDB.setOrganizationId(license.getOrganizationId());
                    return licenseDB;
                })
                .map(this.licenseRepository::save)
                .map(licenseDB -> licenseDB.withComments(this.serviceProperties.getProperty()))
                .orElseThrow(() -> new NoSuchElementException(
                        this.message.getMessage("license.search.error.update.message", null, LocaleContextHolder.getLocale())
                                .formatted(licenseId)
                ));
    }

    @Transactional
    public void deleteLicense(UUID licenseId) {
        License licenseDB = this.licenseRepository.findById(licenseId)
                .orElseThrow(() -> new NoSuchElementException(
                        this.message.getMessage("license.search.error.delete.message", null, LocaleContextHolder.getLocale())
                                .formatted(licenseId)
                ));
        this.licenseRepository.deleteById(licenseDB.getLicenseId());
    }

    private Organization retrieveOrganizationInfo(UUID organizationId, String httpClientType) {
        log.info("Estoy usando {} como cliente HTTP", httpClientType);
        return switch (httpClientType) {
            case "feign" -> this.organizationFeignClient.getOrganization(organizationId);
            case "restTemplate" -> this.getOrganization(organizationId);
            case "discovery" -> this.organizationDiscoveryClient.getOrganization(organizationId);
            case "restClient" -> this.organizationRestClient.getOrganization(organizationId);
            default -> null;
        };
    }

    @CircuitBreaker(name = "organizationService")
    private Organization getOrganization(UUID organizationId) {
        return this.organizationRestTemplateClient.getOrganization(organizationId);
    }

    private void randomlyRunLong() throws TimeoutException {
        Random random = new Random();
        int randomNum = random.nextInt(4) + 1;
        if (randomNum == 1) this.timeoutException();
        if (randomNum == 3) this.sleep();
    }

    private void sleep() {
        try {
            TimeUnit.SECONDS.sleep(5);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Interrupción", e);
        }
    }

    private void timeoutException() throws TimeoutException {
        throw new TimeoutException();
    }
}
