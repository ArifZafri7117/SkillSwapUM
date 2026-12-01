/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package studyappum;

import java.io.*;
import java.util.*;

public class FileManager {

    // explanations.txt: topic|explanation  -> returns {topics[], explanations[]}
    public static String[][] loadExplanations(String file) {
        ArrayList<String> topics = new ArrayList<>();
        ArrayList<String> exps = new ArrayList<>();
        try (Scanner sc = new Scanner(new File(file))) {
            while (sc.hasNextLine()) {
                String line = sc.nextLine().trim();
                if (line.isEmpty()) continue;
                String[] p = line.split("\\|", 2);
                topics.add(p[0]);
                exps.add(p[1]);
            }
        } catch (FileNotFoundException e) {
            System.out.println("Missing file: " + file);
        }
        return new String[][] { topics.toArray(new String[0]), exps.toArray(new String[0]) };
    }

    // questions.txt: topic|question|A|B|C|D|answerLetter
    public static Question[] loadQuestions(String file, String[] topics) {
        ArrayList<Question> list = new ArrayList<>();
        try (Scanner sc = new Scanner(new File(file))) {
            while (sc.hasNextLine()) {
                String line = sc.nextLine().trim();
                if (line.isEmpty()) continue;
                String[] p = line.split("\\|");
                int t = Arrays.asList(topics).indexOf(p[0]);
                if (t < 0) continue;
                String[] opts = { p[2], p[3], p[4], p[5] };
                list.add(new Question(t, p[1], opts, p[6].trim().toUpperCase().charAt(0)));
            }
        } catch (FileNotFoundException e) {
            System.out.println("Missing file: " + file);
        }
        return list.toArray(new Question[0]);
    }

    // students.txt: id|name|score,score,...|low,low,...
    public static int loadStudents(String file, StudentInfo[] students, int topicCount) {
        int n = 0;
        try (Scanner sc = new Scanner(new File(file))) {
            while (sc.hasNextLine() && n < students.length) {
                String line = sc.nextLine().trim();
                if (line.isEmpty()) continue;
                String[] p = line.split("\\|");
                StudentInfo s = new StudentInfo(p[0], p[1], topicCount);
                String[] sc2 = p[2].split(",");
                String[] lw = p[3].split(",");
                for (int t = 0; t < topicCount && t < sc2.length; t++)
                    s.setRaw(t, Double.parseDouble(sc2[t]), Integer.parseInt(lw[t]));
                students[n++] = s;
            }
        } catch (FileNotFoundException e) {
            // first run: no students yet
        }
        return n;
    }

    public static void saveStudents(String file, StudentInfo[] students, int n) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
            for (int i = 0; i < n; i++) pw.println(students[i].toFileLine());
        } catch (IOException e) {
            System.out.println("Could not save students: " + e.getMessage());
        }
    }

    public static void appendMatch(String file, String line) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(file, true))) {
            pw.println(line);
        } catch (IOException e) {
            System.out.println("Could not save match: " + e.getMessage());
        }
    }
}
