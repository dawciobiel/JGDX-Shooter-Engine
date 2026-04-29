    public Entity createProjectile(String prefabPath, Entity owner, float x, float y, float angle) {
        System.out.println("[EntityFactory] Loading projectile prefab: " + prefabPath);
        ProjectilePrefab prefab = configService.loadPrefab(prefabPath, ProjectilePrefab.class);
        if (prefab == null) {
            System.out.println("[EntityFactory] FAILED: Prefab is null for " + prefabPath);
            return null;
        }

        Entity projectile = entityManager.createEntity();
        entityManager.addComponent(projectile, new TransformComponent(x, y, angle));
        float vx = (float) Math.cos(Math.toRadians(angle)) * prefab.speed;
        float vy = (float) Math.sin(Math.toRadians(angle)) * prefab.speed;
        entityManager.addComponent(projectile, new VelocityComponent(vx, vy));
        entityManager.addComponent(projectile, new ProjectileComponent(1.5f, owner.getId(), (int)prefab.baseDamage));
        entityManager.addComponent(projectile, new ColliderComponent(prefab.radius));
        
        if (prefab.canBeDestroyed) {
            entityManager.addComponent(projectile, new HealthComponent((float)prefab.health));
        }
        
        entityManager.addComponent(projectile, new TextureComponent(prefab));
        return projectile;
    }
