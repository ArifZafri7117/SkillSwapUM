/*
 * Postgraduate student subclass. Overrides the abstract User methods with
 * role-specific values: max 6 swaps and 20 points per completed swap.
 */
public class Postgraduate extends User {
    public Postgraduate(String id, String name, int swapsDone) {
        super(id, name, swapsDone);
    }

    @Override
    public String getRole() { return "PG"; }

    @Override
    public int getMaxSwaps() { return 6; }

    @Override
    public int getPoints() { return swapsDone * 20; }
}
