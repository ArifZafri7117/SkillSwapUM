/*
 * One completed swap between a requester and a provider, stored in the
 * swaps[] array and persisted to swaps.txt via toFileLine().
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
