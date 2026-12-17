/** One shared exchange. A termination keeps the original participants and topic. */
public class SwapRecord {
    private final String swapId;
    private final String requesterId;
    private final String providerId;
    private final String skillTopic;
    private final String terminatedBy;
    private final String terminatedAt;

    public SwapRecord(String swapId, String requesterId, String providerId, String skillTopic) {
        this(swapId, requesterId, providerId, skillTopic, "", "");
    }

    public SwapRecord(String swapId, String requesterId, String providerId, String skillTopic,
                      String terminatedBy, String terminatedAt) {
        this.swapId = swapId;
        this.requesterId = requesterId;
        this.providerId = providerId;
        this.skillTopic = skillTopic;
        this.terminatedBy = terminatedBy;
        this.terminatedAt = terminatedAt;
    }

    public String getSwapId() { return swapId; }
    public String getRequesterId() { return requesterId; }
    public String getProviderId() { return providerId; }
    public String getSkillTopic() { return skillTopic; }
    public String getTerminatedBy() { return terminatedBy; }
    public String getTerminatedAt() { return terminatedAt; }
    public boolean isActive() { return terminatedBy.isEmpty(); }

    public boolean involves(String id) {
        return requesterId.equalsIgnoreCase(id) || providerId.equalsIgnoreCase(id);
    }

    public String partnerOf(String id) {
        if (requesterId.equalsIgnoreCase(id)) return providerId;
        if (providerId.equalsIgnoreCase(id)) return requesterId;
        return null;
    }

    public SwapRecord terminatedBy(String id) {
        return new SwapRecord(swapId, requesterId, providerId, skillTopic,
                id, java.time.LocalDateTime.now().toString());
    }

    public String toFileLine() {
        String fields = swapId + "|" + requesterId + "|" + providerId + "|" + skillTopic;
        return fields + (isActive() ? "|ACTIVE" : "|TERMINATED|" + terminatedBy + "|" + terminatedAt);
    }
}
