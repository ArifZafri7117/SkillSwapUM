/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package studyappum;

public class SkillPost {
    private String postId;
    private String ownerId;
    private String ownerName;
    private String teachSkill;
    private String learnSkill;

    public SkillPost(String postId, String ownerId, String ownerName, String teachSkill, String learnSkill) {
        this.postId = postId;
        this.ownerId = ownerId;
        this.ownerName = ownerName;
        this.teachSkill = teachSkill;
        this.learnSkill = learnSkill;
    }

    public String getPostId() { return postId; }
    public String getOwnerId() { return ownerId; }
    public String getOwnerName() { return ownerName; }
    public String getTeachSkill() { return teachSkill; }
    public String getLearnSkill() { return learnSkill; }

    public String toFileLine() {
        return postId + "|" + ownerId + "|" + ownerName + "|" + teachSkill + "|" + learnSkill;
    }
}