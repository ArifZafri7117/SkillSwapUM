/*
 * Message — one chat line between two students, persisted to messages.txt.
 *
 * toFileLine() produces the pipe-delimited record format:
 *   msgId|fromId|toId|timestamp|kind|text
 * kind is "TEXT" for a normal chat line or "REQUEST" for a swap request.
 * A REQUEST additionally carries the swap listing ID at the front of its
 * text field so the recipient can accept or decline the exact offer.
 */
public class Message {
    /** Marker for a normal chat message. */
    public static final String TEXT = "TEXT";
    /** Read-only chat notice generated from a terminated swap. */
    public static final String TERMINATION = "TERMINATION";
    /** Marker for a swap request that can be accepted or declined. */
    public static final String REQUEST = "REQUEST";

    private final String msgId;
    private final String fromId;
    private final String toId;
    private final String timestamp;
    private final String kind;
    private final String text;

    public Message(String msgId, String fromId, String toId, String timestamp, String kind, String text) {
        this.msgId = msgId;
        this.fromId = fromId;
        this.toId = toId;
        this.timestamp = timestamp;
        this.kind = kind;
        this.text = text;
    }

    public String getMsgId() { return msgId; }
    public String getFromId() { return fromId; }
    public String getToId() { return toId; }
    public String getTimestamp() { return timestamp; }
    public String getKind() { return kind; }
    public String getText() { return text; }

    /** True when this is a swap request that has not been answered yet. */
    public boolean isPendingRequest() {
        return REQUEST.equals(kind) && !text.startsWith("[ACCEPTED]") && !text.startsWith("[DECLINED]");
    }

    /** Returns a copy of this message with the request marked as resolved. */
    public Message withStatus(boolean accepted) {
        String prefix = accepted ? "[ACCEPTED] " : "[DECLINED] ";
        if (!text.startsWith("[ACCEPTED]") && !text.startsWith("[DECLINED]")) {
            return new Message(msgId, fromId, toId, timestamp, kind, prefix + text);
        }
        return this;
    }

    /** Produces the pipe-delimited line saved to messages.txt. */
    public String toFileLine() {
        return msgId + "|" + fromId + "|" + toId + "|" + timestamp + "|" + kind + "|" + text;
    }
}
