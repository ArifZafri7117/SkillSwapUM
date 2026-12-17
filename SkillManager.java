/*
 * SkillManager — all business logic and data storage for SkillSwap UM.
 *
 * Stores every object in PLAIN Java arrays (User[], SkillPost[], SwapRecord[])
 * with separate int counters; no Java Collections Framework is used. Handles
 * registration, posting, swap quota enforcement, and persists all data to
 * users.txt / posts.txt / swaps.txt, reloading them on startup.
 */
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class SkillManager {
    public User[] users = new User[50];
    public int userCount = 0;

    public SkillPost[] posts = new SkillPost[100];
    public int postCount = 0;

    public SwapRecord[] swaps = new SwapRecord[100];
    public int swapCount = 0;

    private AiStudyAdvisor advisor = new AiStudyAdvisor();
    private AIHelper aiHelper = new AIHelper();

    /** Loads saved data; seeds demo users/posts only on first run. */
    public SkillManager() {
        loadData();
        if (userCount == 0) {
            users[userCount++] = new Undergraduate("S001", "Aisyah", 0);
            users[userCount++] = new Postgraduate("P001", "Daniel", 0);
            users[userCount++] = new Undergraduate("S002", "Priya", 0);

            posts[postCount++] = new SkillPost("L1", "S001", "Aisyah", "Java OOP", "Calculus");
            posts[postCount++] = new SkillPost("L2", "P001", "Daniel", "Python", "Writing");
            posts[postCount++] = new SkillPost("L3", "S002", "Priya", "Calculus", "Java OOP");
            saveData();
        }
    }

    /** Fills out[] with user indices sorted by points (highest first) and
     *  returns how many were written — a selection sort over a plain int[]
     *  index array, used by the GUI leaderboard. */
    public int leaderboard(int[] out) {
        for (int i = 0; i < userCount; i++) out[i] = i;
        int size = userCount;
        for (int i = 0; i < size - 1; i++) {
            int best = i;
            for (int j = i + 1; j < size; j++) {
                if (users[out[j]].getPoints() > users[out[best]].getPoints()) best = j;
            }
            int tmp = out[i]; out[i] = out[best]; out[best] = tmp;
        }
        return size;
    }

    /** Linear search through users[] for the given matric ID (null if none). */
    public User findUser(String id) {
        if (id == null) {
            return null;
        }
        for (int i = 0; i < userCount; i++) {
            if (users[i].getId().equalsIgnoreCase(id.trim())) {
                return users[i];
            }
        }
        return null;
    }

    /** Adds a new Undergraduate/Postgraduate to users[] after validating the
     *  ID and name; throws InvalidSwapException on empty or duplicate input. */
    public void registerUser(String role, String id, String name) throws InvalidSwapException {
        if (id == null || id.trim().isEmpty() || name == null || name.trim().isEmpty()) {
            throw new InvalidSwapException("ID and Name cannot be empty.");
        }
        if (findUser(id) != null) {
            throw new InvalidSwapException("User ID " + id + " already exists!");
        }
        users[userCount++] = "PG".equals(role)
                ? new Postgraduate(id.trim().toUpperCase(), name.trim(), 0)
                : new Undergraduate(id.trim().toUpperCase(), name.trim(), 0);
        saveData();
    }

    /** Adds a skill listing for the given user; rejects empty skills and
     *  duplicates of the same teach skill by the same owner. */
    public void addPost(String ownerId, String teach, String learn) throws InvalidSwapException {
        User u = findUser(ownerId);
        if (u == null) {
            throw new InvalidSwapException("User ID not found.");
        }
        if (teach == null || teach.trim().isEmpty() || learn == null || learn.trim().isEmpty()) {
            throw new InvalidSwapException("Please fill in both Teach and Learn skills.");
        }
        for (int i = 0; i < postCount; i++) {
            if (posts[i].getOwnerId().equalsIgnoreCase(u.getId()) &&
                posts[i].getTeachSkill().equalsIgnoreCase(teach.trim())) {
                throw new InvalidSwapException("You already posted this skill!");
            }
        }
        String postId = "L" + (highestPostNumber() + 1);
        posts[postCount++] = new SkillPost(postId, u.getId(), u.getName(), teach.trim(), learn.trim());
        saveData();
    }

    /** Records a swap for the selected listing after validating it: the
     *  listing must exist, cannot be the requester's own, and both parties
     *  must be under their role-specific swap quota (QuotaExceededException). */
    public void doSwap(int postIndex, String requesterId) throws InvalidSwapException, QuotaExceededException {
        if (postIndex < 0 || postIndex >= postCount) {
            throw new InvalidSwapException("Please select a skill listing from the table first.");
        }
        SkillPost post = posts[postIndex];
        User requester = findUser(requesterId);
        User provider = findUser(post.getOwnerId());

        if (requester == null) {
            throw new InvalidSwapException("Invalid requester ID.");
        }
        if (post.getOwnerId().equalsIgnoreCase(requester.getId())) {
            throw new InvalidSwapException("You cannot swap with your own listing!");
        }
        if (provider == null) throw new InvalidSwapException("Listing owner not found.");
        checkQuota(requester);
        checkQuota(provider);

        String topic = post.getTeachSkill() + " <-> " + post.getLearnSkill();
        boolean credit = !previouslyCredited(requester, provider, post);
        ensureSwapCapacity();
        swaps[swapCount] = new SwapRecord(nextSwapId(), requester.getId(), provider.getId(), topic);
        swapCount++;
        if (credit) {
            requester.addSwap();
            provider.addSwap();
        }
        saveData();
    }

    /** Both students use a slot for as long as their shared record is active. */
    public int activeSwaps(String userId) {
        int count = 0;
        for (int i = 0; i < swapCount; i++) {
            if (swaps[i].isActive() && swaps[i].involves(userId)) count++;
        }
        return count;
    }

    private void checkQuota(User student) throws QuotaExceededException {
        if (activeSwaps(student.getId()) >= student.getMaxSwaps()) {
            throw new QuotaExceededException(student.getName() + " has reached the limit of "
                    + student.getMaxSwaps() + " active swaps. End a swap in Swap History first.");
        }
    }

    /** Reopening the same exchange, including via the reciprocal listing, earns no extra points. */
    private boolean previouslyCredited(User requester, User provider, SkillPost post) {
        String topic = post.getTeachSkill() + " <-> " + post.getLearnSkill();
        String reverse = post.getLearnSkill() + " <-> " + post.getTeachSkill();
        for (int i = 0; i < swapCount; i++) {
            SwapRecord swap = swaps[i];
            if (!provider.getId().equalsIgnoreCase(swap.partnerOf(requester.getId()))) continue;
            boolean sameDirection = requester.getId().equalsIgnoreCase(swap.getRequesterId());
            if (swap.getSkillTopic().equalsIgnoreCase(sameDirection ? topic : reverse)) return true;
        }
        return false;
    }

    /** Select by record identity because some legacy histories have duplicate IDs. */
    public SwapRecord terminateSwap(SwapRecord selected, String studentId) throws InvalidSwapException {
        User student = findUser(studentId);
        if (selected == null || student == null || !selected.involves(student.getId())) {
            throw new InvalidSwapException("Select one of your own swaps.");
        }
        int index = 0;
        while (index < swapCount && swaps[index] != selected) index++;
        if (index == swapCount || !selected.isActive()) {
            throw new InvalidSwapException("This swap is no longer active.");
        }
        SwapRecord ended = selected.terminatedBy(student.getId());
        swaps[index] = ended;
        try {
            saveSwaps();
        } catch (IOException e) {
            swaps[index] = selected;
            throw new InvalidSwapException("Could not save swap history. The swap is still active.");
        }
        return ended;
    }

    private void ensureSwapCapacity() {
        if (swapCount == swaps.length) {
            SwapRecord[] larger = new SwapRecord[swaps.length * 2];
            System.arraycopy(swaps, 0, larger, 0, swapCount);
            swaps = larger;
        }
    }

    private String nextSwapId() {
        int number = swapCount + 1;
        while (hasSwapId("SW" + number)) number++;
        return "SW" + number;
    }

    private boolean hasSwapId(String id) {
        for (int i = 0; i < swapCount; i++) {
            if (swaps[i].getSwapId().equalsIgnoreCase(id)) return true;
        }
        return false;
    }

    /** Linear search for the array index of the given listing (-1 if absent). */
    public int indexOfPost(SkillPost post) {
        for (int i = 0; i < postCount; i++) {
            if (posts[i] == post) return i;
        }
        return -1;
    }

    /** Highest numeric part of existing "L..." post IDs, so new IDs never
     *  collide after deletions (e.g. L3 removed, L4 exists -> next is L5). */
    private int highestPostNumber() {
        int max = 0;
        for (int i = 0; i < postCount; i++) {
            try {
                int n = Integer.parseInt(posts[i].getPostId().substring(1));
                if (n > max) max = n;
            } catch (NumberFormatException ignored) {
                // Skip IDs that do not follow the L<number> pattern.
            }
        }
        return max;
    }

    /** Deletes the listing at the given index after verifying the caller
     *  owns it; shifts the remaining array entries left to close the gap
     *  and decrements postCount (plain-array delete with a loop). */
    public void removePost(int index, String requesterId) throws InvalidSwapException {
        if (index < 0 || index >= postCount) {
            throw new InvalidSwapException("Select a listing to remove first.");
        }
        if (!posts[index].getOwnerId().equalsIgnoreCase(requesterId)) {
            throw new InvalidSwapException("You can only remove your own listing.");
        }
        for (int i = index; i < postCount - 1; i++) {
            posts[i] = posts[i + 1];
        }
        posts[postCount - 1] = null;
        postCount--;
        saveData();
    }

    /** Builds an AI prompt for the wanted topic and routes it through
     *  AIHelper.ask(); on AIServiceException (missing key / no internet)
     *  falls back to the local AiStudyAdvisor so the app keeps working. */
    public String askAi(String userId, String wantedTopic) throws InvalidSwapException {
        User u = findUser(userId);
        if (u == null) {
            throw new InvalidSwapException("Select a valid student first.");
        }
        if (wantedTopic == null || wantedTopic.trim().isEmpty()) {
            throw new InvalidSwapException("Enter a topic you want to learn first.");
        }

        String cleanTopic = wantedTopic.trim();
        String prompt = "You are a Universiti Malaya peer study advisor for SkillSwap UM. "
                + "Student " + u.getName() + " (" + u.getRole() + ") wants to learn '" + cleanTopic + "'. "
                + "Give a concise peer-swap tip and a short 3-step study plan.";

        try {
            return aiHelper.ask(prompt);
        } catch (AIServiceException ex) {
            String fallback = "[Fallback Mode — " + ex.getMessage() + "]\n"
                    + advisor.recommend(u, cleanTopic, posts, postCount, users, userCount);
            aiHelper.logReply(prompt, fallback);
            return fallback;
        }
    }

    /** Writes all three arrays to their pipe-delimited .txt files. */
    public void saveData() {
        try (PrintWriter out = new PrintWriter(new FileWriter("users.txt"))) {
            for (int i = 0; i < userCount; i++) {
                out.println(users[i].toFileLine());
            }
        } catch (IOException e) {
            System.out.println("Save users error: " + e.getMessage());
        }

        try (PrintWriter out = new PrintWriter(new FileWriter("posts.txt"))) {
            for (int i = 0; i < postCount; i++) {
                out.println(posts[i].toFileLine());
            }
        } catch (IOException e) {
            System.out.println("Save posts error: " + e.getMessage());
        }

        try {
            saveSwaps();
        } catch (IOException e) {
            System.out.println("Save swaps error: " + e.getMessage());
        }
    }

    /** Replace the history only after the complete new file has been written. */
    private void saveSwaps() throws IOException {
        Path file = new File("swaps.txt").toPath().toAbsolutePath();
        Path temp = Files.createTempFile(file.getParent(), "swaps-", ".tmp");
        try {
            try (BufferedWriter out = new BufferedWriter(new FileWriter(temp.toFile()))) {
                for (int i = 0; i < swapCount; i++) {
                    out.write(swaps[i].toFileLine());
                    out.newLine();
                }
            }
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /** Reloads users/posts/swaps from the .txt files saved by saveData();
     *  called at startup so the app resumes where it left off. */
    public void loadData() {
        File uf = new File("users.txt");
        if (uf.exists()) {
            try (BufferedReader br = new BufferedReader(new FileReader(uf))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String[] p = line.split("\\|");
                    if (p.length == 4) {
                        int done = Integer.parseInt(p[3]);
                        users[userCount++] = "PG".equals(p[0])
                                ? new Postgraduate(p[1], p[2], done)
                                : new Undergraduate(p[1], p[2], done);
                    }
                }
            } catch (Exception e) {
                System.out.println("Load users error: " + e.getMessage());
            }
        }

        File pf = new File("posts.txt");
        if (pf.exists()) {
            try (BufferedReader br = new BufferedReader(new FileReader(pf))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String[] p = line.split("\\|");
                    if (p.length == 5) {
                        posts[postCount++] = new SkillPost(p[0], p[1], p[2], p[3], p[4]);
                    }
                }
            } catch (Exception e) {
                System.out.println("Load posts error: " + e.getMessage());
            }
        }

        File sf = new File("swaps.txt");
        if (sf.exists()) {
            try (BufferedReader br = new BufferedReader(new FileReader(sf))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String[] p = line.split("\\|");
                    ensureSwapCapacity();
                    if (p.length == 4 || (p.length == 5 && "ACTIVE".equals(p[4]))) {
                        swaps[swapCount++] = new SwapRecord(p[0], p[1], p[2], p[3]);
                    } else if (p.length == 7 && "TERMINATED".equals(p[4]) && p[6].length() >= 16
                            && (p[5].equalsIgnoreCase(p[1]) || p[5].equalsIgnoreCase(p[2]))) {
                        swaps[swapCount++] = new SwapRecord(p[0], p[1], p[2], p[3], p[5], p[6]);
                    }
                }
            } catch (Exception e) {
                System.out.println("Load swaps error: " + e.getMessage());
            }
        }
    }
}

   
