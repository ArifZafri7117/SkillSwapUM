/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

public class SwapRecord {
    private String swapId;
    private String requesterId;
    private String providerId;
    private String skillTopic;

    public SwapRecord(String swapId, String requesterId, String providerId, String skillTopic) {
        this.swapId = swapId;
        this.requesterId = requesterId;
        this.providerId = providerId;
        this.skillTopic = skillTopic;
    }

    public String getSwapId() { return swapId; }
    public String getRequesterId() { return requesterId; }
    public String getProviderId() { return providerId; }
    public String getSkillTopic() { return skillTopic; }

    public String toFileLine() {
        return swapId + "|" + requesterId + "|" + providerId + "|" + skillTopic;
    }
}
