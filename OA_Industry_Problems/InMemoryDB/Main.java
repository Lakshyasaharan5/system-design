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
        value, timestamp, expireAt

    key:
        record1  9, 11
        record2  10, -1
        record3  5, 7

 */
class InMemoryDB {

    private class Record {
        String value;
        int timestamp;
        int expireAt;
        Record(String v, int t, int ttl) {
            this.value = v;
            this.timestamp = t;
            this.expireAt = ((ttl == -1 || t == -1) ? Integer.MAX_VALUE : t + ttl);
        }
    }

    Map<String, Map<String, Record>> db = new HashMap<>();
    public InMemoryDB() {}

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
        InMemoryDB db = new InMemoryDB();

        // Test 1: Basic TTL expiration
        db.setAtWithTtl("A", "B", "hello", 1, 10);

        assertEquals("1.1 Before expiration",
                Optional.of("hello"), db.getAt("A", "B", 5));

        assertEquals("1.2 Just before expiration",
                Optional.of("hello"), db.getAt("A", "B", 10));

        assertEquals("1.3 Exact expiration",
                Optional.empty(), db.getAt("A", "B", 11));


        // Test 2: Overwriting TTL
        db.setAtWithTtl("A", "B", "old", 12, 5);
        db.setAtWithTtl("A", "B", "new", 14, 10);

        assertEquals("2.1 Overwritten TTL active",
                Optional.of("new"), db.getAt("A", "B", 18));

        assertEquals("2.2 Overwritten TTL expired",
                Optional.empty(), db.getAt("A", "B", 24));


        // Test 3: Overwriting TTL with a permanent value
        db.setAtWithTtl("A", "B", "temp", 25, 5);
        db.setAt("A", "B", "permanent", 27);

        assertEquals("3.1 TTL replaced by permanent value",
                Optional.of("permanent"), db.getAt("A", "B", 35));


        // Test 4: Overwriting a permanent value with TTL
        db.setAt("A", "C", "permanent", 36);
        db.setAtWithTtl("A", "C", "temp", 37, 5);

        assertEquals("4.1 Permanent replaced by active TTL",
                Optional.of("temp"), db.getAt("A", "C", 41));

        assertEquals("4.2 Permanent replaced by expired TTL",
                Optional.empty(), db.getAt("A", "C", 42));


        // Test 5: Deleting an active field
        db.setAtWithTtl("X", "Y", "value", 43, 10);

        assertEquals("5.1 Delete active field",
                true, db.deleteAt("X", "Y", 44));

        assertEquals("5.2 Get deleted field",
                Optional.empty(), db.getAt("X", "Y", 45));


        // Test 6: Deleting an expired field
        db.setAtWithTtl("X", "Y", "value", 46, 5);

        assertEquals("6.1 Delete expired field",
                false, db.deleteAt("X", "Y", 51));


        // Test 7: Scan with mixed TTLs
        db.setAtWithTtl("R", "BC", "E", 52, 10);
        db.setAtWithTtl("R", "BD", "F", 53, 20);
        db.setAt("R", "AA", "G", 54);

        assertEquals("7.1 Scan all active fields",
                List.of("AA(G)", "BC(E)", "BD(F)"),
                db.scanAt("R", 55));

        assertEquals("7.2 Scan active fields by prefix",
                List.of("BC(E)", "BD(F)"),
                db.scanByPrefixAt("R", "B", 56));

        assertEquals("7.3 Scan after first expiration",
                List.of("AA(G)", "BD(F)"),
                db.scanAt("R", 62));

        assertEquals("7.4 Scan prefix after expiration",
                List.of(),
                db.scanByPrefixAt("R", "B", 73));

        assertEquals("7.5 Scan remaining permanent field",
                List.of("AA(G)"),
                db.scanAt("R", 74));


        // Test 8: Nonexistent records and fields
        assertEquals("8.1 Get nonexistent record",
                Optional.empty(), db.getAt("Z", "X", 75));

        assertEquals("8.2 Delete nonexistent record",
                false, db.deleteAt("Z", "X", 76));

        assertEquals("8.3 Scan nonexistent record",
                List.of(), db.scanAt("Z", 77));

        assertEquals("8.4 Scan nonexistent record by prefix",
                List.of(), db.scanByPrefixAt("Z", "A", 78));


        // Test 9: Recreating an expired field
        db.setAtWithTtl("P", "Q", "old", 79, 5);
        db.setAt("P", "Q", "new", 85);

        assertEquals("9.1 Recreate expired field",
                Optional.of("new"), db.getAt("P", "Q", 100));


        // Test 10: Independent fields in the same record
        db.setAtWithTtl("M", "A", "1", 101, 5);
        db.setAtWithTtl("M", "B", "2", 102, 10);
        db.setAt("M", "C", "3", 103);

        assertEquals("10.1 All fields active",
                List.of("A(1)", "B(2)", "C(3)"),
                db.scanAt("M", 105));

        assertEquals("10.2 First field expired",
                List.of("B(2)", "C(3)"),
                db.scanAt("M", 106));

        assertEquals("10.3 Both TTL fields expired",
                List.of("C(3)"),
                db.scanAt("M", 112));


        // Test summary
        System.out.println("\n==========================");
        System.out.println("Total:  " + (passed + failed));
        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        System.out.println("==========================");

        if (failed > 0) {
            throw new AssertionError(failed + " test(s) failed");
        }
    }
}
