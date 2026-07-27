# Project Inspector

## Purpose

Project Inspector is a development tool for analyzing JGDX-Shooter-Engine structure.

The tool provides machine-readable information about the project architecture.

Primary goals:

- generate project metadata,
- inspect source structure,
- validate architectural rules,
- support AI-assisted development.

---

## Running

`project-inspector` is a standalone Gradle build (it is not part of the root
JGDX-Shooter-Engine build), so it is run with its own Gradle wrapper.

From the tool directory:

```bash
cd tools/project-inspector
./gradlew run
```

Or from the repository root, without changing directory:

```bash
./gradlew -p tools/project-inspector run
```

Both invocations write the generated metadata to `docs/metadata/` in the
repository root. The tool locates the root automatically, so the working
directory does not matter.

Note: `./gradlew :tools:project-inspector:run` does not work, because the tool
is not included in the root Gradle build.

---

## Planned Features

## Metadata Generation

Generate:

```text

docs/metadata/

```

Files:

- project-metadata.json
- package-index.yaml
- component-index.yaml
- system-index.yaml
- event-index.yaml
- schema-index.yaml

---

## Source Inspection

Analyze:

- Java packages,
- classes,
- interfaces,
- inheritance,
- annotations,
- dependencies.

---

## Architecture Validation

Possible future checks:

- forbidden dependencies,
- missing documentation,
- invalid ECS usage,
- duplicated systems,
- unused components.

---

## Documentation Support

Generated metadata can be used by:

- AI assistants,
- IDE tools,
- documentation generators,
- project analysis scripts.

---

## Design Principles

The tool should:

- read project files only,
- never modify source code,
- produce deterministic output,
- run without external services,
- integrate with Gradle.
