package pl.shooter.tools.inspector.model;

public final class JavaClassInfo {

    private final String name;
    private final String packageName;
    private final String type;

    public JavaClassInfo(
        String name,
        String packageName,
        String type
    ) {
        this.name = name;
        this.packageName = packageName;
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public String getPackageName() {
        return packageName;
    }

    public String getType() {
        return type;
    }
}
