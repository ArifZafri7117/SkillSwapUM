/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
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