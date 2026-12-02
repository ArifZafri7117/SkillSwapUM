/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

public class AiStudyAdvisor {
    public String recommend(User student, String wantedTopic, SkillPost[] posts, int postCount, User[] users, int userCount)
            throws InvalidSwapException {
        if (wantedTopic == null || wantedTopic.trim().isEmpty()) {
            throw new InvalidSwapException("Enter a topic you want to learn first.");
        }

        SkillPost best = null;
        int bestScore = 0;

        for (int i = 0; i < postCount; i++) {
            if (posts[i].getOwnerId().equalsIgnoreCase(student.getId())) continue;
            int score = 0;
            if (posts[i].getTeachSkill().toLowerCase().contains(wantedTopic.trim().toLowerCase())) {
                score += 60;
            }
            for (int u = 0; u < userCount; u++) {
                if (users[u].getId().equalsIgnoreCase(posts[i].getOwnerId()) && users[u] instanceof Postgraduate) {
                    score += 20;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                best = posts[i];
            }
        }

        if (best == null) {
            return "AI Advisor: No peer teaches '" + wantedTopic + "' yet.\nTip: Post a skill listing requesting it!";
        }

        return "AI Match for " + student.getName() + " (" + Math.min(99, bestScore + 15) + "% match):\n"
             + "• Best Peer: " + best.getOwnerName() + " (" + best.getOwnerId() + ") teaches " + best.getTeachSkill() + "\n"
             + "• They want: " + best.getLearnSkill() + "\n"
             + "• Study Plan: 15m Topic Review -> 40m Practice -> 20m Reciprocal Q&A.";
    }
}
