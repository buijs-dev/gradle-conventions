# Changelog

## [Unreleased]

## [1.1.0] - 2026-12-27

- `dev.buijs.conventions.kotlin`: a test that JUnit cannot run, such as one that returns a value, fails the build; it was
  skipped.
- `dev.buijs.conventions.coverage`: no Kover agent on the task `test` in a build that IntelliJ starts, as "Run with
  Coverage" adds its own and two agents crash the JVM. `koverVerify` has no measurements there; run `check` in a terminal.

## [1.0.0] - 2026-12-26

- Generic conventions: plugin ids `dev.buijs.conventions.*`, among them the settings plugin `dev.buijs.conventions.settings`; group, repository, display name and license header configurable through `conventions.*` properties; the project's own catalog is `local.versions.toml` (catalog `local`, renamed with `conventions.catalog`).
- `dev.buijs.conventions.quarkus-app`: the conventions of a Quarkus service.
- Catalog: `quarkus-opentelemetry`, `quarkus-vertx-http` and `opentelemetry-sdk-testing`.
- Catalog: plugin alias `kotlin-jvm`, for builds outside the conventions.
- Catalog: Jackson 3 (`tools.jackson`, 3.3.1) is the only Jackson; `json-schema-validator` 3.0.9 (Jackson 3), pinned
  strictly; Quarkus 3.40.2.1.
- Catalog: Testcontainers 2 (2.0.5), kotlin-logging 8 (8.0.7) and Node.js 26 LTS (26.15.1). The aliases stay the same;
  `testcontainers-*` and `quarkus-junit*` point to the renamed artifacts.
- `dev.buijs.conventions.publishing`: the vanniktech maven-publish plugin (catalog `maven-publish`, 0.37.0). Every project
  publishes to Repsy (`publishAllPublicationsToRepsyRepository`, `https://repo.repsy.io/mvn/buijs-dev/maven`): all snapshots
  and the releases of build tooling. `conventions.mavenCentral=true` adds Maven Central (`publishToMavenCentral`,
  Central Portal) for a public library. Signed when a signing key is present.
- `dev.buijs.conventions.repositories`: Repsy `https://repo.repsy.io/mvn/buijs-dev/maven` for `dev.buijs` snapshots and
  build tooling releases, read without credentials.
- The conventions themselves are released to Repsy, not to Maven Central.
