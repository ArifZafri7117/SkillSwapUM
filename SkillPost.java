/*
 * A skill listing posted by a student: what they can teach and what they
 * want to learn in return. toFileLine() produces the posts.txt record format.
 */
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
