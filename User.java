/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package studyappum;

public abstract class User {
    protected String id;
    protected String name;
    protected int swapsDone;

    public User(String id, String name, int swapsDone) {
        this.id = id;
        this.name = name;
        this.swapsDone = swapsDone;
    }

    // Polymorphic methods overridden by subclasses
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