/*
 * Abstract parent class for every student in SkillSwap UM.
 * Demonstrates inheritance: subclasses must override getRole(), getMaxSwaps()
 * and getPoints() to provide role-specific behaviour (polymorphism).
 */
public abstract class User {
    protected String id;
    protected String name;
    // Lifetime credits for points. Active slots are counted from swap history.
    protected int swapsDone;

    public User(String id, String name, int swapsDone) {
        this.id = id;
        this.name = name;
        this.swapsDone = swapsDone;
    }

    public abstract String getRole();
    public abstract int getMaxSwaps();
    public abstract int getPoints();

    public String getId() { return id; }
    public String getName() { return name; }
    public int getSwapsDone() { return swapsDone; }
    public void addSwap() { swapsDone++; }

    public String toFileLine() {
        return getRole() + "|" + id + "|" + name + "|" + swapsDone;
    }
}