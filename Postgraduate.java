/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package studyappum;

public class Postgraduate extends User {
    public Postgraduate(String id, String name, int swapsDone) {
        super(id, name, swapsDone);
    }

    @Override
    public String getRole() { return "PG"; }

    @Override
    public int getMaxSwaps() { return 6; } // Max 6 swaps

    @Override
    public int getPoints() { return swapsDone * 20; } // 20 pts per swap
}
