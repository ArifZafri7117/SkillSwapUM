/*
 * ChatManager — backend for 1-to-1 student messaging in SkillSwap UM.
 *
 * Follows the FOP restrictions: messages are stored in a PLAIN Java array
 * (Message[]) with an int counter — no Java Collections Framework — and all
 * lookups use loops. Every change is persisted to messages.txt (pipe-
 * delimited, same style as users/posts/swaps) and reloaded on startup.
 * Message text is sanitised so '|' and line breaks cannot corrupt the file
 * format. Swap-request accept/decline is handled here so a recorded swap
 * only happens with the provider's consent.
 */
public class ChatManager {
    public Message[] messages = new Message[500];
    public int messageCount = 0;

    private final SkillManager manager;

    /** Creates the manager bound to the shared SkillManager backend. */
    public ChatManager(SkillManager manager) {
        this.manager = manager;
        loadMessages();
        if (!new java.io.File("messages.txt").exists()) saveMessages();
    }

    /** Sends a normal chat line; rejects unknown users and empty text.
     *  Throws InvalidSwapException (reused per project convention). */
    public void sendText(String fromId, String toId, String text) throws InvalidSwapException {
        if (manager.findUser(fromId) == null || manager.findUser(toId) == null) {
            throw new InvalidSwapException("Unknown sender or recipient.");
        }
        if (text == null || text.trim().isEmpty()) {
            throw new InvalidSwapException("Message cannot be empty.");
        }
        store(new Message(nextId(), fromId, toId, now(), Message.TEXT, sanitize(text.trim())));
    }

    /** Sends a swap request tied to a listing ID; the recipient answers it
     *  later via acceptRequest/declineRequest. */
    public void sendSwapRequest(String fromId, String toId, String postId) throws InvalidSwapException {
        SkillPost post = findPost(postId, toId);
        if (post == null) {
            throw new InvalidSwapException("Listing not found for this request.");
        }
        if (post.getOwnerId().equalsIgnoreCase(fromId)) {
            throw new InvalidSwapException("You cannot request your own listing.");
        }
        String text = sanitize("Swap request for listing " + postId + ": "
                + post.getTeachSkill() + " <-> " + post.getLearnSkill());
        store(new Message(nextId(), fromId, toId, now(), Message.REQUEST, text));
    }

    /** Accepts a pending request: marks the message and performs the real
     *  swap through SkillManager (quota/validation still apply and may
     *  throw, leaving the request pending so the provider can retry). */
    public void acceptRequest(Message request, SkillPost post)
            throws InvalidSwapException, QuotaExceededException {
        if (request == null || !request.isPendingRequest()) {
            throw new InvalidSwapException("This request was already answered.");
        }
        manager.doSwap(manager.indexOfPost(post), request.getFromId());
        replace(request, request.withStatus(true));
        saveMessages();
    }

    /** Declines a pending request; only marks the message, no swap occurs. */
    public void declineRequest(Message request) throws InvalidSwapException {
        if (request == null || !request.isPendingRequest()) {
            throw new InvalidSwapException("This request was already answered.");
        }
        replace(request, request.withStatus(false));
        saveMessages();
    }

    /** Include termination notices even for swaps recorded without a chat. */
    public int conversationLength(String a, String b) {
        return getConversation(a, b, null);
    }

    /** Project notices from the saved history so a single file update releases both
     *  slots and notifies both students. A null destination only counts the rows. */
    public int getConversation(String a, String b, Message[] out) {
        int count = 0;
        for (int i = 0; i < messageCount; i++) {
            Message m = messages[i];
            if ((m.getFromId().equalsIgnoreCase(a) && m.getToId().equalsIgnoreCase(b))
                    || (m.getFromId().equalsIgnoreCase(b) && m.getToId().equalsIgnoreCase(a))) {
                if (out != null) out[count] = m;
                count++;
            }
        }
        for (int i = 0; i < manager.swapCount; i++) {
            SwapRecord swap = manager.swaps[i];
            if (swap.isActive() || !b.equalsIgnoreCase(swap.partnerOf(a))) continue;
            if (out != null) {
                String actor = swap.getTerminatedBy();
                String time = swap.getTerminatedAt();
                int position = count;
                while (position > 0 && out[position - 1].getTimestamp().compareTo(time) > 0) {
                    out[position] = out[position - 1];
                    position--;
                }
                out[position] = new Message("END-" + i, actor, swap.partnerOf(actor), time,
                        Message.TERMINATION, swap.getSkillTopic().replace(" <-> ", " ⇄ "));
            }
            count++;
        }
        return count;
    }

    /** Finds the most recent pending swap request sent TO the given user
     *  from the given partner, or null when there is none. */
    public Message findPendingRequest(String toId, String fromId) {
        for (int i = messageCount - 1; i >= 0; i--) {
            Message m = messages[i];
            if (m.isPendingRequest() && m.getToId().equalsIgnoreCase(toId)
                    && m.getFromId().equalsIgnoreCase(fromId)) {
                return m;
            }
        }
        return null;
    }

    /** Finds the SkillPost referenced by a request's listing ID, or null. */
    public SkillPost findRequestPost(Message request) {
        if (request == null) return null;
        int idx = request.getText().indexOf("listing ");
        if (idx < 0) return null;
        String rest = request.getText().substring(idx + "listing ".length());
        int end = rest.indexOf(':');
        String postId = (end >= 0 ? rest.substring(0, end) : rest).trim();
        return findPost(postId, request.getToId());
    }

    /** Linear search for a listing by its ID (null if not found). */
    public SkillPost findPost(String postId) {
        return findPost(postId, null);
    }

    // Some existing listings share the same ID but have different owners.
    private SkillPost findPost(String postId, String ownerId) {
        if (postId == null) return null;
        for (int i = 0; i < manager.postCount; i++) {
            if (manager.posts[i].getPostId().equalsIgnoreCase(postId.trim())
                    && (ownerId == null || manager.posts[i].getOwnerId().equalsIgnoreCase(ownerId))) {
                return manager.posts[i];
            }
        }
        return null;
    }

    private void append(Message m) {
        if (messageCount == messages.length) {
            Message[] bigger = new Message[messageCount * 2];
            for (int i = 0; i < messageCount; i++) bigger[i] = messages[i];
            messages = bigger;
        }
        messages[messageCount++] = m;
    }

    private void store(Message m) {
        append(m);
        saveMessages();
    }

    /** Replaces a stored message object (used to mark request status). */
    private void replace(Message oldMsg, Message newMsg) {
        for (int i = 0; i < messageCount; i++) {
            if (messages[i] == oldMsg) {
                messages[i] = newMsg;
                return;
            }
        }
    }

    /** Generates sequential message IDs "M1", "M2", ... */
    private String nextId() {
        return "M" + (messageCount + 1);
    }

    /** Current timestamp for the record; ':' kept, '|' never appears. */
    private String now() {
        return java.time.LocalDateTime.now().toString().replace('|', ' ');
    }

    /** Strips '|' and line breaks so records stay one pipe-delimited line. */
    private String sanitize(String text) {
        return text.replace("|", "/").replace("\r", " ").replace("\n", " ");
    }

    /** Writes every message to messages.txt in the record format. */
    public void saveMessages() {
        try (java.io.PrintWriter out = new java.io.PrintWriter(
                new java.io.FileWriter("messages.txt"))) {
            for (int i = 0; i < messageCount; i++) {
                out.println(messages[i].toFileLine());
            }
        } catch (java.io.IOException e) {
            System.out.println("Save messages error: " + e.getMessage());
        }
    }

    /** Reloads messages.txt at startup; malformed lines are skipped. */
    private void loadMessages() {
        java.io.File f = new java.io.File("messages.txt");
        if (!f.exists()) return;
        try (java.io.BufferedReader br = new java.io.BufferedReader(new java.io.FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] p = line.split("\\|", 6);
                if (p.length == 6) {
                    append(new Message(p[0], p[1], p[2], p[3], p[4], p[5]));
                }
            }
        } catch (Exception e) {
            System.out.println("Load messages error: " + e.getMessage());
        }
    }
}
