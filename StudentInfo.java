/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package studyappum;

public class StudentInfo {
    private String id;
    private String name;
    private double[] scores;   // latest quiz % per topic, -1 = not attempted
    private int[] lowCount;    // how many times in a row the student scored low

    public StudentInfo(String id, String name, int topicCount) {
        this.id = id;
        this.name = name;
        scores = new double[topicCount];
        lowCount = new int[topicCount];
        for (int i = 0; i < topicCount; i++) scores[i] = -1;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public double getScore(int t) { return scores[t]; }
    public int getLowCount(int t) { return lowCount[t]; }
    public boolean attempted(int t) { return scores[t] >= 0; }
    public boolean isStrong(int t) { return attempted(t) && scores[t] >= Recommender.STRONG; }
    public boolean isWeak(int t) { return attempted(t) && scores[t] < Recommender.STRONG; }

    public void recordScore(int t, double percent) {
        scores[t] = percent;
        if (percent < Recommender.LOW) lowCount[t]++;
        else if (percent >= Recommender.STRONG) lowCount[t] = 0;
    }

    public void setRaw(int t, double score, int low) {
        scores[t] = score;
        lowCount[t] = low;
    }

    public String toFileLine() {
        StringBuilder s = new StringBuilder(id + "|" + name + "|");
        for (int i = 0; i < scores.length; i++) s.append(i > 0 ? "," : "").append(scores[i]);
        s.append("|");
        for (int i = 0; i < lowCount.length; i++) s.append(i > 0 ? "," : "").append(lowCount[i]);
        return s.toString();
    }
}
