import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.lang.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/*
    lower, higher, ceiling, floor
    ceilingEntry, floorEntry

    a : {b : e, d : c}

    Record:
        value, timestamp, expireAt, preservedRemainingTime

    key:
        record1  9,  11  remaining=3
        record2  10, ~   remaining=3
        record3  5,  7

        backup timestamp = 8
        time restore = 10, current=16

    backup -> <Integer, <String, Record>>    timestamp : map

 */
class InMemoryDB {

    private class Record {
        String value;
        int timestamp;
        int expireAt;
        int preservedRemainingTime = -1;
        Record(String v, int t, int ttl) {
            this.value = v;
            this.timestamp = t;
            this.expireAt = ((ttl == -1 || t == -1) ? Integer.MAX_VALUE : t + ttl);
        }
    }

    Map<String, TreeMap<String, Record>> db = new HashMap<>();
    TreeMap<Integer, Map<String, TreeMap<String, Record>>> backups = new TreeMap<>();
    public InMemoryDB() {}

    public int backup(int timestamp) {
        Map<String, TreeMap<String, Record>> backup = new HashMap<>();
        for (String key : db.keySet()) {
            TreeMap<String, Record> backupInternalMap = backup.computeIfAbsent(key, k -> new TreeMap<>());
            Map<String, Record> internalMap = db.get(key);
            Iterator<Map.Entry<String, Record>> it = internalMap.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<String, Record> entry = it.next();
                Record record = entry.getValue();
                if (record.expireAt <= timestamp) {
                    it.remove();
                    continue;
                }
                Record backupRecord = new Record(record.value, record.timestamp, record.expireAt);
                if (record.expireAt != Integer.MAX_VALUE){
                    backupRecord.preservedRemainingTime = record.expireAt - timestamp;
                }
                backupInternalMap.put(entry.getKey(), backupRecord);
            }
            if (internalMap.size() == 0) {
                backup.remove(key);
            }
        }
        backups.put(timestamp, backup);
        return backup.size();
    }

    public void restore(int timestamp, int timestampToRestore) {
        db.clear();
        Map<String, TreeMap<String, Record>> backupMap = backups.get(backups.floorKey(timestampToRestore));
        for (String key : backupMap.keySet()) {
            TreeMap<String, Record> internalMap = db.computeIfAbsent(key, k -> new TreeMap<>());
            for (Map.Entry<String, Record> backupInternalEntry : backupMap.get(key).entrySet()) {
                Record backupRecord = backupInternalEntry.getValue();
                internalMap.put(backupInternalEntry.getKey(), new Record(backupRecord.value, timestamp, backupRecord.preservedRemainingTime));
            }
        }
    }

    public void set(String key, String field, String value) {
        setAtWithTtl(key, field, value, -1, -1);
    }

    public void setAt(String key, String field, String value, int timestamp) {
        setAtWithTtl(key, field, value, timestamp, -1);
    }

    public void setAtWithTtl(String key, String field, String value, int timestamp, int ttl) {
        db.computeIfAbsent(key, k -> new TreeMap<>()).put(field, new Record(value, timestamp, ttl));
    }

    public Optional<String> get(String key, String field) {
        return getAt(key, field, -1);
    }

    public Optional<String> getAt(String key, String field, int timestamp) {
        if (!db.containsKey(key)) {
            return Optional.empty();
        }
        Map<String, Record> records = db.get(key);
        if (!records.containsKey(field)) {
            return Optional.empty();
        }
        Record record = records.get(field);
        if (record.expireAt <= timestamp) { //  already expired
            records.remove(field);
            if (records.size() == 0) {
                db.remove(key);
            }
            return Optional.empty();
        }
        return Optional.of(record.value);
    }

    public boolean delete(String key, String field) {
        return deleteAt(key, field, -1);
    }

    public boolean deleteAt(String key, String field, int timestamp) {
        if (!db.containsKey(key)) {
            return false;
        }
        Map<String, Record> records = db.get(key);
        if (!records.containsKey(field)) {
            return false;
        }
        Record record = records.get(field);
        records.remove(field);
        if (records.size() == 0) {
            db.remove(key);
        }
        if (record.expireAt <= timestamp) { //  already expired
            return false;
        }
        return true;
    }

    public List<String> scan(String key) {
        return scanByPrefix(key, "");
    }

    public List<String> scanByPrefix(String key, String prefix) {
        return scanByPrefixAt(key, prefix, -1);
    }

    public List<String> scanAt(String key, int timestamp) {
        return scanByPrefixAt(key, "", timestamp);
    }

    public List<String> scanByPrefixAt(String key, String prefix, int timestamp) {
        List<String> res = new ArrayList<>();
        if (!db.containsKey(key)) {
            return res;
        }
        Map<String, Record> records = db.get(key);
        Iterator<Map.Entry<String, Record>> it = records.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Record> entry = it.next();
            String field = entry.getKey();
            Record record = entry.getValue();
            if (record.expireAt <= timestamp) {
                it.remove();
                continue;
            }
            if (field.startsWith(prefix)) {
                res.add(field + "(" + record.value + ")");
            }
        }
        return res;
    }
}

public class Main {

    private static int passed = 0;
    private static int failed = 0;

    private static void assertEquals(String test, Object expected, Object actual) {
        if (Objects.equals(expected, actual)) {
            passed++;
            System.out.println("PASS: " + test);
        } else {
            failed++;
            System.out.println("FAIL: " + test);
            System.out.println("    Expected: " + expected);
            System.out.println("    Actual:   " + actual);
        }
    }

    public static void main(String[] args) {

            // Test 1: Basic backup and restore
            {
                InMemoryDB db = new InMemoryDB();

                db.setAt("A", "B", "original", 1);

                assertEquals("1.1 Backup count",
                        1, db.backup(2));

                db.setAt("A", "B", "updated", 3);
                db.setAt("A", "C", "new", 4);

                db.restore(5, 2);

                assertEquals("1.2 Original value restored",
                        Optional.of("original"), db.getAt("A", "B", 6));

                assertEquals("1.3 New field removed",
                        Optional.empty(), db.getAt("A", "C", 7));
            }


            // Test 2: Remaining TTL after restoration
            {
                InMemoryDB db = new InMemoryDB();

                db.setAtWithTtl("A", "B", "hello", 1, 10);

                // Original expiration: 11
                // Remaining TTL at backup: 6
                assertEquals("2.1 Backup count",
                        1, db.backup(5));

                db.restore(20, 5);

                // New expiration: 20 + 6 = 26
                assertEquals("2.2 Active after restore",
                        Optional.of("hello"), db.getAt("A", "B", 21));

                assertEquals("2.3 Just before expiration",
                        Optional.of("hello"), db.getAt("A", "B", 25));

                assertEquals("2.4 Exact expiration",
                        Optional.empty(), db.getAt("A", "B", 26));
            }


            // Test 3: Restore closest earlier backup
            {
                InMemoryDB db = new InMemoryDB();

                db.setAt("A", "B", "v1", 1);
                db.backup(3);

                db.setAt("A", "B", "v2", 5);
                db.backup(7);

                db.setAt("A", "B", "v3", 9);
                db.backup(11);

                db.restore(15, 10);

                assertEquals("3.1 Closest earlier backup",
                        Optional.of("v2"), db.getAt("A", "B", 16));

                db.restore(17, 11);

                assertEquals("3.2 Exact backup timestamp",
                        Optional.of("v3"), db.getAt("A", "B", 18));

                db.restore(19, 100);

                assertEquals("3.3 Latest available backup",
                        Optional.of("v3"), db.getAt("A", "B", 20));
            }


            // Test 4: Expired fields excluded from backup
            {
                InMemoryDB db = new InMemoryDB();

                db.setAtWithTtl("A", "B", "expired", 1, 4);
                db.setAt("A", "C", "permanent", 2);
                db.setAtWithTtl("X", "Y", "expired", 3, 2);

                assertEquals("4.1 Only non-empty active records counted",
                        1, db.backup(5));

                db.restore(10, 5);

                assertEquals("4.2 Expired field not restored",
                        Optional.empty(), db.getAt("A", "B", 11));

                assertEquals("4.3 Permanent field restored",
                        Optional.of("permanent"), db.getAt("A", "C", 12));

                assertEquals("4.4 Fully expired record not restored",
                        List.of(), db.scanAt("X", 13));
            }


            // Test 5: Backup isolation from database modifications
            {
                InMemoryDB db = new InMemoryDB();

                db.setAt("A", "B", "original", 1);
                db.setAt("A", "C", "another", 2);
                db.backup(3);

                db.setAt("A", "B", "modified", 4);
                db.deleteAt("A", "C", 5);
                db.setAt("A", "D", "new", 6);

                db.restore(7, 3);

                assertEquals("5.1 Backup unaffected by modifications",
                        List.of("B(original)", "C(another)"),
                        db.scanAt("A", 8));
            }


            // Test 6: Restore the same backup multiple times
            {
                InMemoryDB db = new InMemoryDB();

                db.setAtWithTtl("A", "B", "hello", 1, 10);
                db.backup(5);

                // Remaining TTL: 6
                db.restore(10, 5);

                assertEquals("6.1 First restoration",
                        Optional.of("hello"), db.getAt("A", "B", 15));

                assertEquals("6.2 First expiration",
                        Optional.empty(), db.getAt("A", "B", 16));

                db.restore(20, 5);

                assertEquals("6.3 Second restoration",
                        Optional.of("hello"), db.getAt("A", "B", 21));

                assertEquals("6.4 Original remaining TTL preserved",
                        Optional.of("hello"), db.getAt("A", "B", 25));

                assertEquals("6.5 Second expiration",
                        Optional.empty(), db.getAt("A", "B", 26));
            }


            // Test 7: Permanent fields remain permanent
            {
                InMemoryDB db = new InMemoryDB();

                db.setAt("A", "B", "permanent", 1);
                db.backup(5);

                db.restore(100, 5);

                assertEquals("7.1 Permanent field after restore",
                        Optional.of("permanent"), db.getAt("A", "B", 101));

                assertEquals("7.2 Permanent field much later",
                        Optional.of("permanent"),
                        db.getAt("A", "B", 1000000));
            }


            // Test 8: Empty database backup
            {
                InMemoryDB db = new InMemoryDB();

                assertEquals("8.1 Empty database backup",
                        0, db.backup(1));

                db.setAt("A", "B", "hello", 2);

                db.restore(3, 1);

                assertEquals("8.2 Restore empty database",
                        List.of(), db.scanAt("A", 4));
            }


            // Test 9: Backup count is records, not fields
            {
                InMemoryDB db = new InMemoryDB();

                db.setAt("A", "B", "1", 1);
                db.setAt("A", "C", "2", 2);
                db.setAt("A", "D", "3", 3);
                db.setAt("X", "Y", "4", 4);
                db.setAt("Z", "W", "5", 5);

                db.deleteAt("Z", "W", 6);

                assertEquals("9.1 Count non-empty records only",
                        2, db.backup(7));
            }


            // Test 10: Backup after restoration
            {
                InMemoryDB db = new InMemoryDB();

                db.setAtWithTtl("A", "B", "hello", 1, 20);

                // Remaining TTL: 15
                db.backup(6);

                // New expiration: 45
                db.restore(30, 6);

                // Remaining TTL: 10
                db.backup(35);

                // New expiration: 60
                db.restore(50, 35);

                assertEquals("10.1 Active after chained restoration",
                        Optional.of("hello"), db.getAt("A", "B", 51));

                assertEquals("10.2 Just before expiration",
                        Optional.of("hello"), db.getAt("A", "B", 59));

                assertEquals("10.3 Exact expiration",
                        Optional.empty(), db.getAt("A", "B", 60));
            }


            // Test 11: Mixed TTLs and prefix scanning after restore
            {
                InMemoryDB db = new InMemoryDB();

                db.setAtWithTtl("A", "BC", "E", 1, 10);
                db.setAtWithTtl("A", "BD", "F", 2, 20);
                db.setAt("A", "AA", "G", 3);

                db.backup(5);
                db.restore(20, 5);

                // BC expires at 26
                // BD expires at 37
                // AA never expires

                assertEquals("11.1 Sorted scan after restore",
                        List.of("AA(G)", "BC(E)", "BD(F)"),
                        db.scanAt("A", 21));

                assertEquals("11.2 Prefix scan after restore",
                        List.of("BC(E)", "BD(F)"),
                        db.scanByPrefixAt("A", "B", 22));

                assertEquals("11.3 First field expires",
                        List.of("BD(F)"),
                        db.scanByPrefixAt("A", "B", 26));

                assertEquals("11.4 Second field expires",
                        List.of("AA(G)"),
                        db.scanAt("A", 37));
            }


            // Test 12: Modifications after restore must not corrupt backup
            {
                InMemoryDB db = new InMemoryDB();

                db.setAt("A", "B", "original", 1);
                db.setAt("A", "C", "original2", 2);
                db.backup(3);

                db.restore(10, 3);

                db.setAt("A", "B", "modified", 11);
                db.deleteAt("A", "C", 12);
                db.setAt("X", "Y", "new", 13);

                db.restore(20, 3);

                assertEquals("12.1 Backup still intact",
                        List.of("B(original)", "C(original2)"),
                        db.scanAt("A", 21));

                assertEquals("12.2 Extra record removed",
                        List.of(), db.scanAt("X", 22));
            }


            System.out.println("\n========================");
            System.out.println("Total:  " + (passed + failed));
            System.out.println("Passed: " + passed);
            System.out.println("Failed: " + failed);
            System.out.println("========================");

        if (failed > 0) {
            throw new AssertionError(failed + " test(s) failed");
        }
    }
}
