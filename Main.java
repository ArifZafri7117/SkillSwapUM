/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package studyappum;

import java.util.*;

public class Main {
    static Scanner in = new Scanner(System.in);
    static String[] topics, explanations;
    static Question[] questions;
    static StudentInfo[] students = new StudentInfo[100];
    static int count;
    static final String STUDENT_FILE = "students.txt";

    public static void main(String[] args) {
        String[][] data = FileManager.loadExplanations("explanations.txt");
        topics = data[0];
        explanations = data[1];
        questions = FileManager.loadQuestions("questions.txt", topics);
        count = FileManager.loadStudents(STUDENT_FILE, students, topics.length);

        System.out.println("=== Learn Together: AI + Practice + SkillSwap UM ===");
        StudentInfo me = login();

        boolean running = true;
        while (running) {
            System.out.println("\n--- Menu (" + me.getName() + ") ---");
            System.out.println("1. Take a quiz");
            System.out.println("2. View my progress");
            System.out.println("3. Get my learning recommendation");
            System.out.println("4. Read an AI explanation");
            System.out.println("5. Find a SkillSwap partner");
            System.out.println("6. Save and exit");
            System.out.print("Choice: ");
            String c = in.nextLine().trim();
            switch (c) {
                case "1": takeQuiz(me); break;
                case "2": showProgress(me); break;
                case "3": Recommender.overall(me, topics); break;
                case "4": showExplanation(); break;
                case "5": SkillSwap.findPartners(me, students, count, topics, "matches.txt"); break;
                case "6": running = false; break;
                default: System.out.println("Invalid choice.");
            }
        }
        FileManager.saveStudents(STUDENT_FILE, students, count);
        System.out.println("Progress saved. Goodbye!");
    }

    static StudentInfo login() {
        System.out.print("Enter your student ID: ");
        String id = in.nextLine().trim();
        for (int i = 0; i < count; i++)
            if (students[i].getId().equalsIgnoreCase(id)) {
                System.out.println("Welcome back, " + students[i].getName() + "!");
                return students[i];
            }
        if (count >= students.length) {
            System.out.println("Student list is full.");
            System.exit(0);
        }
        System.out.print("New student. Enter your name: ");
        String name = in.nextLine().trim();
        students[count] = new StudentInfo(id, name, topics.length);
        return students[count++];
    }

    static int chooseTopic() {
        for (int i = 0; i < topics.length; i++) System.out.println((i + 1) + ". " + topics[i]);
        System.out.print("Topic number: ");
        try {
            int t = Integer.parseInt(in.nextLine().trim()) - 1;
            if (t >= 0 && t < topics.length) return t;
        } catch (NumberFormatException e) { }
        System.out.println("Invalid topic.");
        return -1;
    }

    static void takeQuiz(StudentInfo me) {
        int t = chooseTopic();
        if (t < 0) return;
        int asked = 0, correct = 0;
        for (Question q : questions) {
            if (q.getTopicIndex() != t) continue;
            asked++;
            System.out.println("\nQ" + asked + ". ");
            q.display();
            System.out.print("Your answer (A-D): ");
            String a = in.nextLine().trim().toUpperCase();
            if (!a.isEmpty() && a.charAt(0) == q.getAnswer()) {
                System.out.println("Correct!");
                correct++;
            } else {
                System.out.println("Wrong. Answer: " + q.getAnswer());
            }
        }
        if (asked == 0) {
            System.out.println("No questions for this topic yet.");
            return;
        }
        double percent = 100.0 * correct / asked;
        me.recordScore(t, percent);
        System.out.printf("%nScore: %d/%d (%.0f%%)%n", correct, asked, percent);
        System.out.println(Recommender.forTopic(me, t, topics));
        FileManager.saveStudents(STUDENT_FILE, students, count);
    }

    static void showProgress(StudentInfo me) {
        System.out.println("\n=== Progress for " + me.getName() + " ===");
        for (int t = 0; t < topics.length; t++) {
            String s = me.attempted(t) ? String.format("%.0f%%", me.getScore(t)) : "not attempted";
            System.out.println("- " + topics[t] + ": " + s);
        }
    }

    static void showExplanation() {
        int t = chooseTopic();
        if (t >= 0) System.out.println("\n[AI Explanation - " + topics[t] + "]\n" + explanations[t]);
    }
}
