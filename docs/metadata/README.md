# Project Metadata

This directory contains automatically generated project metadata created by `project-inspector`.

These files are generated from the Java source tree and provide a structural overview of the engine architecture.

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

## Regeneration

Metadata can be regenerated with:

```bash
./gradlew :tools:project-inspector:run
```

Generated files should not be edited manually.

## Purpose

The metadata directory provides a compact machine-readable representation of the engine architecture.

It is intended for:

* developers,
* documentation tools,
* AI coding assistants,
* architecture analysis tools.
