[![Build](https://github.com/lareferencia/lareferencia-oai-pmh/actions/workflows/maven-build-master.yml/badge.svg)](https://github.com/lareferencia/lareferencia-oai-pmh/actions/workflows/maven-build-master.yml)

# LA Referencia OAI-PMH Provider

Standalone OAI-PMH provider backed by the LA Referencia Solr `oai` core.

The Maven artifact is `org.lareferencia:lareferencia-oai-pmh`. Its version is
inherited from `org.lareferencia:lareferencia-parent`, which inherits Spring Boot.
The provider remains independently deployable and shares the platform release
version. Build it inside the platform workspace or install the matching platform
parent POM before building the repository separately.

## Runtime baseline

- Java 17
- Spring Boot 3.5
- XOAI 3.4
- SolrJ 9.5, aligned with LA Referencia Platform
- Platform Compose runtime: Solr 9.11; provider integration tests: Solr 9.8

The public OAI identifier remains the repository handle. The modernization does
not add an `oai:` prefix or otherwise rewrite existing identifiers.

## Incremental harvesting

Use UTC dates (`2026-08-02`) or UTC seconds (`2026-08-02T10:15:30Z`) with
the same precision for both bounds. An inclusive `until=2026-08-02` includes
the whole day. An explicit `until=2026-08-02T00:00:00Z` includes only the
first second of that day and earlier records. Invalid ranges return `badArgument`.

For the next page, send only the same verb and the URL-encoded
`resumptionToken` returned by the provider. Restart the original request on
`badResumptionToken`. Tokens preserve the selected range and set, but the
underlying Solr results can change while harvesting.

### Transient deletions

`Identify` reports `deletedRecord=transient`. The standard platform indexer
publishes a deleted header for a previously public record withdrawn during
incremental indexing. The header includes its former identifier and sets,
the UTC deletion date and no metadata. Rebuilding or removing a network
clears its deleted headers. Records removed before the upgrade are not
recreated. No Solr or configuration changes are needed.

Active records retain their source dates. A reactivated record or a local
metadata change with an old source date can fall outside a client's incremental
window. Periodically reconcile the local inventory against a complete listing
of active identifiers.

## Build and test

From the platform workspace, build and verify the provider with:

```bash
mvn --batch-mode -pl lareferencia-oai-pmh verify
```

For a separate provider checkout, first install the matching platform parent:

```bash
./mvnw --batch-mode -N -f /path/to/lareferencia-platform/pom.xml install
```

Then use the included Maven wrapper:

```bash
./mvnw --batch-mode clean test
./mvnw --batch-mode clean verify
./mvnw --batch-mode clean package -DskipTests
```

`test` and `build.sh` run the unit suite and do not require Docker. `verify` also
runs the `*IntegrationTest` classes, which start Solr 9.8 with Testcontainers and
therefore require a working Docker engine.

## Configuration

Application defaults are packaged in
`src/main/resources/application.properties`. Spring Boot configuration can be
overridden with environment variables or a local `config/application.properties`
created from the versioned model:

```bash
cp config/application.properties.model config/application.properties
```

The generated file is intentionally ignored by Git so deployment-specific
values remain local.

| Property | Environment variable | Default |
| --- | --- | --- |
| `server.port` | `SERVER_PORT` | `8092` |
| `solr.url` | `SOLR_URL` | `http://localhost:8080/solr/oai` |
| `xoai.config.path` | `XOAI_CONFIG_PATH` | Model, or `config/application.properties` after setup |

Use the standard `JAVA_TOOL_OPTIONS` environment variable when JVM flags are
needed in a container.

Spring Boot settings, repository identity and XOAI paths share the generated
`config/application.properties` file. Its versioned source is
`config/application.properties.model`. Metadata formats and crosswalks remain in
`config/crosswalks/`. `SOLR_URL` and other Spring environment variables override
the corresponding file values. Treat this configuration as part of the provider
compatibility contract when customizing an installation.

## Run the JAR

```bash
SOLR_URL=http://localhost:8983/solr/oai \
  java -jar target/lareferencia-oai-pmh-5.0.0-rc4.jar
```

The OAI endpoint is `http://localhost:8092/request` and the health endpoint is
`http://localhost:8092/actuator/health`.

## Run with Docker

Build the provider image with the platform parent available as a named build context:

```bash
./build_docker_image.sh  # expects the platform pom.xml in ..
# For another layout:
# PLATFORM_PARENT_CONTEXT=/path/to/lareferencia-platform ./build_docker_image.sh
```

Solr is a separate service. If it is reachable as `solr` on a Docker network:

```bash
docker run --rm --name lareferencia-oai-pmh \
  --network lareferencia \
  --publish 8092:8092 \
  --env SOLR_URL=http://solr:8983/solr/oai \
  lareferencia/oai-pmh:local
```

The image uses Eclipse Temurin 17, runs as the non-root `provider` user and has a
Docker healthcheck backed by Spring Boot Actuator.

## Compatibility and architecture

- [Platform alignment decision](docs/architecture/0001-platform-alignment.md)
- [OAI-PMH compatibility contract](docs/testing/oai-compatibility-contract.md)
