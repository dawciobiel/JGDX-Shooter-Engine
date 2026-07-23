# Project Metadata

This directory contains automatically generated project metadata created by `project-inspector`.

These files are generated from the Java source tree and provide a structural overview of the engine architecture.

> **Note:** every `*.yaml` and `*.json` file in this directory is generated
> automatically by `project-inspector` and is overwritten on each run — do not
> edit them by hand. This `README.md` is the only hand-maintained file here and
> is never touched by the tool.

## Generated Files

### component-index.yaml

Contains all ECS components detected in the project.

Example:

```yaml
components:
  - name: HealthComponent
    package: pl.shooter.engine.ecs.components
````

Used for:

* ECS overview
* component discovery
* AI-assisted code navigation

### system-index.yaml

Contains all ECS systems detected in the project.

Example:

```yaml
systems:
  - name: CombatSystem
    package: pl.shooter.engine.ecs.systems
```

Used for:

* system dependency analysis
* update pipeline understanding
* gameplay architecture analysis

### event-index.yaml

Contains all events detected in the project.

Example:

```yaml
events:
  - name: ShootEvent
    package: pl.shooter.engine.events
```

Used for:

* event flow analysis
* communication mapping
* debugging

### package-index.yaml

Contains all Java packages detected in the engine.

Example:

```yaml
packages:
  - pl.shooter.engine.ecs
  - pl.shooter.engine.ai
  - pl.shooter.engine.hud
```

Used for:

* architecture overview
* module discovery
* project navigation

### configuration-index.yaml

Contains all configuration files detected under `assets/data/configs`.

Example:

```yaml
configurations:
  - assets/data/configs/engine.toml
  - assets/data/configs/game.json
```

Used for:

* configuration discovery
* data-driven feature analysis
* AI-assisted configuration lookup

### schema-index.yaml

Contains all JSON schemas detected under `docs/schemas`.

Example:

```yaml
schemas:
  - name: weapon
    file: docs/schemas/weapon.schema.json
```

Used for:

* schema discovery
* configuration contract validation
* AI-assisted schema lookup

### project-metadata.json

Contains a high-level structural summary of the project.

Example:

```json
{
  "project": {
    "name": "JGDX-Shooter-Engine",
    "rootPackage": "pl.shooter.engine",
    "sourceDirectories": ["src/main/java"],
    "resourceDirectories": ["src/main/resources"],
    "assetDirectories": ["assets"],
    "buildFiles": ["build.gradle.kts", "settings.gradle.kts"]
  },
  "statistics": {
    "classes": 240,
    "components": 47,
    "systems": 37,
    "events": 22,
    "packages": 33,
    "configurations": 8,
    "schemas": 11
  }
}
```

Used for:

* project overview
* architecture dashboards
* AI-assisted orientation

## Regeneration

`project-inspector` is a standalone Gradle project. Regenerate the metadata with:

```bash
cd tools/project-inspector
./gradlew run
```

Generated files should not be edited manually.

## Purpose

The metadata directory provides a compact machine-readable representation of the engine architecture.

It is intended for:

* developers,
* documentation tools,
* AI coding assistants,
* architecture analysis tools.
