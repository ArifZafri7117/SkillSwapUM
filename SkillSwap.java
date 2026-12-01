/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package studyappum;

public class SkillSwap {

    // Finds students who are strong where "me" is weak AND weak where "me" is strong.
    public static void findPartners(StudentInfo me, StudentInfo[] all, int n, String[] topics, String matchFile) {
        System.out.println("\n=== SkillSwap UM: partners for " + me.getName() + " ===");
        boolean found = false;
        for (int i = 0; i < n; i++) {
            StudentInfo other = all[i];
            if (other.getId().equals(me.getId())) continue;
            for (int need = 0; need < topics.length; need++) {
                if (!me.isWeak(need) || !other.isStrong(need)) continue;
                for (int offer = 0; offer < topics.length; offer++) {
                    if (me.isStrong(offer) && other.isWeak(offer)) {
                        String line = me.getName() + " <-> " + other.getName() + " | "
                                + other.getName() + " teaches " + topics[need] + ", "
                                + me.getName() + " teaches " + topics[offer];
                        System.out.println("MATCH: " + line);
                        FileManager.appendMatch(matchFile, line);
                        found = true;
                    }
                }
            }
        }
        if (!found) {
            System.out.println("No perfect swap yet. One-way helpers:");
            boolean any = false;
            for (int i = 0; i < n; i++) {
                StudentInfo other = all[i];
                if (other.getId().equals(me.getId())) continue;
                for (int t = 0; t < topics.length; t++) {
                    if (me.isWeak(t) && other.isStrong(t)) {
                        System.out.println("- " + other.getName() + " is strong in " + topics[t]);
                        any = true;
                    }
                }
            }
            if (!any) System.out.println("(nobody yet - take more quizzes or invite friends!)");
        }
    }
}
