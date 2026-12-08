# Spring Microservices in Action — Spring Boot 4

> Este directorio contiene una nueva implementación de **Spring Microservices in Action**
> utilizando `Spring Boot 4.1.1`.
>
> La implementación original del libro se encuentra en la raíz del repositorio y fue
> desarrollada utilizando `Spring Boot 3.2.5`. Allí también se encuentra la documentación
> (`README.md` y archivos `.md`) correspondiente a los distintos capítulos y secciones
> del libro.
>
> Esta nueva implementación se desarrolla nuevamente desde cero utilizando `Spring Boot 4.1.1`,
> tomando como referencia tanto el contenido del libro como la documentación original
> existente en la raíz del repositorio.
>
> Dentro de este directorio se documentarán únicamente los cambios, diferencias o
> consideraciones necesarias debido a la actualización a **Spring Boot 4** y a las
> versiones actuales de sus dependencias. Por lo tanto, no se duplicará toda la
> documentación original, sino que se complementará cuando sea necesario.

---

## 📦 [JARs por Capas (Layered JARs) en Spring Boot](https://docs.spring.io/spring-boot/reference/packaging/container-images/efficient-images.html#packaging.container-images.efficient-images.layering)

La funcionalidad de **JARs por capas** permite separar las dependencias de una aplicación según su frecuencia de cambio.
Esto optimiza drásticamente los tiempos de construcción de imágenes Docker, ya que aprovecha el sistema de **caché por
capas** del motor de contenedores: si una capa no cambió, Docker la reutiliza en lugar de reconstruirla.

### ⚠️ Evolución y Cambios entre Versiones

| Versión de Spring Boot | Estado de `layertools`                                               |
|------------------------|----------------------------------------------------------------------|
| `< 3.3`                | ✅ Modo estable y único disponible (`layertools`)                    |
| `3.3 – 4.0.x`          | ⚠️ **Deprecated**. Se introduce el nuevo modo `tools` como reemplazo |
| `>= 4.1.0`             | ❌ **Eliminado por completo**. El uso de `tools` es obligatorio      |

> 💡 **Nota de compatibilidad**
> Ejecutar `-Djarmode=layertools` en Spring Boot `4.1+` producirá el siguiente error:
> ```
> Error: Unsupported jarmode 'layertools'
> ```

### 🛠️ Nuevos Comandos CLI (`jarmode=tools`)

#### 📋 1. Listar las capas del ejecutable

Muestra la estructura interna de organización del archivo `.jar`.

````bash
$ java -Djarmode=tools -jar .\target\licensing-service-0.0.1-SNAPSHOT.jar list-layers
dependencies
spring-boot-loader
snapshot-dependencies
application
````

#### 📂 2. Extraer las capas

Descompone el JAR en carpetas independientes, listas para copiarse por capas dentro de un contenedor.

```bash
$ java -Djarmode=tools -jar .\target\licensing-service-0.0.1-SNAPSHOT.jar extract --layers --destination extracted
```

**📌 Desglose del comando:**

| Parámetro                 | Descripción                                                                                                                                                                                                                                                                             |
|---------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `extract`                 | Extrae el contenido del `.jar`.                                                                                                                                                                                                                                                         |
| `--layers`                | Organiza la extracción en capas: `dependencies`, `spring-boot-loader`, `snapshot-dependencies` y `application`.                                                                                                                                                                         |
| `--destination extracted` | Define el directorio de salida. **Debe estar vacío o no existir**; de lo contrario se produce el error `M:\app\. already exists and is not empty`. Si se omite esta bandera, las capas se extraen por defecto en un subdirectorio con el mismo nombre que el `.jar` (sin la extensión). |

### 🗂️ Ubicación de las Capas Extraídas

| Comportamiento            | Ubicación de salida                                                                                                                            |
|---------------------------|------------------------------------------------------------------------------------------------------------------------------------------------|
| **Legacy** (`layertools`) | Las capas se extraían directamente en la raíz del directorio de ejecución.                                                                     |
| **Actual** (`tools`)      | Por defecto, se crea un subdirectorio con el nombre del `.jar` (sin extensión). Este comportamiento se puede sobrescribir con `--destination`. |

**Ejemplo de salida en consola:**

````bash
M:\app
$ java -Djarmode=tools -jar .\target\licensing-service-0.0.1-SNAPSHOT.jar extract --layers --destination extracted

M:\app
$ ls -l
total 0
drwxr-xr-x 1 magadiflo 197121 0 Sep  2 12:21 extracted/
drwxr-xr-x 1 magadiflo 197121 0 Sep  2 11:45 target/

M:\app\extracted
$ ls -l
total 0
drwxr-xr-x 1 magadiflo 197121 0 Sep  2 12:21 application/
drwxr-xr-x 1 magadiflo 197121 0 Sep  2 12:21 dependencies/
drwxr-xr-x 1 magadiflo 197121 0 Sep  2 12:21 snapshot-dependencies/
drwxr-xr-x 1 magadiflo 197121 0 Sep  2 12:21 spring-boot-loader/

M:\app\extracted\application
$ ls -l
total 16
-rw-r--r-- 1 magadiflo 197121 12845 Sep  1 12:00 licensing-service-0.0.1-SNAPSHOT.jar

M:\app\extracted\dependencies
$ ls -l
total 8
drwxr-xr-x 1 magadiflo 197121 0 Sep  2 12:21 lib/

M:\app\extracted\dependencies\lib
$ ls -l
total 22544
-rw-r--r-- 1 magadiflo 197121   30245 Aug  2  2025 accessors-smart-2.6.0.jar
-rw-r--r-- 1 magadiflo 197121  126093 Feb  1  1980 asm-9.7.1.jar
...otras dependencias

M:\app\extracted\snapshot-dependencies
$ ls -l
total 0

M:\app\extracted\spring-boot-loader
$ ls -l
total 0
````

### 🚀 La Bandera `--launcher`: ¿Usarla o no usarla?

En el comando anterior **no** usamos `--launcher`. Pero, ¿qué cambia si la incluimos?

- **Sin `--launcher`** (comportamiento por defecto en `Spring Boot 4.1+`):  
  Genera un **JAR indexado**. Dentro de `/application` se coloca un `application.jar` liviano que contiene únicamente
  tus clases de negocio, más un archivo manifest/índice (`Classpath-Index`) que apunta a las dependencias en las otras
  carpetas. ➡️ Se arranca de forma **convencional**: `java -jar application.jar`.


- **Con `--launcher`** (estrategia "desempacada" tradicional):  
  Descomprime el código de la aplicación directamente en archivos `.class` y paquetes sueltos dentro de `/application`,
  e incluye las clases del cargador de Spring Boot en `spring-boot-loader/`. ➡️ Requiere arrancar mediante el punto de
  entrada `JarLauncher`.

```bash
$ java -Djarmode=tools -jar .\target\licensing-service-0.0.1-SNAPSHOT.jar extract --layers --launcher --destination extracted
```

Con esta variante, el `ENTRYPOINT` de la imagen Docker sería:

```dockerfile
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
```

📖 **Contexto histórico:** en versiones antiguas de Spring Boot, `--launcher` (o su equivalente) era la **única** forma
de lograr una imagen eficiente por capas, aunque a costa de perder la forma convencional de arrancar la aplicación. Hoy,
al omitir `--launcher`, se obtienen capas extraídas junto con un `.jar` mucho más liviano que contiene solo el código
fuente propio — con el beneficio adicional de poder ejecutarlo con el comando convencional:

```dockerfile
ENTRYPOINT ["java", "-jar", "application.jar"]
```

### 🔄 Tablas Comparativas

#### Comandos: Legacy vs. Actual

| Acción                  | Legacy (`Spring Boot < 4.1.0`) | Modo Actual (`Spring Boot >= 4.1.0`)                            |
|-------------------------|--------------------------------|-----------------------------------------------------------------|
| Listar capas            | `-Djarmode=layertools list`    | `-Djarmode=tools list-layers`                                   |
| Extraer capas           | `-Djarmode=layertools extract` | `-Djarmode=tools extract --layers`                              |
| Ubicación de extracción | Directorio actual              | Subdirectorio con nombre del JAR (salvo uso de `--destination`) |

#### `--launcher` vs. sin `--launcher`

| Característica                      | Con `--launcher`                                          | Sin `--launcher` (recomendado en Spring Boot 4+)                                        |
|-------------------------------------|-----------------------------------------------------------|-----------------------------------------------------------------------------------------|
| **Contenido de `/application`**     | Archivos `.class` sueltos y paquetes descomprimidos.      | Un `application.jar` liviano e indexado.                                                |
| **Punto de entrada (`ENTRYPOINT`)** | `java org.springframework.boot.loader.launch.JarLauncher` | `java -jar application.jar`                                                             |
| **Optimización de arranque**        | Carga directa desde archivos `.class`.                    | Rápido y compatible de forma nativa con **CDS** (*Class Data Sharing*) y **AOT Cache**. |
| **Directorio `spring-boot-loader`** | Contiene las clases del *launcher* de Spring.             | Queda vacío (no se requiere *launcher*).                                                |

#### Estructura del JAR: Original vs. Extraído

| Propiedad                      | JAR Original (`target/licensing-service.jar`)                               | `application.jar` Extraído (sin `--launcher`)                                                                                                                                                                    |
|--------------------------------|-----------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **Tipo de JAR**                | 🐘 **Fat JAR** / *Uber JAR*                                                 | 🪶 **Thin JAR** / *JAR indexado*                                                                                                                                                                                 |
| **Peso en disco**              | Grande (ej. 40–80 MB)                                                       | Muy liviano (ej. 200 KB–2 MB)                                                                                                                                                                                    |
| **Dependencias de terceros**   | Empaquetadas dentro, físicamente, en `BOOT-INF/lib/`.                       | No incluidas; viven en la carpeta externa `dependencies/lib/`.                                                                                                                                                   |
| **Código de la aplicación**    | En `BOOT-INF/classes/`.                                                     | En la raíz del JAR (`/com/tuempresa/...`).                                                                                                                                                                       |
| **Resolución de dependencias** | El cargador de Spring Boot las descomprime e indexa en memoria al arrancar. | Usa el atributo estándar de la JVM `Class-Path` en `META-INF/MANIFEST.MF`, que lista rutas relativas (`lib/*.jar`) hacia las dependencias externas. Es la propia JVM quien las resuelve, sin *loader* de Spring. |

> 💡 **Detalle técnico:** Este comportamiento no es una invención de Spring Boot, sino el mecanismo estándar de manifest
> `Class-Path` que define la propia especificación del formato JAR. Un extracto real del `MANIFEST.MF` generado (Spring
> Boot 4.1.1) lo confirma:
>
> ```
> Main-Class: dev.magadiflo.licensing.app.LicensingServiceApplication
> Spring-Boot-Version: 4.1.1
> Class-Path: lib/logback-classic-1.5.38.jar lib/logback-core-1.5.38.jar
>  lib/spring-boot-4.1.1.jar lib/spring-boot-jarmode-tools-4.1.1.jar ...
> ```
>
> Nótese también que `Main-Class` apunta **directamente** a la clase principal de la aplicación
> (`LicensingServiceApplication`), y no a un *launcher* de Spring Boot — por eso el arranque es tan directo con
> `java -jar application.jar`, sin capa intermedia de carga.

## [🐳 Creando una Imagen de Docker Eficiente con Spring Boot](https://docs.spring.io/spring-boot/reference/packaging/container-images/dockerfiles.html)

> 📖 **Documentación oficial consultada:** Spring Boot `4.1.1`
> [🔗 docs.spring.io — Dockerfiles](https://docs.spring.io/spring-boot/reference/packaging/container-images/dockerfiles.html)

Si bien es posible convertir un archivo `.jar` de Spring Boot en una imagen Docker con apenas unas pocas líneas en el
`Dockerfile`, aprovechar la funcionalidad de
**[capas por eficiencia (layering)](https://docs.spring.io/spring-boot/reference/packaging/container-images/efficient-images.html#packaging.container-images.efficient-images.layering)**
produce una imagen notablemente más optimizada.

Al construir un JAR que incluye el archivo de índice de capas, la dependencia **`spring-boot-jarmode-tools`** se agrega
automáticamente al proyecto. Gracias a este JAR en el *classpath*, es posible iniciar la aplicación en un **modo
especial** (`jarmode`) que le indica al código de arranque ejecutar algo completamente distinto a la aplicación en sí —
por ejemplo, extraer las capas del JAR en lugar de levantar el contexto de Spring.

El comando `extract` permite dividir la aplicación en capas independientes, listas para copiarse por separado dentro del
`Dockerfile`.

### 🐳 Dockerfile Estándar (con Layered JARs)

A continuación, se muestra un ejemplo completo:

````dockerfile
FROM bellsoft/liberica-openjdk-alpine:25-cds AS build
WORKDIR /build
COPY ./mvnw ./
COPY ./.mvn ./.mvn
COPY ./pom.xml ./
RUN sed -i -e 's/\r$//' ./mvnw && ./mvnw dependency:go-offline
COPY ./src ./src
RUN ./mvnw clean package -DskipTests

FROM bellsoft/liberica-openjre-alpine:25-cds AS extract
WORKDIR /extract
COPY --from=build /build/target/*.jar ./app.jar
RUN java -Djarmode=tools -jar app.jar extract --layers --destination extracted

FROM bellsoft/liberica-openjre-alpine:25-cds AS runner
WORKDIR /app
COPY --from=extract /extract/extracted/dependencies ./
COPY --from=extract /extract/extracted/spring-boot-loader ./
COPY --from=extract /extract/extracted/snapshot-dependencies ./
COPY --from=extract /extract/extracted/application ./
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
````

**Donde**

- Hemos construido un archivo `Dockerfile multi-stage` de tres etapas:

| Etapa        | Propósito                                                                                                                     |
|--------------|-------------------------------------------------------------------------------------------------------------------------------|
| 🔨 `build`   | Descarga las dependencias del proyecto, compila el código fuente y genera el JAR de la aplicación.                            |
| 📦 `extract` | Toma el JAR generado en `build` y extrae su contenido organizado en las capas de Spring Boot.                                 |
| 🚀 `runner`  | Construye la imagen final, copiando el contenido de cada capa directamente en `/app`, y define cómo se ejecuta la aplicación. |

- Usamos las siguientes imágenes:
    - [🔧 bellsoft/liberica-openjdk-alpine](https://hub.docker.com/r/bellsoft/liberica-openjdk-alpine) — JDK completo,
      usado en la etapa de compilación (`build`).
    - [⚙️ bellsoft/liberica-openjre-alpine](https://hub.docker.com/r/bellsoft/liberica-openjre-alpine) — Solo JRE,
      usado en las etapas de extracción (`extract`) y ejecución (`runner`), que no necesitan compilar código.


- `RUN java -Djarmode=tools -jar app.jar extract --layers --destination extracted`

| Elemento                  | Significado                                                                                                                                                     |
|---------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `-Djarmode=tools`         | Activa el *jarmode* de herramientas, que reemplaza el arranque normal de Spring Boot por utilidades de gestión del propio JAR (listar capas, extraerlas, etc.). |
| `extract`                 | Subcomando que indica que se debe extraer el contenido del JAR.                                                                                                 |
| `--layers`                | Organiza la extracción en las capas estándar de Spring Boot: `dependencies`, `spring-boot-loader`, `snapshot-dependencies` y `application`.                     |
| `--destination extracted` | Define el directorio de salida (`extracted`). Debe estar vacío o no existir previamente, o el comando fallará.                                                  |

- Copiado de capas en la etapa `runner`
    - En la etapa `runner`, cada capa extraída (`dependencies`, `spring-boot-loader`, `snapshot-dependencies`,
      `application`) se copia hacia `/app`, fusionando todo su contenido dentro de ese mismo directorio.
    - Como resultado de esa fusión, `/app` termina conteniendo un archivo `app.jar` — un **thin jar** (JAR liviano)
      que contiene únicamente el código fuente de la aplicación y la referencia a sus dependencias externas. Junto a
      este archivo se encuentra la carpeta `lib/`, que contiene precisamente esas dependencias externas referenciadas.
      Esa es la razón por la que el `ENTRYPOINT` puede arrancar la aplicación de forma convencional:
      ```dockerfile
      ENTRYPOINT ["java", "-jar", "app.jar"]
      ```

### 🏗️ Construyendo la imagen

Con el `Dockerfile` ya definido, se construye la imagen del microservicio:

````bash
M:\microservices-spring-boot-4 (main)                                                                                                         
$ docker image build -t licensing-service:v1 .\projects\licensing-service                                                                     
[+] Building 79.9s (24/24) FINISHED                                                                                                           
 => [internal] load build definition from Dockerfile                                                                                          
 => => transferring dockerfile: 854B                                                                                                          
 => [internal] load metadata for docker.io/bellsoft/liberica-openjre-alpine:25-cds                                                            
 => [internal] load metadata for docker.io/bellsoft/liberica-openjdk-alpine:25-cds                                                            
 => [auth] bellsoft/liberica-openjdk-alpine:pull token for registry-1.docker.io                                                               
 => [internal] load .dockerignore                                                                                                             
 => => transferring context: 2B                                                                                                               
 => [build 1/8] FROM docker.io/bellsoft/liberica-openjdk-alpine:25-cds@sha256:5315e79f4a99c9cb7786c580a24e0349c17880e4fdd00bb82f2d2d63ea6d80cb
 => => resolve docker.io/bellsoft/liberica-openjdk-alpine:25-cds@sha256:5315e79f4a99c9cb7786c580a24e0349c17880e4fdd00bb82f2d2d63ea6d80cb      
 => => sha256:5315e79f4a99c9cb7786c580a24e0349c17880e4fdd00bb82f2d2d63ea6d80cb 770B / 770B                                                    
 => => sha256:ea155af32a11b2ac073b2580b57e396caff50256d88312900aeef5ef6e7da891 953B / 953B                                                    
 => => sha256:a7ed60fb1a7ff4b36dd6e3301e7b16603c9c1ef5198974c5ebe220bac99a0357 15.95kB / 15.95kB                                              
 => => sha256:0326324d68531d281070d6518c966ae7a5d8e0a45b0afe1d47090bba802f8742 105.74MB / 105.74MB                                            
 => => extracting sha256:0326324d68531d281070d6518c966ae7a5d8e0a45b0afe1d47090bba802f8742                                                     
 => [internal] load build context                                                                                                             
 => => transferring context: 27.89kB                                                                                                          
 => [extract 1/4] FROM docker.io/bellsoft/liberica-openjre-alpine:25-cds                                                                      
 => [runner 2/6] WORKDIR /app                                                                                                                 
 => [extract 2/4] WORKDIR /extract                                                                                                            
 => [build 2/8] WORKDIR /build                                                                                                                
 => [build 3/8] COPY ./mvnw ./                                                                                                                
 => [build 4/8] COPY ./.mvn ./.mvn                                                                                                            
 => [build 5/8] COPY ./pom.xml ./                                                                                                             
 => [build 6/8] RUN sed -i -e 's/\r$//' ./mvnw && ./mvnw dependency:go-offline                                                                
 => [build 7/8] COPY ./src ./src                                                                                                              
 => [build 8/8] RUN ./mvnw clean package -DskipTests                                                                                          
 => [extract 3/4] COPY --from=build /build/target/*.jar ./app.jar                                                                             
 => [extract 4/4] RUN java -Djarmode=tools -jar app.jar extract --layers --destination extracted                                              
 => [runner 3/6] COPY --from=extract /extract/extracted/dependencies ./                                                                       
 => [runner 4/6] COPY --from=extract /extract/extracted/spring-boot-loader ./                                                                 
 => [runner 5/6] COPY --from=extract /extract/extracted/snapshot-dependencies ./                                                              
 => [runner 6/6] COPY --from=extract /extract/extracted/application ./                                                                        
 => exporting to image                                                                                                                        
 => => exporting layers                                                                                                                       
 => => writing image sha256:4f6cc0551f3e15477a97d3f3f94410afc49f467437a5cd560b01e5b05e8bb9f5                                                  
 => => naming to docker.io/library/licensing-service:v1                                                                                       
````

### 🚀 Levantando el contenedor

````bash
$ docker container run -d -p 8080:8080 --name c-licensing-service licensing-service:v1
c321044044c47b7f9f12c9e9068948eed5e30152786c176ba01d0d44017cf831
````

Verificamos que el contenedor se haya creado correctamente:

````bash
$ docker container ls -a
CONTAINER ID   IMAGE                  COMMAND                  CREATED          STATUS          PORTS                                         NAMES
c321044044c4   licensing-service:v1   "java -jar app.jar"      16 seconds ago   Up 16 seconds   0.0.0.0:8080->8080/tcp, [::]:8080->8080/tcp   c-licensing-service
````

### 🔍 Inspeccionando el contenido del contenedor

Al ingresar al contenedor y listar `/app`, se observa el **thin jar** `app.jar` (contiene solo el código fuente y
referencias a dependencias externas, proveniente de la capa `application`), junto con la carpeta `lib/` (proveniente de
la capa `dependencies`). Las demás capas (`spring-boot-loader`, `snapshot-dependencies`) quedan vacías, ya que en este
modo de extracción (sin `--launcher`) no se requiere el *loader* de Spring Boot.

En otras palabras: en `/app` se fusiona todo el contenido extraído de las distintas capas. Por eso la aplicación puede
ejecutarse con el comando convencional `java -jar app.jar`.

````bash
$ docker container exec -it c-licensing-service /bin/sh
/app # ls -l
total 20
-rw-r--r--    1 root     root         12845 Sep  3 18:03 app.jar
drwxr-xr-x    2 root     root          4096 Sep  3 18:03 lib
/app #
````

> 📌 **Nota histórica:** con el antiguo `layertools`, la aplicación extraída se ejecutaba dentro del contenedor mediante
> `java org.springframework.boot.loader.launch.JarLauncher`, ya que no se generaba un `.jar` ejecutable directamente
> como ahora sí lo hace `tools`.
>
> Vale recordar también que el `.jar` generado por `tools` **no es el JAR original** (*fat jar*), sino un **thin jar**:
> un archivo optimizado que contiene únicamente el código fuente de la aplicación más una referencia a sus dependencias
> externas (a través del atributo `Class-Path` en su `MANIFEST.MF`). Por eso ahora es posible usar el comando
> convencional:  
> `java -jar app.jar`.

### 🧪 Probando el microservicio

Realizamos una petición HTTP a uno de los *endpoints* expuestos:

````bash
$ curl -v -X POST -H "Content-Type: application/json" -H "Accept-Language: es" -d "{\"licenseId\": \"0235454846\", \"description\": \"Software product\", \"productName\": \"Teclado\", \"licenseType\": \"full\"}" http://localhost:8080/api/v1/organization/optimaGrowth/licenses
>
< HTTP/1.1 200
< Content-Type: text/plain;charset=UTF-8
< Content-Length: 170
< Date: Thu, 03 Sep 2026 18:20:08 GMT
<
Â¡Licencia creada License(id=null, licenseId=0235454846, organizationId=optimaGrowth, description=Software product, productName=Teclado, licenseType=full) con Ã©xito!
````

## [🚀 AOT Cache (Ahead-of-Time Cache)](https://docs.spring.io/spring-boot/reference/packaging/container-images/dockerfiles.html#packaging.container-images.dockerfiles.aot-cache)

> 📖 **Documentación oficial:** Spring Boot `4.1.1`
> - [🔗 docs.spring.io — AOT Cache en Dockerfiles](https://docs.spring.io/spring-boot/reference/packaging/container-images/dockerfiles.html#packaging.container-images.dockerfiles.aot-cache)
> - [🔗 docs.spring.io — AOT Cache (referencia general)](https://docs.spring.io/spring-boot/reference/packaging/aot-cache.html#packaging.aot-cache.aot-cache)

### 💡 ¿Qué es el AOT Cache?

Cada vez que una aplicación Java arranca, la JVM tiene que **leer, verificar, cargar y enlazar** (*link*) cada una de
las clases que la aplicación necesita. Para una aplicación Spring Boot típica, esto significa procesar entre **15.000 y
25.000 clases**, y ese trabajo se repite desde cero en **cada arranque**, incluso si es exactamente el mismo trabajo que
ya se hizo la vez anterior.

El **AOT Cache** (*Ahead-of-Time Cache*) es una funcionalidad de la JVM, parte del proyecto
**[Project Leyden](https://openjdk.org/projects/leyden/)** de OpenJDK, que resuelve justamente ese problema: permite
**capturar ese trabajo de carga y enlace de clases una sola vez**, durante una *"ejecución de entrenamiento"* (*training
run*), y guardarlo en un archivo compacto (`.aot`). En los arranques posteriores, la JVM simplemente **reutiliza ese
archivo** en lugar de repetir todo el proceso desde cero.

> 🧬 **Relación con CDS:** el AOT Cache es, en esencia, una evolución de **CDS** (*Class Data Sharing*), la funcionalidad
> de caché de clases que Spring Boot ya soportaba desde la versión `3.3`. El AOT Cache va un paso más allá: además de
> las clases, también puede almacenar **perfiles de *profiling*** que ayudan al compilador JIT a optimizar el código más
> rápido tras el arranque.

### 📊 Impacto real medido

Esta no es una optimización marginal. Según pruebas reportadas por la comunidad sobre aplicaciones Spring Boot reales:

- ⚡ **Reducción de tiempo de arranque:** hasta un **~50%** en algunos casos (por ejemplo, de 4.9s a 2.4s en un proyecto
  Spring Boot 3.3+).
- 📈 **Mejora en el *warmup*** (tiempo hasta alcanzar el rendimiento máximo): entre **15% y 25%** adicional.

### ⚠️ Requisito de versión

Esta funcionalidad requiere **Java 25 o superior**. El soporte para AOT Cache fue introducido de forma estable en Java
24 (`JEP 483`) y reforzado en Java 25 (`JEP 514` y `JEP 515`), por lo que en versiones anteriores de Java simplemente no
está disponible.

> 🛡️ **A diferencia de GraalVM Native Image:** el AOT Cache no compila la aplicación a un binario nativo ni elimina las
> capacidades dinámicas de la JVM (reflexión, carga dinámica de clases, etc.). Si en producción la aplicación se
> comporta
> de forma distinta a como lo hizo durante el entrenamiento, la JVM simplemente recurre a su comportamiento normal como
> respaldo — no hay riesgo de que la aplicación falle por esto.

### 🐳 Dockerfile con AOT Cache habilitado

Si se utiliza Java 25 o superior y se desea habilitar adicionalmente el AOT Cache, se puede usar el siguiente
`Dockerfile`:

````dockerfile
FROM bellsoft/liberica-openjdk-alpine:25-cds AS build
WORKDIR /build
COPY ./mvnw ./
COPY ./.mvn ./.mvn
COPY ./pom.xml ./
RUN sed -i -e 's/\r$//' ./mvnw && ./mvnw dependency:go-offline
COPY ./src ./src
RUN ./mvnw clean package -DskipTests

FROM bellsoft/liberica-openjre-alpine:25-cds AS extract
WORKDIR /extract
COPY --from=build /build/target/*.jar ./app.jar
RUN java -Djarmode=tools -jar app.jar extract --layers --destination extracted

FROM bellsoft/liberica-openjre-alpine:25-cds AS runner
WORKDIR /app
COPY --from=extract /extract/extracted/dependencies ./
COPY --from=extract /extract/extracted/spring-boot-loader ./
COPY --from=extract /extract/extracted/snapshot-dependencies ./
COPY --from=extract /extract/extracted/application ./
# 🏋️ Ejecuta el entrenamiento de caché AOT
RUN java -XX:AOTCacheOutput=app.aot -Dspring.context.exit=onRefresh -jar app.jar
EXPOSE 8080
# 🚀 Inicia la aplicación con el caché AOT habilitado.
# Esta estructura es eficiente para el arranque y compatible con el caché AOT.
ENTRYPOINT ["java", "-XX:AOTCache=app.aot", "-jar", "app.jar"]
````

### 🔍 Qué cambia respecto al `Dockerfile` estándar

Este `Dockerfile` es **prácticamente idéntico** al que ya construimos antes — la única diferencia son **dos líneas
nuevas** en la etapa `runner`:

| Línea añadida                                                                      | Qué hace                                                                                                                                                                                                                                                                       |
|------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `RUN java -XX:AOTCacheOutput=app.aot -Dspring.context.exit=onRefresh -jar app.jar` | Ejecuta una **corrida de entrenamiento**: arranca la aplicación normalmente, pero en lugar de quedarse escuchando peticiones, se detiene justo después de refrescar el contexto de Spring (`-Dspring.context.exit=onRefresh`) y vuelca todo lo aprendido al archivo `app.aot`. |
| `ENTRYPOINT ["java", "-XX:AOTCache=app.aot", "-jar", "app.jar"]`                   | En el arranque real (producción), le indica a la JVM que **cargue el archivo `app.aot`** generado en el paso anterior, en lugar de procesar las clases desde cero.                                                                                                             |

> 📌 **Importante:** el archivo `app.aot` es **específico de cada aplicación** — depende de las clases, beans y
> dependencias concretas de tu proyecto. No es algo que la imagen base (`bellsoft/liberica-openjre-alpine:25-cds`) pueda
> traer pre-generado, sin importar qué proveedor de imagen uses. Por eso este paso de entrenamiento (`RUN`) es
> **obligatorio** dentro del propio `Dockerfile`, sea cual sea la imagen base elegida.

### ⏱️ Build Time vs. Runtime: ¿Cuándo actúa el AOT Cache?

Hay que separar mentalmente **dos procesos que ocurren en momentos distintos**, y que no deben confundirse:

| Momento                                        | Comando que lo dispara                                                                                                       | Qué pasa con el AOT Cache                                                                                                                                                                                                                                                                                                                             |
|------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 1️⃣ **Construcción de la imagen** (*build time*) | `docker image build -t licensing-service:v1 .`                                                                               | 💰 **Se paga el costo.** El paso `RUN java -XX:AOTCacheOutput=app.aot ...` se ejecuta **una sola vez**, aquí, dentro del `Dockerfile`. Este paso arranca la aplicación brevemente, genera el archivo `app.aot`, y luego **se detiene** (`-Dspring.context.exit=onRefresh`). Este archivo `app.aot` queda **guardado dentro de la imagen** resultante. |
| 2️⃣ **Arranque del contenedor** (*runtime*)      | `docker container run ...` (o cuando Kubernetes/tu orquestador crea un nuevo Pod, o el autoescalado lanza una réplica nueva) | 🚀 **Se obtiene el beneficio.** El `ENTRYPOINT` usa `-XX:AOTCache=app.aot` para que la JVM **lea el archivo ya generado** en lugar de procesar las 15.000-25.000 clases desde cero. Esto ocurre **cada vez** que se levanta un contenedor nuevo a partir de esa imagen.                                                                               |

- ⚠️ El **costo** se paga en la etapa `runner`, durante el `docker image build` — específicamente en el paso
  `RUN java -XX:AOTCacheOutput=....` Esto pasa **una sola vez por cada vez que reconstruyes la imagen** (por ejemplo,
  cada vez que hay un nuevo release de tu microservicio).
- ✅ El **beneficio** se obtiene en el arranque del contenedor (`docker container run`, o cada nuevo Pod en Kubernetes)
  — ahí es donde la JVM realmente lee `app.aot` y arranca más rápido. Esto pasa cada vez que se inicia un contenedor
  nuevo — que en producción, con autoescalado o reinicios frecuentes, puede ser decenas o cientos de veces por cada
  imagen construida una sola vez.

````text
1 vez  →  docker image build   →  💰 Costo (segundos extra de build)
                  │
                  ▼
             app.aot queda
           guardado en la imagen
                  │
                  ▼
N veces →  docker container run →  🚀 Beneficio (arranque más rápido)
           (cada réplica, cada
            reinicio, cada scale-up) 
````

Pagas el costo una sola vez al construir la imagen, pero el beneficio se multiplica por cada contenedor que se levante a
partir de ella — de ahí que valga tanto la pena en escenarios con autoescalado o reinicios frecuentes.

### 🏗️ Construyendo la imagen

Con el `AOT Cache` habilitado en el `Dockerfile`, se construye la imagen del microservicio:

````bash
M:\microservices-spring-boot-4 (main)                                                                                                           
$ docker image build -t licensing-service:v2 .\projects\licensing-service                                                                       
[+] Building 13.6s (26/26) FINISHED                                                                                                             
 => [internal] load build definition from Dockerfile                                                                                            
 => => transferring dockerfile: 1.15kB                                                                                                          
 => [internal] load metadata for docker.io/bellsoft/liberica-openjre-alpine:25-cds                                                              
 => [internal] load metadata for docker.io/bellsoft/liberica-openjdk-alpine:25-cds                                                              
 => [auth] bellsoft/liberica-openjre-alpine:pull token for registry-1.docker.io                                                                 
 => [auth] bellsoft/liberica-openjdk-alpine:pull token for registry-1.docker.io                                                                 
 => [internal] load .dockerignore                                                                                                               
 => => transferring context: 2B                                                                                                                 
 => [build 1/8] FROM docker.io/bellsoft/liberica-openjdk-alpine:25-cds@sha256:5315e79f4a99c9cb7786c580a24e0349c17880e4fdd00bb82f2d2d63ea6d80cb  
 => [extract 1/4] FROM docker.io/bellsoft/liberica-openjre-alpine:25-cds@sha256:5b704756abb29c65f9b38ce88ca8e7638a414276b125dff012d7897c554e0845
 => => resolve docker.io/bellsoft/liberica-openjre-alpine:25-cds@sha256:5b704756abb29c65f9b38ce88ca8e7638a414276b125dff012d7897c554e0845        
 => [internal] load build context                                                                                                               
 => => transferring context: 1.91kB                                                                                                             
 => CACHED [runner 2/7] WORKDIR /app                                                                                                            
 => CACHED [extract 2/4] WORKDIR /extract                                                                                                       
 => CACHED [build 2/8] WORKDIR /build                                                                                                           
 => CACHED [build 3/8] COPY ./mvnw ./                                                                                                           
 => CACHED [build 4/8] COPY ./.mvn ./.mvn                                                                                                       
 => CACHED [build 5/8] COPY ./pom.xml ./                                                                                                        
 => CACHED [build 6/8] RUN sed -i -e 's/\r$//' ./mvnw && ./mvnw dependency:go-offline                                                           
 => CACHED [build 7/8] COPY ./src ./src                                                                                                         
 => CACHED [build 8/8] RUN ./mvnw clean package -DskipTests                                                                                     
 => CACHED [extract 3/4] COPY --from=build /build/target/*.jar ./app.jar                                                                        
 => CACHED [extract 4/4] RUN java -Djarmode=tools -jar app.jar extract --layers --destination extracted                                         
 => CACHED [runner 3/7] COPY --from=extract /extract/extracted/dependencies ./                                                                  
 => CACHED [runner 4/7] COPY --from=extract /extract/extracted/spring-boot-loader ./                                                            
 => CACHED [runner 5/7] COPY --from=extract /extract/extracted/snapshot-dependencies ./                                                         
 => CACHED [runner 6/7] COPY --from=extract /extract/extracted/application ./                                                                   
 => [runner 7/7] RUN java -XX:AOTCacheOutput=app.aot -Dspring.context.exit=onRefresh -jar app.jar                                               
 => exporting to image                                                                                                                          
 => => exporting layers                                                                                                                         
 => => writing image sha256:f5b0b074ded5490ec305ae5511e657ba1c7e07f819be1ca7eca54f17f8e87490                                                    
 => => naming to docker.io/library/licensing-service:v2                                                                                                                                                                         
````

> 💡 **Nota sobre el build:** todas las etapas anteriores a `runner 7/7` aparecen como `CACHED`, ya que el código fuente
> no cambió desde el `Dockerfile` estándar construido previamente — Docker reutilizó esas capas.
> El **único paso realmente nuevo** es `[runner 7/7]`, que corresponde exactamente al entrenamiento de AOT Cache que
> describimos antes: aquí es donde se **paga el costo** de generar `app.aot`, una sola vez, durante el
> `docker image build`.

### 🚀 Levantando el contenedor

````bash
$ docker container run -d -p 8080:8080 --name c-licensing-service licensing-service:v2
ddad537866ad4391133443ce1468058f9dd59df489b106fe893a3d670cd3cc0f
````

Verificamos que el contenedor se haya creado correctamente:

````bash
$ docker container ls -a
CONTAINER ID   IMAGE                  COMMAND                  CREATED          STATUS          PORTS                                         NAMES
ddad537866ad   licensing-service:v2   "java -XX:AOTCache=a…"   17 seconds ago   Up 16 seconds   0.0.0.0:8080->8080/tcp, [::]:8080->8080/tcp   c-licensing-service
````

📌 Nótese en la columna `COMMAND` que el contenedor ahora arranca con `java -XX:AOTCache=a…` (truncado por Docker),
confirmando que el `ENTRYPOINT` está usando efectivamente el archivo de caché generado cuando construimos la imagen con
`docker image build` — este es el momento donde se **obtiene el beneficio** descrito en la sección anterior.

### 🔍 Inspeccionando el contenido del contenedor

````bash
$ docker container exec -it c-licensing-service /bin/sh
/app # ls -l
total 58332
-rw-r--r--    1 root     root      59711488 Sep  4 04:07 app.aot
-rw-r--r--    1 root     root         12845 Sep  3 18:03 app.jar
drwxr-xr-x    2 root     root          4096 Sep  3 18:03 lib
/app #
````

> ⚖️ **Dato revelador:** el archivo `app.aot` pesa **~57 MB**, muchísimo más que el propio `app.jar` (apenas 12.5 KB).
> Esto tiene sentido: `app.aot` no contiene solo tu código, sino los datos de clases ya cargadas, enlazadas y perfiladas
> de **toda la aplicación** — incluyendo Spring Framework, Tomcat embebido, y el resto de dependencias que se
> ejercitaron durante el entrenamiento. Es justamente ese trabajo "pre-masticado" lo que le ahorra tiempo a la JVM en
> cada arranque posterior.

### 🧪 Probando el microservicio

Realizamos una petición HTTP a uno de los *endpoints* expuestos, para confirmar que la aplicación funciona correctamente
con el `AOT Cache` habilitado:

````bash
$ curl -v -X POST -H "Content-Type: application/json" -H "Accept-Language: es" -d "{\"licenseId\": \"0235454846\", \"description\": \"Software product\", \"productName\": \"Teclado\", \"licenseType\": \"full\"}" http://localhost:8080/api/v1/organization/optimaGrowth/licenses
>
< HTTP/1.1 200
< Content-Type: text/plain;charset=UTF-8
< Content-Length: 170
< Date: Fri, 04 Sep 2026 04:11:26 GMT
<
Â¡Licencia creada License(id=null, licenseId=0235454846, organizationId=optimaGrowth, description=Software product, productName=Teclado, licenseType=full) con Ã©xito!
````

✅ La respuesta `HTTP/1.1 200` confirma que la aplicación arranca y responde correctamente. El contenedor en ejecución
está usando activamente el AOT Cache — así lo confirma el `ENTRYPOINT` (`java -XX:AOTCache=app.aot -jar app.jar`),
que es el comando real con el que corre el proceso Java dentro del contenedor. El comportamiento funcional es idéntico
al `Dockerfile` estándar (mismo *endpoint*, misma respuesta); la diferencia real está en el tiempo de arranque interno
de la JVM, no visible directamente en este `curl`.

## 🤔 ¿Cuál Dockerfile usar: el estándar o el de AOT Cache?

| Escenario                                                                                                                                         | Dockerfile recomendado                                                                                                             |
|---------------------------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------|
| ✅ Usas Java 25+ y priorizas el **menor tiempo de arranque posible** (ideal para autoescalado, *serverless*, Kubernetes con reinicios frecuentes) | 🚀 **Con AOT Cache**                                                                                                               |
| ⚠️ Usas una versión de Java **menor a 25**                                                                                                        | 🔧 **Estándar (sin AOT Cache)** — la funcionalidad simplemente no está disponible                                                  |
| ⚠️ Tu *build* es sensible al tiempo de construcción de la imagen (el paso de entrenamiento añade tiempo extra al `docker build`)                  | 🔧 Evaluar caso por caso — el costo se paga una vez en el *build*, pero el beneficio se obtiene en **cada arranque** en producción |

Dado que en este proyecto ya se usa **Java 25**, la recomendación es adoptar la variante con **AOT Cache habilitado**.
El costo adicional se paga **una sola vez**, durante el `docker image build` (en el paso de entrenamiento dentro de
la etapa `runner`), mientras que el beneficio de un arranque más rápido se obtiene en **cada `docker container run`**
posterior — es decir, en cada contenedor que se levante a partir de esa misma imagen. En escenarios con autoescalado,
reinicios frecuentes o múltiples réplicas, ese beneficio se multiplica, haciendo que el costo inicial sea claramente
rentable.

---

## [🔒 Integrando Vault con el servicio Spring Cloud Config](https://github.com/magadiflo/spring-microservices-in-action-2021/blob/main/05.configuration-with-spring-cloud-config-server.md#integrando-vault-con-el-servicio-spring-cloud-config)

> 📖 **Referencia Oficial:**
> [Spring Cloud Config v4.0.5 - Vault Backend](https://docs.spring.io/spring-cloud-config/docs/current/reference/html/#vault-backend)

### ⚠️ Cambios en la Gestión de Dependencias (`Spring Boot 4.1+`)

En versiones anteriores de **Spring Boot (ej. 3.2.x)**, el artefacto `spring-cloud-config-server` traía de forma
transitiva un conjunto amplio de clientes y conectores de base de datos y seguridad.

A partir de **Spring Boot 4.1+**, el marco de trabajo sigue un enfoque modular y liviano: las dependencias de soporte
para backends específicos (como **HashiCorp Vault**) han sido desacopladas de la dependencia principal del servidor de
configuración.

### 🛠️ Configuración del Proyecto (`pom.xml`)

Para que `Spring Cloud Config Server` pueda comunicarse con el API de Vault, es **obligatorio agregar explícitamente**
la librería cliente de operaciones centrales de Spring Vault en el `pom.xml`:

````xml

<dependency>
    <groupId>org.springframework.vault</groupId>
    <artifactId>spring-vault-core</artifactId>
</dependency>
````

> #### 💡 ¿Por qué es necesaria esta dependencia?
> - El módulo `spring-cloud-config-server` contiene únicamente la lógica para transformar secretos en propiedades de

    Spring, pero no incluye el cliente de red para comunicarse con Vault.

> - La librería `spring-vault-core` proporciona la infraestructura requerida para gestionar las peticiones HTTP,

    autenticarse mediante tokens y procesar las respuestas de Vault. Sin esta dependencia en el classpath, el servidor
    de configuración carece de los mecanismos para conectarse y extraer los datos.

### 📚 Guía de Continuación

Luego de haber agregado esta dependencia, podemos seguir con la misma guía de nuestro repositorio
`spring-microservices-in-action-2021`, en el apartado
[Integrando Vault con el servicio Spring Cloud Config](https://github.com/magadiflo/spring-microservices-in-action-2021/blob/main/05.configuration-with-spring-cloud-config-server.md#integrando-vault-con-el-servicio-spring-cloud-config)

---

## ⚠️ RestClient + Eureka Client + `@LoadBalanced`

Al implementar `RestClient` en `licensing-service` para comunicarnos con `organization-service` a través de `Eureka`
y `Spring Cloud LoadBalancer`, nos encontramos con un problema al usar un único `RestClient.Builder` anotado con
`@LoadBalanced`.

> **Entorno:** Spring Boot `4.1.1` · Java `25` · Spring Cloud `2025.1.3`

### 🚨 Problema

Para poder invocar servicios usando su nombre lógico (`http://organization-service/api/v1/organizations`),
configuramos un único `RestClient.Builder` global marcado con `@LoadBalanced`:

```java

@Bean
@LoadBalanced
public RestClient.Builder restClientBuilder() {
    return RestClient.builder();
}
```

Al levantar la aplicación, el registro en Eureka fallaba de forma repetida con errores como:

```text
No servers available for service: localhost
No instances available for localhost
```

y, en el arranque, también aparecía de forma transitoria:

```text
BeanCurrentlyInCreationException: Error creating bean with name 'scopedTarget.eurekaClient'
```

### 🔍 Causa raíz

Desde versiones recientes de **Spring Cloud Netflix** (a partir de la línea `4.1.x`), `EurekaClient` dejó de depender
únicamente de Jersey/`RestTemplate`/`WebClient` como transporte HTTP hacia el *Eureka Server*: se añadió soporte
para usar **`RestClient`** como mecanismo de transporte (`RestClientTransportClientFactory`), como complemento a
`RestTemplateTransportClientFactory` —
ver [spring-cloud-netflix#4257](https://github.com/spring-cloud/spring-cloud-netflix/issues/4257).

El detalle importante es este: **para construir ese cliente interno, Eureka también necesita un `RestClient.Builder`
del contexto de Spring**. Si en tu aplicación solo existe **un** bean de tipo `RestClient.Builder` —y ese bean está
anotado con `@LoadBalanced`— Eureka termina usando, para sus propias llamadas HTTP hacia el *Eureka Server*, el
mismo builder "balanceado" que tú definiste para tus microservicios.

Esto es exactamente lo que explica el error observado:

```text
RestClient.Builder (único, @LoadBalanced)
        │
        ├── usado por EurekaClient → http://localhost:8761/eureka/
        │        └── Spring Cloud LoadBalancer intercepta la petición
        │             e interpreta "localhost" como un service-id
        │             → no existe tal servicio registrado
        │             → "No servers available for service: localhost"
        │
        └── usado por OrganizationRestClient → http://organization-service/...
```

`Spring Cloud LoadBalancer` intercepta **toda** petición hecha con un `RestClient` construido a partir de un
builder `@LoadBalanced`, y trata el *host* de la URL como un **service-id** a resolver vía *discovery* — sin
importar si esa URL en realidad apunta al propio Eureka Server. Como `localhost` no es un servicio registrado, la
resolución falla.

En cuanto a la `BeanCurrentlyInCreationException` sobre `scopedTarget.eurekaClient`: es consecuencia colateral de lo
anterior. Al intentar resolver ese único `RestClient.Builder` (que a su vez depende de la infraestructura de *load
balancing*, que a su vez depende del *discovery client*) mientras el propio `eurekaClient` —expuesto como *scoped
proxy*— todavía se está inicializando, se produce una referencia circular. Spring logra resolverla gracias
al mecanismo de *early reference* que aplica a los beans con *scope* (por eso la app finalmente arranca), pero el
síntoma queda registrado en el log como advertencia.

> Este comportamiento no es un error de `RestClient` en sí, ni una incompatibilidad entre `RestClient` y Eureka.
> Es una consecuencia de tener **un único** `RestClient.Builder` `@LoadBalanced` en el contexto, compartido —sin
> quererlo— entre el transporte interno de `EurekaClient` y las llamadas de negocio de la aplicación.

### 💡 Solución

La solución consiste en definir **dos `RestClient.Builder`** distintos, cada uno con una responsabilidad clara:

- Uno **normal** (sin *load balancing*), marcado como `@Primary`, para que sea el que Eureka use por defecto.
- Otro **load-balanced**, explícitamente calificado, destinado a las llamadas hacia otros microservicios.

```java

@Configuration
public class AppConfig {

    /* otros beans */

    @LoadBalanced
    @Bean(name = "orgRestClient")
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }

    @Primary
    @Bean
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }
}
```

El `OrganizationRestClient` solicita explícitamente el builder *load-balanced* mediante `@Qualifier`:

```java

@Service
public class OrganizationRestClient {

    private final RestClient restClient;

    public OrganizationRestClient(@Qualifier("orgRestClient") RestClient.Builder builder) {
        this.restClient = builder
                .baseUrl("http://organization-service/api/v1/organizations")
                .build();
    }

    public Organization getOrganization(UUID organizationId) {
        return this.restClient
                .get()
                .uri("/{organizationId}", organizationId)
                .retrieve()
                .body(Organization.class);
    }
}
```

### ¿Por qué funciona esta solución?

Porque `@Primary` resuelve la ambigüedad para **cualquier inyección "ciega"** de `RestClient.Builder` —incluida la
que hace internamente `EurekaClient` al buscar su transporte— dirigiéndola hacia el builder normal, sin *load
balancing*. El builder anotado con `@LoadBalanced` deja de ser candidato "por defecto" y solo se entrega a
quien lo pida explícitamente con `@Qualifier("orgRestClient")`, como hace `OrganizationRestClient`.

```text
               RestClient.Builder
                      │
         ┌────────────┴────────────┐
         │                         │
      @Primary                @LoadBalanced
     (sin qualifier          @Qualifier("orgRestClient")
      → resuelve inyecciones
      implícitas, p. ej. EurekaClient)
         │                         │
         ▼                         ▼
     EurekaClient           OrganizationRestClient
         │                         │
         ▼                         ▼
 Eureka Server              LoadBalancer → Eureka
                                    │
                                    ▼
                           organization-service
```

De esta manera, cada componente recibe el tipo de cliente que corresponde a su responsabilidad: Eureka mantiene
comunicación directa y sin intermediarios con su servidor, y solo las llamadas de negocio pasan por el *load balancer*.

### 📝 Conclusión

En una aplicación con Eureka Client, hay más de un componente haciendo peticiones HTTP: tu propio código de negocio
y el propio cliente de Eureka. A partir de las versiones recientes de Spring Cloud Netflix, ese cliente interno
también puede apoyarse en `RestClient`, y si solo existe un `RestClient.Builder` en el contexto —y está marcado
`@LoadBalanced`— ambos usos terminan compartiendo, sin quererlo, el mismo builder balanceado.

La solución consiste en **separar explícitamente ambos usos**, dejando el builder `@Primary` (sin balanceo) como el
que reciben las inyecciones implícitas —como la de `EurekaClient`— y reservando el builder `@LoadBalanced` para
quien lo solicite de forma explícita mediante `@Qualifier`.

> **Nota:** este comportamiento fue observado con `Spring Boot 4.1.1` y `Spring Cloud 2025.1.3`. Está relacionado
> con el soporte de `RestClient` como transporte HTTP para `EurekaClient`
> ([spring-cloud-netflix#4257](https://github.com/spring-cloud/spring-cloud-netflix/issues/4257)) y con las
> particularidades de usar un `RestClient.Builder` `@LoadBalanced` documentadas por el propio equipo de
> Spring Cloud Commons ([spring-cloud-commons#1339](https://github.com/spring-cloud/spring-cloud-commons/pull/1339)).

### 🧪 Probando con `RestClient`

Como se observa en el resultado de las siguientes 4 peticiones, cada una responde con un puerto distinto, lo cual
confirma que el *load balancing* se está aplicando correctamente sobre las instancias de `organization-service`
al usar `RestClient` (con la separación de builders `@Primary` / `@LoadBalanced` descrita en la sección anterior):

````bash
$ curl -v http://localhost:8080/api/v1/organization/84099719-fbbc-437c-81eb-30cacd7c54cd/licenses/7793fecc-cbda-42c0-8ad0-6b68805f0748/restClient | jq
>
< HTTP/1.1 200
< Content-Type: application/hal+json
< Transfer-Encoding: chunked
< Date: Thu, 17 Sep 2026 22:50:43 GMT
<
{
  "licenseId": "7793fecc-cbda-42c0-8ad0-6b68805f0748",
  "organizationId": "84099719-fbbc-437c-81eb-30cacd7c54cd",
  "description": "Software product 2026",
  "productName": "Impresora",
  "licenseType": "partial",
  "comment": "Soy el archivo licensing-service-dev.yml (dev) - actualizado para ver el @RefreshScope",
  "organizationName": "Casa de la mujer",
  "contactName": "Paul Herrera",
  "contactEmail": "paul@gmail.com",
  "contactPhone": "943857458",
  "port": 63160
}
````

````bash
$ curl -v http://localhost:8080/api/v1/organization/84099719-fbbc-437c-81eb-30cacd7c54cd/licenses/7793fecc-cbda-42c0-8ad0-6b68805f0748/restClient | jq
>
< HTTP/1.1 200
< Content-Type: application/hal+json
< Transfer-Encoding: chunked
< Date: Thu, 17 Sep 2026 22:50:57 GMT
<
{
  "licenseId": "7793fecc-cbda-42c0-8ad0-6b68805f0748",
  "organizationId": "84099719-fbbc-437c-81eb-30cacd7c54cd",
  "description": "Software product 2026",
  "productName": "Impresora",
  "licenseType": "partial",
  "comment": "Soy el archivo licensing-service-dev.yml (dev) - actualizado para ver el @RefreshScope",
  "organizationName": "Casa de la mujer",
  "contactName": "Paul Herrera",
  "contactEmail": "paul@gmail.com",
  "contactPhone": "943857458",
  "port": 63143
}
````

````bash
$  curl -v http://localhost:8080/api/v1/organization/84099719-fbbc-437c-81eb-30cacd7c54cd/licenses/7793fecc-cbda-42c0-8ad0-6b68805f0748/restClient | jq
>
< HTTP/1.1 200
< Content-Type: application/hal+json
< Transfer-Encoding: chunked
< Date: Thu, 17 Sep 2026 22:51:02 GMT
<
{
  "licenseId": "7793fecc-cbda-42c0-8ad0-6b68805f0748",
  "organizationId": "84099719-fbbc-437c-81eb-30cacd7c54cd",
  "description": "Software product 2026",
  "productName": "Impresora",
  "licenseType": "partial",
  "comment": "Soy el archivo licensing-service-dev.yml (dev) - actualizado para ver el @RefreshScope",
  "organizationName": "Casa de la mujer",
  "contactName": "Paul Herrera",
  "contactEmail": "paul@gmail.com",
  "contactPhone": "943857458",
  "port": 57667
}
````

````bash
$ curl -v http://localhost:8080/api/v1/organization/84099719-fbbc-437c-81eb-30cacd7c54cd/licenses/7793fecc-cbda-42c0-8ad0-6b68805f0748/restClient | jq
>
< HTTP/1.1 200
< Content-Type: application/hal+json
< Transfer-Encoding: chunked
< Date: Thu, 17 Sep 2026 22:51:04 GMT
<
{
  "licenseId": "7793fecc-cbda-42c0-8ad0-6b68805f0748",
  "organizationId": "84099719-fbbc-437c-81eb-30cacd7c54cd",
  "description": "Software product 2026",
  "productName": "Impresora",
  "licenseType": "partial",
  "comment": "Soy el archivo licensing-service-dev.yml (dev) - actualizado para ver el @RefreshScope",
  "organizationName": "Casa de la mujer",
  "contactName": "Paul Herrera",
  "contactEmail": "paul@gmail.com",
  "contactPhone": "943857458",
  "port": 57300
}
````

El campo `port` en cada respuesta proviene de la propia instancia de `organization-service` que atendió la
petición, así que ver 4 puertos distintos en 4 llamadas consecutivas es evidencia directa de que
`Spring Cloud LoadBalancer` está rotando entre instancias — en este caso, con el algoritmo `round-robin` por
defecto.

### 🔍 ¿Por qué `DiscoveryClient` no hace balanceo de carga?

En pruebas adicionales confirmamos que `RestClient`, `RestTemplate` (ambos marcados `@LoadBalanced`) y
`@FeignClient` sí aplican *load balancing* de forma transparente. `DiscoveryClient`, en cambio, no.

Esto no es una inconsistencia, sino la consecuencia directa de cómo `Spring Cloud Commons` separa
responsabilidades:

| Abstracción                            | Responsabilidad                                                                                          | ¿Hace balanceo? |
|----------------------------------------|----------------------------------------------------------------------------------------------------------|-----------------|
| `DiscoveryClient`                      | Responder **qué instancias existen** para un `serviceId` (consultando a Eureka, Consul, Zookeeper, etc.) | ❌ No           |
| `LoadBalancerClient` / `@LoadBalanced` | Decidir **cuál instancia usar** de las devueltas por el `DiscoveryClient`                                | ✅ Sí           |

`DiscoveryClient` es una capa de más bajo nivel: es el SPI (Service Provider Interface) que usan por debajo tanto
`RestTemplate`/`RestClient` `@LoadBalanced` como `FeignClient` para obtener el listado de instancias disponibles.
Pero devolver ese listado es todo lo que hace — decidir a cuál de ellas enviar la petición es responsabilidad de
otra capa (`ReactiveLoadBalancer` / `LoadBalancerClient`), que internamente sí aplica una estrategia de selección
(`round-robin` por defecto).

Esto se evidencia claramente en nuestra clase de prueba:

````java

@Slf4j
@RequiredArgsConstructor
@Service
public class OrganizationDiscoveryClient {

    private final DiscoveryClient discoveryClient;

    public Organization getOrganization(UUID organizationId) {
        RestTemplate restTemplate = new RestTemplate();
        List<ServiceInstance> instances = this.discoveryClient.getInstances("organization-service");
        log.info("Instancias recuperadas del organization-service: {}", instances);

        if (instances.isEmpty()) {
            log.warn("No se encontraron instancias del servicio organization-service");
            return null;
        }

        String serviceUri = "%s/api/v1/organizations/{organizationId}"
                .formatted(instances.getFirst().getUri().toString());

        ResponseEntity<Organization> exchange = restTemplate.exchange(
                serviceUri,
                HttpMethod.GET,
                null,
                Organization.class,
                Collections.singletonMap("organizationId", organizationId)
        );
        return exchange.getBody();
    }
}
````

Al usar `instances.getFirst()`, siempre se golpea la primera instancia de la lista devuelta por Eureka. Si
quisiéramos repartir la carga usando `DiscoveryClient` directamente, tendríamos que implementar nosotros mismos la
estrategia de selección (`round-robin`, `aleatoria`, etc.) — exactamente lo que `LoadBalancerClient` ya resuelve por
detrás cuando usamos `@LoadBalanced` o `@FeignClient`.

### 📝 Conclusión

- `RestClient` `@LoadBalanced`, `RestTemplate` `@LoadBalanced` y `@FeignClient` aplican balanceo de carga de forma
  transparente entre las instancias registradas de `organization-service`.
- `DiscoveryClient` es una abstracción de más bajo nivel: descubre instancias, pero no las balancea. Esa
  separación es intencional en el diseño de Spring Cloud Commons — permite desacoplar "quién existe" de "a quién
  le toca atender esta petición".
- La clase `OrganizationDiscoveryClient` se implementó con fines didácticos, para evidenciar que, por debajo de
  `RestClient`/`RestTemplate`/`FeignClient` balanceados, existe esta misma interfaz `DiscoveryClient` haciendo el
  trabajo de service discovery — y que el balanceo que "sentimos" al usar esos clientes en realidad ocurre en
  una capa adicional que se construye sobre `DiscoveryClient`, no dentro de él.

## ⚠️ Incluir mensajes en las respuestas de error en Spring Boot 4.x

En `Spring Boot 3.x`, utilizábamos la siguiente configuración para incluir el mensaje de la excepción en la respuesta
de error cuando no teníamos un manejador de errores personalizado:

````yml
server:
  error:
    include-message: always
````

A partir de `Spring Boot 4.0`, esta configuración cambió de ubicación y ahora debe utilizarse `spring.web.error`:

````yml
spring:
  web:
    error:
      include-message: always
````

Esta configuración resulta especialmente útil durante el `desarrollo`, ya que permite visualizar el mensaje asociado
a la excepción en la respuesta HTTP. En producción, normalmente no se recomienda habilitarla para evitar exponer
información interna de la aplicación.

## 🔌 Configuración del servicio de licencias para usar Spring Cloud y Resilience4j

Agregamos la siguiente dependencia en el `pom.xml` de `licensing-service` para poder utilizar **Spring Cloud
CircuitBreaker con Resilience4j**:

```xml

<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-circuitbreaker-resilience4j</artifactId>
</dependency>
```

Esta dependencia integra distintos patrones de resiliencia, como `CircuitBreaker`, `Retry`, `TimeLimiter`, entre otros,
y proporciona la integración de estos patrones con `Spring Cloud CircuitBreaker`.

En esta sección nos centraremos específicamente en el patrón **`CircuitBreaker`**, cuyo propósito es evitar que una
operación siga ejecutándose repetidamente cuando se producen fallos. Para ello, utilizaremos la anotación
`@CircuitBreaker` en el método `getLicensesByOrganization(...)`:

````java

@Slf4j
@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class LicenseService {

    /* other variables */
    private final LicenseRepository licenseRepository;

    @CircuitBreaker(name = "licenseService")
    public List<License> getLicensesByOrganization(UUID organizationId, String action) throws TimeoutException {
        switch (action) {
            case "exception" -> this.timeoutException();
            case "sleep" -> this.sleep();
            case "random" -> this.randomlyRunLong();
        }
        return this.licenseRepository.findByOrganizationId(organizationId);
    }
    /* other codes */
}
````

La anotación `@CircuitBreaker(name = "licenseService")` indica que este método estará protegido por un `CircuitBreaker`
identificado como `licenseService`. El nombre es importante porque posteriormente podremos asociar una configuración
específica a ese `CircuitBreaker` (eso lo veremos más adelante):

```yaml
resilience4j:
  circuitbreaker:
    instances:
      licenseService:
```

> 💡 **Nota: las anotaciones de Resilience4j dependen de AspectJ**
>
> `@CircuitBreaker` y las demás anotaciones de `Resilience4j` las ejecutan *aspectos* que solo se activan si
> `aspectjweaver` está en el classpath. Si falta, la aplicación compila y arranca, pero **las anotaciones no tienen
> efecto**.
>
> En este proyecto funciona sin declararlo porque llega **de forma transitiva**:
>
> ```text
> spring-boot-starter-data-jpa → spring-boot-data-jpa → spring-aspects → aspectjweaver
> ```
>
> (`spring-aop` llega por `spring-boot-starter-security`, pero por sí solo no es suficiente.)
>
> Esto es frágil: si más adelante se quita o se reemplaza `spring-boot-starter-data-jpa`, las anotaciones dejarían de
> aplicarse sin ningún error. Por eso conviene declararlo de forma explícita:
>
> ```xml
> <dependency>
>     <groupId>org.springframework.boot</groupId>
>     <artifactId>spring-boot-starter-aspectj</artifactId>
> </dependency>
> ```
>
> Para ver por dónde llega hoy:  
> `mvn dependency:tree -Dincludes=org.aspectj,org.springframework:spring-aop`

## 🧪 Probando el CircuitBreaker con la configuración predeterminada

Antes de realizar una configuración personalizada, podemos probar el comportamiento del `CircuitBreaker` utilizando sus
valores predeterminados. Para esta prueba utilizaremos diferentes cantidades de peticiones para observar cuándo el
circuito pasa del estado `CLOSED` al estado `OPEN`.

Como referencia, estamos siguiendo los criterios de prueba utilizados en:
[Spring Microservices in Action - Probando Resilience con criterios por defecto.](https://github.com/magadiflo/spring-microservices-in-action-2021/blob/main/07.resiliency-patterns.md#probando-resilience-con-criterios-por-defecto)

### 📊 Sobre la base de 100 requests

#### 1️⃣ 60 requests fallidas

Primero realizamos **60 requests** utilizando `action=exception`, esto provoca que el método lance una excepción:

````bash
$ curl -v -G --data "action=exception" http://localhost:8080/api/v1/organization/84099719-fbbc-437c-81eb-30cacd7c54cd/licenses | jq
>
< HTTP/1.1 500
< Content-Type: application/json
< Transfer-Encoding: chunked
< Date: Thu, 24 Sep 2026 18:37:14 GMT
< Connection: close
<
{
  "timestamp": "2026-09-24T18:37:14.600Z",
  "status": 500,
  "error": "Internal Server Error",
  "message": "No message available",
  "path": "/api/v1/organization/84099719-fbbc-437c-81eb-30cacd7c54cd/licenses"
}
````

Estas peticiones fallidas son registradas por el `CircuitBreaker`.

#### 2️⃣ 40 requests exitosas

A continuación realizamos **40 requests exitosas** utilizando `action=success`:

````bash
$ curl -v -G --data "action=success" http://localhost:8080/api/v1/organization/84099719-fbbc-437c-81eb-30cacd7c54cd/licenses | jq
>
< HTTP/1.1 200
< Content-Type: application/json
< Transfer-Encoding: chunked
< Date: Thu, 24 Sep 2026 18:38:28 GMT
<
[
  {
    "licenseId": "7793fecc-cbda-42c0-8ad0-6b68805f0748",
    "organizationId": "84099719-fbbc-437c-81eb-30cacd7c54cd",
    "description": "Software product 2026",
    "productName": "Impresora",
    "licenseType": "partial",
    "comment": "Soy el archivo licensing-service-dev.yml (dev) - actualizado para ver el @RefreshScope",
    "organizationName": null,
    "contactName": null,
    "contactEmail": null,
    "contactPhone": null,
    "port": null,
    "links": []
  },
  {...}
]
````

Hasta este momento tenemos:

```text
60 requests fallidas
40 requests exitosas
--------------------
100 requests totales
```

Por lo tanto, dentro de esa ventana tenemos:

```text
60 / 100 = 60% de fallos
```

Si el `CircuitBreaker` utiliza el criterio predeterminado de un **50 % de tasa de fallos**, el porcentaje obtenido
supera dicho umbral. Sin embargo, el cambio de estado no necesariamente ocurre exactamente en la petición número 100.
El `CircuitBreaker` evalúa la ventana cuando se cumplen las condiciones mínimas necesarias para realizar el cálculo.

#### 3️⃣ Request N.º 101: el circuito permanece abierto

Realizamos una nueva petición utilizando nuevamente `action=success`. El mensaje de error es diferente:

````bash
$ curl -v -G --data "action=success" http://localhost:8080/api/v1/organization/84099719-fbbc-437c-81eb-30cacd7c54cd/licenses | jq
>
< HTTP/1.1 500
< Content-Type: application/json
< Transfer-Encoding: chunked
< Date: Thu, 24 Sep 2026 18:39:13 GMT
< Connection: close
<
{
  "timestamp": "2026-09-24T18:39:13.297Z",
  "status": 500,
  "error": "Internal Server Error",
  "message": "CircuitBreaker 'licenseService' is OPEN and does not permit further calls",
  "path": "/api/v1/organization/84099719-fbbc-437c-81eb-30cacd7c54cd/licenses"
}
````

💡 **Esto es precisamente lo que buscamos demostrar.**

El `CircuitBreaker` ha detectado una tasa de fallos superior al umbral configurado y ha cambiado su estado:

```text
CLOSED → OPEN
```

Cuando el circuito está en `OPEN`, las nuevas llamadas son rechazadas **antes de ejecutar la operación protegida**.
Esto evita continuar invocando un recurso que está presentando fallos y permite proteger al sistema frente a una cascada
de errores.

### 📊 Segunda prueba: 10 llamadas de prueba

Ahora realizaremos otra prueba utilizando la configuración por defecto de Resilience4j. Cuando el circuito pasa del
estado `OPEN` al estado `HALF_OPEN`, se permiten automáticamente 10 llamadas de prueba para evaluar si el servicio
se ha recuperado. Este valor viene configurado por defecto, sin necesidad de establecerlo manualmente.

#### 1️⃣ 8 requests fallidas

Realizamos **8 requests** utilizando `action=exception`:

````bash
$ curl -v -G --data "action=exception" http://localhost:8080/api/v1/organization/84099719-fbbc-437c-81eb-30cacd7c54cd/licenses | jq
>
< HTTP/1.1 500
< Content-Type: application/json
< Transfer-Encoding: chunked
< Date: Thu, 24 Sep 2026 18:40:33 GMT
< Connection: close
<
{
  "timestamp": "2026-09-24T18:40:33.820Z",
  "status": 500,
  "error": "Internal Server Error",
  "message": "No message available",
  "path": "/api/v1/organization/84099719-fbbc-437c-81eb-30cacd7c54cd/licenses"
}
````

#### 2️⃣ 2 requests exitosas

Después realizamos **2 requests exitosas**:

````bash
$ curl -v -G --data "action=success" http://localhost:8080/api/v1/organization/84099719-fbbc-437c-81eb-30cacd7c54cd/licenses | jq
>
< HTTP/1.1 200
< Content-Type: application/json
< Transfer-Encoding: chunked
< Date: Thu, 24 Sep 2026 18:41:01 GMT
<
[
  {
    "licenseId": "7793fecc-cbda-42c0-8ad0-6b68805f0748",
    "organizationId": "84099719-fbbc-437c-81eb-30cacd7c54cd",
    "description": "Software product 2026",
    "productName": "Impresora",
    "licenseType": "partial",
    "comment": "Soy el archivo licensing-service-dev.yml (dev) - actualizado para ver el @RefreshScope",
    "organizationName": null,
    "contactName": null,
    "contactEmail": null,
    "contactPhone": null,
    "port": null,
    "links": []
  },
  {...}
]
````

Por lo tanto:

```text
8 requests fallidas
2 requests exitosas
-------------------
10 requests totales
```

La tasa de fallos es:

```text
8 / 10 = 80%
```

Si el umbral de fallos es del `50 %`, entonces:

```text
80% > 50%
```

Por lo tanto, el `CircuitBreaker` alcanza nuevamente las condiciones necesarias para pasar a:

```text
CLOSED → OPEN
```

#### 3️⃣ Request adicional: el circuito rechaza la llamada

Realizamos una nueva petición con `action=success` y vemos que la petición no llega a ejecutar la operación protegida:

````bash
$ curl -v -G --data "action=success" http://localhost:8080/api/v1/organization/84099719-fbbc-437c-81eb-30cacd7c54cd/licenses | jq
>
< HTTP/1.1 500
< Content-Type: application/json
< Transfer-Encoding: chunked
< Date: Thu, 24 Sep 2026 18:41:44 GMT
< Connection: close
<
{
  "timestamp": "2026-09-24T18:41:44.411Z",
  "status": 500,
  "error": "Internal Server Error",
  "message": "CircuitBreaker 'licenseService' is OPEN and does not permit further calls",
  "path": "/api/v1/organization/84099719-fbbc-437c-81eb-30cacd7c54cd/licenses"
}
````

Esto demuestra una característica fundamental del patrón:

> 🚨 Cuando el circuito está `OPEN`, las nuevas llamadas son rechazadas independientemente de que la siguiente ejecución
> pudiera ser exitosa.

El objetivo del circuito abierto no es determinar si **la siguiente llamada individual** tendrá éxito, sino impedir
temporalmente nuevas llamadas mientras el sistema considera que el recurso protegido está fallando.

## ⚙️ Personalizando el CircuitBreaker

Hasta este momento hemos trabajado con la configuración predeterminada. Ahora vamos a personalizar el comportamiento de
nuestros `CircuitBreaker`.

Agregamos la siguiente configuración en el `application.yml` de `licensing-service`.

Esta configuración es la misma configuración que utilizábamos en el proyecto basado en Spring Boot 3:
[(spring-microservices-in-action-2021 / Personalizando el Circuit Breaker).](https://github.com/magadiflo/spring-microservices-in-action-2021/blob/main/07.resiliency-patterns.md#personalizando-el-circuit-breaker)
Así que en esta versión de Spring Boot 4 también la utilizaremos:

````yml
management:
  endpoints:
    web:
      exposure:
        include: '*'
  endpoint:
    health:
      show-details: always
  health:
    circuitbreakers:
      enabled: true

resilience4j:
  circuitbreaker:
    instances:
      licenseService:
        registerHealthIndicator: true
        slidingWindowSize: 5
        failureRateThreshold: 50
        waitDurationInOpenState: 10s
        permittedNumberOfCallsInHalfOpenState: 3
        recordExceptions:
          - org.springframework.web.client.HttpServerErrorException
          - java.io.IOException
          - java.util.concurrent.TimeoutException
          - org.springframework.web.client.ResourceAccessException
      organizationService:
        registerHealthIndicator: true
        slidingWindowSize: 6
        failureRateThreshold: 60
        waitDurationInOpenState: 20s
        permittedNumberOfCallsInHalfOpenState: 4
````

##### 🧩 ¿Qué estamos configurando?

- `slidingWindowSize`. Define el tamaño de la ventana que utiliza el `CircuitBreaker` para calcular las estadísticas de
  las llamadas. Por ejemplo, `slidingWindowSize: 5` significa que el `CircuitBreaker` utiliza una ventana de **5
  llamadas** para calcular la tasa de fallos.
- `failureRateThreshold`. Define el porcentaje de fallos necesario para que el circuito pase a `OPEN`. Por ejemplo,
  `failureRateThreshold: 50` significa que, cuando se cumplen las condiciones necesarias para evaluar la ventana y la
  tasa de fallos alcanza o supera el **50 %**, el circuito puede abrirse.
- `waitDurationInOpenState`. Define cuánto tiempo permanecerá el circuito en `OPEN` antes de permitir que se realicen
  llamadas de prueba. Por ejemplo, `waitDurationInOpenState: 10s` significa que el circuito permanecerá abierto durante
  **10 segundos** antes de poder avanzar hacia `HALF_OPEN`.
- `permittedNumberOfCallsInHalfOpenState`. Define cuántas llamadas de prueba se permiten mientras el circuito se
  encuentra en `HALF_OPEN`. Por ejemplo, `permittedNumberOfCallsInHalfOpenState: 3` permite realizar hasta **3 llamadas
  de prueba** para determinar si el recurso se ha recuperado. Si las llamadas tienen un resultado satisfactorio, el
  circuito puede regresar a `HALF_OPEN → CLOSED`. Si continúan produciéndose fallos, puede regresar a
  `HALF_OPEN → OPEN`.
- `recordExceptions`. Define qué tipos de excepciones serán consideradas como fallos por el `CircuitBreaker`. Por lo
  tanto, no cualquier excepción necesariamente tendrá el mismo tratamiento estadístico: aquí estamos especificando las
  excepciones que deben registrarse como fallos.

### 🩺 Visualizando el estado mediante Actuator

Además de configurar el `CircuitBreaker`, queremos poder observar su estado mediante **Spring Boot Actuator**.
Para ello, como vimos en la configuración anterior habilitamos:

````yml
management:
  endpoints:
    web:
      exposure:
        include: '*'
  endpoint:
    health:
      show-details: always
  health:
    circuitbreakers:
      enabled: true
````

Y es importante que en cada `CircuitBreaker` indiquemos `registerHealthIndicator: true`. Esto permite registrar un
**Health Indicator** asociado al `CircuitBreaker`. La idea es que el estado del circuito pueda formar parte del estado
general de salud de la aplicación.

## ⚠️ Problema de compatibilidad de Resilience4j con Spring Boot 4.1.1

Después de realizar la configuración anterior, consultamos a la url `actuator/health`. Sin embargo, en nuestro proyecto
actual basado en **Spring Boot 4.1.1**, no aparece el componente `"circuitBreakers"`. Por el contrario, la respuesta
contiene otros componentes de salud:

````bash
$ curl -v http://localhost:8080/actuator/health | jq
>
< HTTP/1.1 200
< Content-Type: application/vnd.spring-boot.actuator.v3+json
< Transfer-Encoding: chunked
< Date: Thu, 24 Sep 2026 18:49:21 GMT
<
{
  "components": {
    "clientConfigServer": {
      "details": {
        "propertySources": [
          "configserver:classpath:/config/licensing-service-dev.yml",
          "configserver:classpath:/config/licensing-service.yml",
          "configClient"
        ]
      },
      "status": "UP"
    },
    "db": {
      "details": {
        "database": "PostgreSQL",
        "validationQuery": "isValid()"
      },
      "status": "UP"
    },
    "discoveryComposite": {
      "components": {
        "discoveryClient": {
          "details": {
            "services": [
              "licensing-service"
            ]
          },
          "status": "UP"
        },
        "eureka": {
          "details": {
            "applications": {
              "LICENSING-SERVICE": 1
            }
          },
          "description": "Eureka discovery client has not yet successfully connected to a Eureka server",
          "status": "UP"
        }
      },
      "status": "UP"
    },
    "diskSpace": {
      "details": {
        "total": 240054693888,
        "free": 239585386496,
        "threshold": 10485760,
        "path": "M:\\microservices-spring-boot-4\\.",
        "exists": true
      },
      "status": "UP"
    },
    "livenessState": {
      "status": "UP"
    },
    "ping": {
      "status": "UP"
    },
    "readinessState": {
      "status": "UP"
    },
    "refreshScope": {
      "status": "UP"
    },
    "ssl": {
      "details": {
        "expiringChains": [],
        "invalidChains": [],
        "validChains": []
      },
      "status": "UP"
    }
  },
  "groups": [
    "liveness",
    "readiness"
  ],
  "status": "UP"
}
````

Esto resulta llamativo porque en nuestro proyecto anterior basado en **Spring Boot 3.2.5**, el endpoint
`/actuator/health` sí mostraba:

```bash
"circuitBreakers": {
  "status": "UP",
  "details": {
    "organizationService": {
      "..."
    },
    "licenseService": {
      "..."
    }
  }
}
```

Por lo tanto, debemos investigar qué está ocurriendo con la integración de `Resilience4j` en nuestro proyecto basado en
`Spring Boot 4`.

### 🔎 El endpoint específico de CircuitBreaker sí funciona

Antes de modificar nada, podemos consultar `actuator/circuitbreakers`. En este caso sí obtenemos información:

````bash
$ curl -v http://localhost:8080/actuator/circuitbreakers | jq
>
< HTTP/1.1 200
< Content-Type: application/vnd.spring-boot.actuator.v3+json
< Content-Length: 496
< Date: Thu, 24 Sep 2026 18:50:07 GMT
<
{
  "circuitBreakers": {
    "licenseService": {
      "bufferedCalls": 0,
      "failedCalls": 0,
      "failureRate": "-1.0%",
      "failureRateThreshold": "50.0%",
      "notPermittedCalls": 0,
      "slowCallRate": "-1.0%",
      "slowCallRateThreshold": "100.0%",
      "slowCalls": 0,
      "slowFailedCalls": 0,
      "state": "CLOSED"
    },
    "organizationService": {
      "bufferedCalls": 0,
      "failedCalls": 0,
      "failureRate": "-1.0%",
      "failureRateThreshold": "60.0%",
      "notPermittedCalls": 0,
      "slowCallRate": "-1.0%",
      "slowCallRateThreshold": "100.0%",
      "slowCalls": 0,
      "slowFailedCalls": 0,
      "state": "CLOSED"
    }
  }
}
````

Por lo tanto, esto nos permite hacer una distinción importante:

- `/actuator/circuitbreakers` funciona correctamente.
- Los `CircuitBreaker` existen y están registrados.
- La configuración personalizada está siendo aplicada.
- El problema está específicamente relacionado con la integración del **Health Indicator de Resilience4j con
  `/actuator/health`**.

### 🩺 ¿Por qué nos interesa `/actuator/health` si ya existe `/actuator/circuitbreakers`?

Podríamos pensar que `/actuator/circuitbreakers` es suficiente, ya que proporciona información específica sobre
nuestros circuitos. Sin embargo, ambos endpoints tienen responsabilidades diferentes.

### `/actuator/circuitbreakers`

Es un endpoint especializado que proporciona información específica de los `CircuitBreaker`, como:

```text
failureRate
failureRateThreshold
bufferedCalls
failedCalls
notPermittedCalls
state
```

Es especialmente útil cuando queremos **inspeccionar detalladamente el comportamiento de los circuitos**.

### `/actuator/health`

Por otro lado, `/actuator/health` representa la **salud general de la aplicación** y agrupa diferentes indicadores:

```text
Database
Config Server
Eureka
Disk Space
Circuit Breakers
...
```

Esto es especialmente útil para herramientas de monitorización, plataformas de despliegue y mecanismos de **health
checking**, ya que permite consultar desde un único endpoint el estado general de los componentes relevantes de la
aplicación.

Por eso queremos que los `CircuitBreaker` estén correctamente integrados en `/actuator/health`.

> 💡 **Importante:** `/actuator/health` no está pensado para mostrar la configuración YAML completa del `CircuitBreaker`.
> Lo que esperamos encontrar allí es su **Health Indicator**, es decir, su estado y la información de salud asociada.

## 🛠️ Solución de compatibilidad de Resilience4j con Spring Boot 4.1.1

Para descubrir qué está ocurriendo, podemos inspeccionar el árbol de dependencias de `Resilience4j`:

````bash
M:\microservices-spring-boot-4\projects\licensing-service (main)
$ mvn dependency:tree -Dincludes=io.github.resilience4j
[INFO] Scanning for projects...
[INFO]
[INFO] ------------------< dev.magadiflo:licensing-service >-------------------
[INFO] Building licensing-service 0.0.1-SNAPSHOT
[INFO]   from pom.xml
[INFO] --------------------------------[ jar ]---------------------------------
[INFO]
[INFO] --- dependency:3.10.0:tree (default-cli) @ licensing-service ---
[INFO] dev.magadiflo:licensing-service:jar:0.0.1-SNAPSHOT
[INFO] \- org.springframework.cloud:spring-cloud-starter-circuitbreaker-resilience4j:jar:5.0.3:compile
[INFO]    +- org.springframework.cloud:spring-cloud-circuitbreaker-resilience4j:jar:5.0.3:compile
[INFO]    |  \- io.github.resilience4j:resilience4j-spring-boot3:jar:2.3.0:compile
[INFO]    |     +- io.github.resilience4j:resilience4j-spring6:jar:2.3.0:compile
[INFO]    |     |  +- io.github.resilience4j:resilience4j-annotations:jar:2.3.0:compile
[INFO]    |     |  +- io.github.resilience4j:resilience4j-consumer:jar:2.3.0:compile
[INFO]    |     |  |  \- io.github.resilience4j:resilience4j-circularbuffer:jar:2.3.0:runtime
[INFO]    |     |  \- io.github.resilience4j:resilience4j-framework-common:jar:2.3.0:compile
[INFO]    |     \- io.github.resilience4j:resilience4j-micrometer:jar:2.3.0:compile
[INFO]    |        +- io.github.resilience4j:resilience4j-retry:jar:2.3.0:compile
[INFO]    |        \- io.github.resilience4j:resilience4j-ratelimiter:jar:2.3.0:compile
[INFO]    +- io.github.resilience4j:resilience4j-circuitbreaker:jar:2.3.0:compile
[INFO]    |  \- io.github.resilience4j:resilience4j-core:jar:2.3.0:compile
[INFO]    \- io.github.resilience4j:resilience4j-timelimiter:jar:2.3.0:compile
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  2.811 s
[INFO] Finished at: 2026-09-24T13:54:08-05:00
[INFO] ------------------------------------------------------------------------
````

Aquí encontramos el dato clave `resilience4j-spring-boot3:2.3.0`:

- Nuestro proyecto usa `Spring Boot 4.1.1`.
- Pero la integración transitiva que estamos recibiendo corresponde a `resilience4j-spring-boot3`.

Por lo tanto, necesitamos utilizar la integración específica para `Spring Boot 4`.

### 🔄 Sustituyendo `resilience4j-spring-boot3` por `resilience4j-spring-boot4`

La solución consiste en excluir la integración de `Spring Boot 3` que llega transitivamente desde
`Spring Cloud CircuitBreaker` y agregar explícitamente la integración correspondiente a `Spring Boot 4`.

Nuestro `pom.xml` queda de la siguiente manera:

````xml

<dependencies>
    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-circuitbreaker-resilience4j</artifactId>
        <exclusions>
            <exclusion>
                <groupId>io.github.resilience4j</groupId>
                <artifactId>resilience4j-spring-boot3</artifactId>
            </exclusion>
        </exclusions>
    </dependency>
    <dependency>
        <groupId>io.github.resilience4j</groupId>
        <artifactId>resilience4j-spring-boot4</artifactId>
        <version>2.4.0</version>
    </dependency>
</dependencies>
````

La idea es:

```text
Antes:

Spring Cloud CircuitBreaker
        ↓
resilience4j-spring-boot3
        ↓
Spring Boot 4
        ❌
```

Ahora:

```text
Spring Cloud CircuitBreaker
        ↓
(excluimos spring-boot3)
        ↓
resilience4j-spring-boot4
        ↓
Spring Boot 4
        ✅
```

La versión `2.4.0` de Resilience4j introdujo precisamente el soporte para **Spring Boot 4 / Spring Cloud 5**.

> 📝 **Nota: alinear las versiones de Resilience4j con el BOM (no aplicado en este proyecto)**
>
> En el árbol de dependencias de este proyecto, `resilience4j-spring-boot4` está en `2.4.0`, pero los demás módulos de
> Resilience4j (`resilience4j-spring6`, `resilience4j-micrometer`, `resilience4j-circuitbreaker`,
> `resilience4j-core`, entre otros) siguen en `2.3.0`:
>
> ```text
> +- io.github.resilience4j:resilience4j-spring-boot4:jar:2.4.0:compile
> |  +- io.github.resilience4j:resilience4j-spring6:jar:2.3.0:compile
> |  \- io.github.resilience4j:resilience4j-micrometer:jar:2.3.0:compile
> ```
>
> Esto ocurre porque `Spring Cloud CircuitBreaker 5.0.3` fija sus módulos de Resilience4j en `2.3.0`. La aplicación
> funcionó así, pero mezclar versiones de una misma librería puede provocar errores difíciles de detectar.
>
> La forma de alinearlas es importar `resilience4j-bom` en el `dependencyManagement` del `pom.xml`, **antes** de
> `spring-cloud-dependencies`:
>
> ```xml
> <dependencyManagement>
>     <dependencies>
>         <!-- Se declara primero para que sus versiones tengan prioridad -->
>         <dependency>
>             <groupId>io.github.resilience4j</groupId>
>             <artifactId>resilience4j-bom</artifactId>
>             <version>2.4.0</version>
>             <type>pom</type>
>             <scope>import</scope>
>         </dependency>
>         <dependency>
>             <groupId>org.springframework.cloud</groupId>
>             <artifactId>spring-cloud-dependencies</artifactId>
>             <version>${spring-cloud.version}</version>
>             <type>pom</type>
>             <scope>import</scope>
>         </dependency>
>     </dependencies>
> </dependencyManagement>
> ```
>
> - `dependencyManagement` **no agrega librerías**: solo define qué versión usar si una librería aparece, incluso
>   cuando llega de forma transitiva. Por eso el BOM puede llevar todos los módulos a `2.4.0`.
> - **El orden importa:** si dos BOM importados gestionan la misma librería, Maven usa la versión del que se declaró
>   primero.
> - `resilience4j-spring-boot4` **mantiene su `<version>` explícita** en `<dependencies>`, porque el BOM `2.4.0` no
>   lo incluye.
> - Al actualizar, hay que cambiar juntas la versión del BOM y la de `resilience4j-spring-boot4`.
>
> En el proyecto WebFlux
> [spring-webflux-patterns-resilience](https://github.com/magadiflo/spring-webflux-patterns-resilience/blob/main/09.reactive-resilience-circuit-breaker-pattern.md#resilience4j---configuraci%C3%B3n)
> sí se aplicó este ajuste, y todos los módulos pasaron a `2.4.0`.

### ✅ Verificando la solución

Después de realizar el cambio, volvemos a consultar:

````bash
$ curl -v http://localhost:8080/actuator/health | jq
>
< HTTP/1.1 200
< Content-Type: application/vnd.spring-boot.actuator.v3+json
< Transfer-Encoding: chunked
< Date: Thu, 24 Sep 2026 18:58:03 GMT
<
{
  "components": {
    "circuitBreakers": {
      "details": {
        "organizationService": {
          "details": {
            "failureRate": "-1.0%",
            "failureRateThreshold": "60.0%",
            "slowCallRate": "-1.0%",
            "slowCallRateThreshold": "100.0%",
            "bufferedCalls": 0,
            "slowCalls": 0,
            "slowFailedCalls": 0,
            "failedCalls": 0,
            "notPermittedCalls": 0,
            "state": "CLOSED"
          },
          "status": "UP"
        },
        "licenseService": {
          "details": {
            "failureRate": "-1.0%",
            "failureRateThreshold": "50.0%",
            "slowCallRate": "-1.0%",
            "slowCallRateThreshold": "100.0%",
            "bufferedCalls": 0,
            "slowCalls": 0,
            "slowFailedCalls": 0,
            "failedCalls": 0,
            "notPermittedCalls": 0,
            "state": "CLOSED"
          },
          "status": "UP"
        }
      },
      "status": "UP"
    },
    "clientConfigServer": {
      "details": {
        "propertySources": [
          "configserver:classpath:/config/licensing-service-dev.yml",
          "configserver:classpath:/config/licensing-service.yml",
          "configClient"
        ]
      },
      "status": "UP"
    },
    "db": {
      "details": {
        "database": "PostgreSQL",
        "validationQuery": "isValid()"
      },
      "status": "UP"
    },
    "discoveryComposite": {
      "components": {
        "discoveryClient": {
          "details": {
            "services": [
              "licensing-service"
            ]
          },
          "status": "UP"
        },
        "eureka": {
          "details": {
            "applications": {
              "LICENSING-SERVICE": 1
            }
          },
          "description": "Remote status from Eureka server",
          "status": "UP"
        }
      },
      "status": "UP"
    },
    "diskSpace": {
      "details": {
        "total": 240054693888,
        "free": 239585374208,
        "threshold": 10485760,
        "path": "M:\\microservices-spring-boot-4\\.",
        "exists": true
      },
      "status": "UP"
    },
    "livenessState": {
      "status": "UP"
    },
    "ping": {
      "status": "UP"
    },
    "readinessState": {
      "status": "UP"
    },
    "refreshScope": {
      "status": "UP"
    },
    "ssl": {
      "details": {
        "expiringChains": [],
        "invalidChains": [],
        "validChains": []
      },
      "status": "UP"
    }
  },
  "groups": [
    "liveness",
    "readiness"
  ],
  "status": "UP"
}
````

🎉 Ahora los `CircuitBreaker` forman parte del estado de salud de la aplicación.

Podemos comprobar que nuestras configuraciones están siendo utilizadas:

```text
licenseService
    failureRateThreshold = 50%
    state = CLOSED

organizationService
    failureRateThreshold = 60%
    state = CLOSED
```

### 🔍 Verificando nuevamente `/actuator/circuitbreakers`

La modificación no elimina ni reemplaza el endpoint específico de `CircuitBreaker`. Podemos seguir consultándolo:

````bash
$ curl -v http://localhost:8080/actuator/circuitbreakers | jq
>
< HTTP/1.1 200
< Content-Type: application/vnd.spring-boot.actuator.v3+json
< Content-Length: 496
< Date: Thu, 24 Sep 2026 18:59:06 GMT
<
{
  "circuitBreakers": {
    "licenseService": {
      "bufferedCalls": 0,
      "failedCalls": 0,
      "failureRate": "-1.0%",
      "failureRateThreshold": "50.0%",
      "notPermittedCalls": 0,
      "slowCallRate": "-1.0%",
      "slowCallRateThreshold": "100.0%",
      "slowCalls": 0,
      "slowFailedCalls": 0,
      "state": "CLOSED"
    },
    "organizationService": {
      "bufferedCalls": 0,
      "failedCalls": 0,
      "failureRate": "-1.0%",
      "failureRateThreshold": "60.0%",
      "notPermittedCalls": 0,
      "slowCallRate": "-1.0%",
      "slowCallRateThreshold": "100.0%",
      "slowCalls": 0,
      "slowFailedCalls": 0,
      "state": "CLOSED"
    }
  }
}
````

Por lo tanto, ahora tenemos disponibles **ambas formas de consultar el estado**:

```text
/actuator/health
        ↓
Estado general de la aplicación
        +
Estado de los CircuitBreaker
```

```text
/actuator/circuitbreakers
        ↓
Información específica de los CircuitBreaker
```

## ⚙️ Configurar rutas en Spring Cloud Gateway (Spring Boot 4.1.1)

Spring Cloud Gateway actúa como un **proxy inverso** que recibe las solicitudes de los clientes y las reenvía al
servicio de destino. Para ello, debe determinar cómo asignar cada solicitud entrante a una ruta y, posteriormente, al
servicio correspondiente.

Spring Cloud Gateway dispone de varios mecanismos para definir estas rutas.

### 🔎 Mapeo automatizado de rutas mediante descubrimiento de servicios

En este proyecto, las rutas del gateway se definen en el archivo
`config-server/src/main/resources/config/gateway-server.yml`.

Sin embargo, Spring Cloud Gateway también permite **generar rutas automáticamente a partir de los servicios registrados
en el mecanismo de descubrimiento de servicios**, como Eureka.

Para habilitar esta funcionalidad, agregamos las siguientes propiedades al archivo `gateway-server.yml`:

```yml
spring:
  cloud:
    gateway:
      server:
        webflux:
          discovery:
            locator:
              enabled: true
              lower-case-service-id: true
````

> **📌 Nota:** En Spring Boot 4.1.1, utilizando Spring Cloud Gateway 5.x para WebFlux, la configuración se encuentra
> bajo el prefijo `spring.cloud.gateway.server.webflux`. Esto difiere de la configuración utilizada en
> `Spring Boot 3.2.5`.

- `locator.enabled=true`: habilita la generación automática de rutas a partir de los servicios registrados en el
  mecanismo de descubrimiento de servicios.
- `lower-case-service-id=true`: convierte el `serviceId` a minúsculas en los predicados y filtros de las rutas
  generadas. Es útil con Eureka, que registra habitualmente los identificadores de servicio en mayúsculas. Por ejemplo,
  un servicio con el identificador `MYSERVICE` tendrá una ruta accesible mediante `/myservice/**`.

Para consultar las rutas generadas automáticamente por Gateway, debemos habilitar el endpoint de Actuator
correspondiente.

Agregamos la siguiente configuración al archivo `config-server/src/main/resources/config/gateway-server.yml`:

```yml
management:
  endpoints:
    web:
      exposure:
        include: '*'
  endpoint:
    gateway:
      enabled: true
````

- `management.endpoints.web.exposure.include: '*'`: expone todos los endpoints de Actuator a través de HTTP.
- `management.endpoint.gateway.enabled: true`: habilita el endpoint de administración de Spring Cloud Gateway.

> ⚠️ **Nota:** Exponer todos los endpoints de Actuator puede representar un riesgo de seguridad. En entornos
> productivos, es recomendable exponer únicamente los endpoints necesarios y proteger su acceso.

En este punto del proyecto, tenemos los archivos de la siguiente manera:

#### 📄 `application.yml` del `gateway-server`

````yml
spring:
  application:
    name: gateway-server
  web:
    error:
      include-message: always
  config:
    import: optional:configserver:http://localhost:8888
````

#### 📄 `gateway-server.yml`

````yml
server:
  port: 8072

eureka:
  instance:
    prefer-ip-address: true
  client:
    service-url:
      defaultZone: http://localhost:8761/eureka

spring:
  cloud:
    gateway:
      server:
        webflux:
          discovery:
            locator:
              enabled: true
              lower-case-service-id: true

management:
  endpoints:
    web:
      exposure:
        include: '*'
  endpoint:
    gateway:
      enabled: true
````

### 🔍 Visualizar las rutas mapeadas automáticamente por Gateway

Para comprobar las rutas generadas automáticamente, levantamos los microservicios en el siguiente orden:

1. `config-server`
2. `eureka-server`
3. `licensing-service` / `organization-service`
4. `gateway-server`

Una vez que todos los servicios estén levantados y registrados en Eureka, realizamos la siguiente petición al Gateway:

```bash
$ curl -v http://localhost:8072/actuator/gateway/routes | jq
>
< HTTP/1.1 200 OK
< transfer-encoding: chunked
< Content-Type: application/json
<
[
  {
    "predicate": "(RouteDefinitionRouteLocator$$Lambda/0x000000000b8ad488 && Paths: [/licensing-service/**], match trailing slash: true)",
    "metadata": {
      "management.port": "8080"
    },
    "route_id": "ReactiveCompositeDiscoveryClient_LICENSING-SERVICE",
    "filters": [
      "[[RewritePath /licensing-service/?(?<remaining>.*) = '/${remaining}'], order = 1]"
    ],
    "uri": "lb://LICENSING-SERVICE",
    "order": 0
  },
  {
    "predicate": "(RouteDefinitionRouteLocator$$Lambda/0x000000000b8ad488 && Paths: [/gateway-server/**], match trailing slash: true)",
    "metadata": {
      "management.port": "8072"
    },
    "route_id": "ReactiveCompositeDiscoveryClient_GATEWAY-SERVER",
    "filters": [
      "[[RewritePath /gateway-server/?(?<remaining>.*) = '/${remaining}'], order = 1]"
    ],
    "uri": "lb://GATEWAY-SERVER",
    "order": 0
  },
  {
    "predicate": "(RouteDefinitionRouteLocator$$Lambda/0x000000000b8ad488 && Paths: [/organization-service/**], match trailing slash: true)",
    "route_id": "ReactiveCompositeDiscoveryClient_ORGANIZATION-SERVICE",
    "filters": [
      "[[RewritePath /organization-service/?(?<remaining>.*) = '/${remaining}'], order = 1]"
    ],
    "uri": "lb://ORGANIZATION-SERVICE",
    "order": 0
  }
]
````

#### 📝 Interpretación del resultado

- `route_id`: identificador de la ruta generada automáticamente a partir del servicio registrado.
- `predicate`: define el patrón de URL que debe coincidir con la solicitud entrante.
- `filters`: incluye el filtro `RewritePath`, que elimina el prefijo del servicio de la ruta antes de reenviar la
  solicitud.
- `uri`: utiliza el esquema `lb://` para indicar que el destino se resolverá mediante el balanceador de carga,
  utilizando el identificador del servicio registrado.

Por ejemplo, una solicitud dirigida a `/licensing-service/**` se enruta hacia `lb://LICENSING-SERVICE`, eliminando
previamente el prefijo `/licensing-service` de la ruta.

> **💡 Nota:** La ruta `/gateway-server/**` corresponde al propio Gateway, ya que también está registrado en Eureka y el
> descubrimiento automático no lo excluye por defecto.

### 🛠️ Mapeo manual de rutas mediante el descubrimiento de servicios

Además del mapeo automático, Spring Cloud Gateway permite definir las rutas manualmente. Esto lo haremos en el archivo
`gateway-server.yml`.

En este caso, configuramos explícitamente el identificador de cada ruta, el servicio de destino, los predicados y los
filtros que se aplicarán a las solicitudes.

Agregamos la siguiente configuración:

````yml
spring:
  cloud:
    gateway:
      server:
        webflux:
          routes:
            - id: organization-service-route
              uri: lb://organization-service
              predicates:
                - Path=/organization/**
              filters:
                - RewritePath=/organization/(?<path>.*), /$\{path}
            - id: licensing-service-route
              uri: lb://licensing-service
              predicates:
                - Path=/license/**
              filters:
                - RewritePath=/license/(?<path>.*), /$\{path}
````

📌 **Descripción de la configuración:**

- `id`: identificador único de la ruta.
- `uri`: dirección del servicio de destino. El esquema `lb://` indica que el servicio se resolverá mediante el
  balanceador de carga, utilizando su identificador en Eureka.
- `predicates`: define las condiciones que debe cumplir una solicitud para que se aplique la ruta. En este caso, se
  utiliza el predicado `Path`.
- `filters`: permite modificar la solicitud antes de reenviarla al servicio de destino. El filtro `RewritePath` elimina
  el prefijo de la ruta entrante.

Por ejemplo, una solicitud dirigida a `/license/api/v1/...` se reescribe como `/api/v1/...` antes de enviarse al
`licensing-service`.

### 🔍 Visualizar las rutas mapeadas manualmente por Gateway

Para comprobar las rutas definidas manualmente en `gateway-server`, basta con levantar los siguientes microservicios:

1. `config-server`
2. `eureka-server`
3. `gateway-server`

Esto es posible porque las definiciones de las rutas están declaradas explícitamente en el archivo `gateway-server.yml`.
Por lo tanto, **no es necesario que los microservicios de destino estén levantados para consultar las rutas
configuradas**.

A diferencia del mapeo automático, donde las rutas se generan a partir de los servicios registrados en Eureka, el mapeo
manual permite que Gateway conozca las rutas desde su configuración.

Sin embargo, para realizar solicitudes a los servicios de destino, sí es necesario que estos estén disponibles y
registrados en Eureka. De lo contrario, el balanceador de carga no podrá encontrar una instancia a la cual reenviar la
solicitud.

Para consultar las rutas configuradas, ejecutamos:

````bash
$ curl -v http://localhost:8072/actuator/gateway/routes | jq
>
< HTTP/1.1 200 OK
< transfer-encoding: chunked
< Content-Type: application/json
<
[
  {
    "predicate": "(RouteDefinitionRouteLocator$$Lambda/0x00000000178957e0 && Paths: [/organization/**], match trailing slash: true)",
    "route_id": "organization-service-route",
    "filters": [
      "[[RewritePath /organization/(?<path>.*) = '/${path}'], order = 1]"
    ],
    "uri": "lb://organization-service",
    "order": 0
  },
  {
    "predicate": "(RouteDefinitionRouteLocator$$Lambda/0x00000000178957e0 && Paths: [/license/**], match trailing slash: true)",
    "route_id": "licensing-service-route",
    "filters": [
      "[[RewritePath /license/(?<path>.*) = '/${path}'], order = 1]"
    ],
    "uri": "lb://licensing-service",
    "order": 0
  }
]
````

### 🧪 Probando el acceso al microservicio de licencias mediante Gateway

A continuación, realizamos una comparación entre una solicitud directa al `licensing-service` y otra que pasa a través
del `gateway-server`.

#### 📍 Llamada directa al `licensing-service`

Realizamos la solicitud directamente al puerto `8080` del microservicio:

````bash
$ curl -v http://localhost:8080/api/v1/organization/84099719-fbbc-437c-81eb-30cacd7c54cd/licenses/7793fecc-cbda-42c0-8ad0-6b68805f0748/restClient | jq
>
< HTTP/1.1 200
< Content-Type: application/hal+json
< Transfer-Encoding: chunked
< Date: Tue, 29 Sep 2026 17:21:19 GMT
<
{
  "licenseId": "7793fecc-cbda-42c0-8ad0-6b68805f0748",
  "organizationId": "84099719-fbbc-437c-81eb-30cacd7c54cd",
  "description": "Software product 2026",
  "productName": "Impresora",
  "licenseType": "partial",
  "comment": "Soy el archivo licensing-service-dev.yml (dev) - actualizado para ver el @RefreshScope",
  "organizationName": "Casa de la mujer",
  "contactName": "Paul Herrera",
  "contactEmail": "paul@gmail.com",
  "contactPhone": "943857458",
  "port": 62251
}
````

#### 🌐 Llamada al `licensing-service` a través del `gateway-server`

Ahora realizamos la misma solicitud a través del Gateway, utilizando el prefijo `/license` definido en la ruta:

````bash
$ curl -v http://localhost:8072/license/api/v1/organization/84099719-fbbc-437c-81eb-30cacd7c54cd/licenses/7793fecc-cbda-42c0-8ad0-6b68805f0748/restClient | jq
>
< HTTP/1.1 200 OK
< transfer-encoding: chunked
< Content-Type: application/hal+json
< Date: Tue, 29 Sep 2026 17:23:48 GMT
<
{
  "licenseId": "7793fecc-cbda-42c0-8ad0-6b68805f0748",
  "organizationId": "84099719-fbbc-437c-81eb-30cacd7c54cd",
  "description": "Software product 2026",
  "productName": "Impresora",
  "licenseType": "partial",
  "comment": "Soy el archivo licensing-service-dev.yml (dev) - actualizado para ver el @RefreshScope",
  "organizationName": "Casa de la mujer",
  "contactName": "Paul Herrera",
  "contactEmail": "paul@gmail.com",
  "contactPhone": "943857458",
  "port": 62251
}
````

💡 **Conclusión:** ambas solicitudes llegan al mismo microservicio y devuelven la misma información. La diferencia es
que, en la segunda solicitud, Gateway recibe la petición, aplica la ruta `licensing-service-route`, elimina el prefijo
`/license` mediante `RewritePath` y reenvía la solicitud al servicio registrado en Eureka.

