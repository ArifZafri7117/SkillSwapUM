/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package studyappum;

public class Undergraduate extends User {
    public Undergraduate(String id, String name, int swapsDone) {
        super(id, name, swapsDone);
    }

    @Override
    public String getRole() { return "UG"; }

    @Override
    public int getMaxSwaps() { return 3; } // Max 3 swaps

    @Override
    public int getPoints() { return swapsDone * 10; } // 10 pts per swap
}