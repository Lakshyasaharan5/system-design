import java.math.*;
import java.time.*;
import java.util.*;
import java.lang.*;

/*
    file2 : 5mb, userId
    file3 : 4mb
    file4 : 4mb
    file1 : 2mb

    userA : 100, Set<files>, remaining capacity
    userB : 50

    add user
    add file by user
    merge user
    delete file

    user1 : set(file1, file2, file3, file4), remaining=40
 */
import java.util.*;

class CloudStorage {

    private static final String ADMIN = "admin";

    private static class User {
        final String userId;
        final Set<String> files = new HashSet<>();
        int remainingCapacity;

        User(String userId, int capacity) {
            this.userId = userId;
            this.remainingCapacity = capacity;
        }
    }

    private static class File {
        final String name;
        final int size;
        String ownerId;

        File(String name, int size, String ownerId) {
            this.name = name;
            this.size = size;
            this.ownerId = ownerId;
        }
    }

    private final Map<String, User> userMap = new HashMap<>();

    private final Map<String, File> fileMap = new HashMap<>();

    // userId -> {fileName -> fileSize}
    private final Map<String, Map<String, Integer>> backups =
            new HashMap<>();

    public CloudStorage() {
        userMap.put(ADMIN, new User(ADMIN, Integer.MAX_VALUE));
    }


    // =========================
    // LEVEL 1: Basic Operations
    // =========================

    public boolean addFile(String name, int size) {
        return addFileBy(ADMIN, name, size).isPresent();
    }

    public Optional<Integer> getFileSize(String name) {
        File file = fileMap.get(name);

        return file == null
                ? Optional.empty()
                : Optional.of(file.size);
    }

    public Optional<Integer> deleteFile(String name) {
        File file = fileMap.remove(name);

        if (file == null) {
            return Optional.empty();
        }

        User owner = userMap.get(file.ownerId);
        owner.files.remove(name);

        if (!ADMIN.equals(owner.userId)) {
            owner.remainingCapacity += file.size;
        }

        return Optional.of(file.size);
    }


    // =========================
    // LEVEL 2: N Largest Files
    // =========================

    public List<String> getNLargest(String prefix, int n) {
        List<String> result = new ArrayList<>();

        // Min-heap: worst candidate at the top
        PriorityQueue<File> pq = new PriorityQueue<>((a, b) -> {
            if (a.size == b.size) {
                return b.name.compareTo(a.name);
            }

            return Integer.compare(a.size, b.size);
        });

        for (File file : fileMap.values()) {

            if (!file.name.startsWith(prefix)) {
                continue;
            }

            pq.offer(file);

            if (pq.size() > n) {
                pq.poll();
            }
        }

        while (!pq.isEmpty()) {
            File file = pq.poll();

            result.add(file.name + "(" + file.size + ")");
        }

        Collections.reverse(result);

        return result;
    }


    // =========================
    // LEVEL 3: Users and Capacity
    // =========================

    public boolean addUser(String userId, int capacity) {
        if (userMap.containsKey(userId)) {
            return false;
        }

        userMap.put(userId, new User(userId, capacity));

        return true;
    }

    public Optional<Integer> addFileBy(
            String userId, String name, int size) {

        User user = userMap.get(userId);

        if (user == null || fileMap.containsKey(name)) {
            return Optional.empty();
        }

        boolean isAdmin = ADMIN.equals(userId);

        if (!isAdmin && user.remainingCapacity < size) {
            return Optional.empty();
        }

        fileMap.put(name, new File(name, size, userId));

        user.files.add(name);

        if (!isAdmin) {
            user.remainingCapacity -= size;
        }

        return Optional.of(user.remainingCapacity);
    }

    public Optional<Integer> mergeUser(
            String userId1, String userId2) {

        if (userId1.equals(userId2)
                || ADMIN.equals(userId1)
                || ADMIN.equals(userId2)) {
            return Optional.empty();
        }

        User user1 = userMap.get(userId1);
        User user2 = userMap.get(userId2);

        if (user1 == null || user2 == null) {
            return Optional.empty();
        }

        // Transfer files and update ownership
        for (String fileName : user2.files) {
            user1.files.add(fileName);
            fileMap.get(fileName).ownerId = userId1;
        }

        user1.remainingCapacity += user2.remainingCapacity;

        userMap.remove(userId2);
        backups.remove(userId2);

        return Optional.of(user1.remainingCapacity);
    }


    // =========================
    // LEVEL 4: Backup and Restore
    // =========================

    public Optional<Integer> backupUser(String userId) {
        User user = userMap.get(userId);

        if (user == null) {
            return Optional.empty();
        }

        Map<String, Integer> snapshot = new HashMap<>();

        for (String fileName : user.files) {
            File file = fileMap.get(fileName);

            snapshot.put(fileName, file.size);
        }

        backups.put(userId, snapshot);

        return Optional.of(snapshot.size());
    }

    public Optional<Integer> restoreUser(String userId) {
        User user = userMap.get(userId);

        if (user == null) {
            return Optional.empty();
        }

        // Delete all current files.
        // Iterate over a copy to avoid ConcurrentModificationException.
        for (String fileName : new HashSet<>(user.files)) {
            deleteFile(fileName);
        }

        Map<String, Integer> snapshot = backups.get(userId);

        if (snapshot == null) {
            return Optional.of(0);
        }

        int restored = 0;

        // Restore files using saved names and sizes.
        for (Map.Entry<String, Integer> entry : snapshot.entrySet()) {

            String fileName = entry.getKey();
            int size = entry.getValue();

            // addFileBy handles ownership conflicts
            // and remaining capacity automatically.
            if (addFileBy(userId, fileName, size).isPresent()) {
                restored++;
            }
        }

        return Optional.of(restored);
    }
}
public class Main {
    public static void main(String[] args) {

    }
}
