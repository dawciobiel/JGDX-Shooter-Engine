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

# Planned Features

## Metadata Generation

Generate:

```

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

# Design Principles

The tool should:

- read project files only,
- never modify source code,
- produce deterministic output,
- run without external services,
- integrate with Gradle.
