/*
 * Undergraduate student subclass. Overrides the abstract User methods with
 * role-specific values: max 3 swaps and 10 points per completed swap.
 */
public class Undergraduate extends User {
    public Undergraduate(String id, String name, int swapsDone) {
        super(id, name, swapsDone);
    }

    @Override
    public String getRole() { return "UG"; }

    @Override
    public int getMaxSwaps() { return 3; }

    @Override
    public int getPoints() { return swapsDone * 10; }
}