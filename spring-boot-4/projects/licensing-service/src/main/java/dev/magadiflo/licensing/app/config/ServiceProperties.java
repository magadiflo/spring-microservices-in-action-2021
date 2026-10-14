package dev.magadiflo.licensing.app.config;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;

/**
 * Representa las propiedades de configuración de la aplicación bajo el prefijo
 * {@code example}.
 *
 * <p>Para habilitar el binding de estas propiedades:
 *
 * <ol>
 *     <li>Anotar la clase principal de Spring Boot con
 *     {@code @ConfigurationPropertiesScan} para que Spring detecte
 *     automáticamente las clases anotadas con {@code @ConfigurationProperties}.</li>
 *     <li>Anotar esta clase con {@code @ConfigurationProperties(prefix = "example")},
 *     indicando que sus propiedades se obtienen del bloque {@code example}
 *     del archivo de configuración.</li>
 * </ol>
 *
 * <p>Por ejemplo, la siguiente configuración:
 *
 * <pre>{@code
 * example:
 *   property: 'soy una propiedad de ejemplo'
 * }</pre>
 *
 * <p>se vincula con el parámetro correspondiente del constructor de esta clase.
 *
 * <p>La clase utiliza un único constructor, generado mediante
 * {@code @RequiredArgsConstructor}, que recibe todas las propiedades
 * declaradas como {@code final}. Al existir un único constructor, Spring Boot
 * lo utiliza para realizar el binding de las propiedades de configuración.
 *
 * <p>Las propiedades son inmutables una vez creada la instancia, ya que se
 * almacenan en atributos {@code final} y la clase no expone métodos setter.
 *
 * <p>{@code @RefreshScope} permite que esta clase sea recreada cuando se
 * solicita un refresh de la configuración. De esta forma, una nueva instancia
 * puede recibir los valores actualizados sin necesidad de reiniciar la aplicación.
 *
 * @param property valor de la propiedad {@code example.property}
 */
@RequiredArgsConstructor
@Getter
@RefreshScope
@ConfigurationProperties(prefix = "example")
public class ServiceProperties {
    private final String property;
}
