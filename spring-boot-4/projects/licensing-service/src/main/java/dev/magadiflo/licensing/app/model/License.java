package dev.magadiflo.licensing.app.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.springframework.hateoas.RepresentationModel;

import java.util.UUID;

/**
 * Representa la entidad y modelo HATEOAS para una Licencia.
 * <p>
 * Configuración de @EqualsAndHashCode:
 * - callSuper = false: Ignora los atributos de la superclase (RepresentationModel),
 * evitando que la presencia o diferencia de enlaces HTTP (links HATEOAS) afecte
 * la igualdad entre dos objetos License con los mismos datos.
 * - onlyExplicitlyIncluded = true: Restringe la generación de equals() y hashCode()
 * para que solo evalúe los campos marcados explícitamente con @EqualsAndHashCode.Include.
 * - @EqualsAndHashCode.Include: Marca el atributo 'id' como la única clave primaria/identidad
 * para determinar la igualdad del objeto.
 */

@ToString
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Setter
@Getter
@EqualsAndHashCode(callSuper = false, onlyExplicitlyIncluded = true)
@Entity
@Table(name = "licenses")
public class License extends RepresentationModel<License> {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @EqualsAndHashCode.Include
    private UUID licenseId;

    @Column(nullable = false)
    private UUID organizationId;

    private String description;

    @Column(nullable = false)
    private String productName;

    @Column(nullable = false)
    private String licenseType;

    private String comment;

    @Transient
    private String organizationName;
    @Transient
    private String contactName;
    @Transient
    private String contactEmail;
    @Transient
    private String contactPhone;
    @Transient
    private Integer port;

    public License withComments(String comment) {
        this.setComment(comment);
        return this;
    }
}
