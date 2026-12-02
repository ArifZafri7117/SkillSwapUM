/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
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
