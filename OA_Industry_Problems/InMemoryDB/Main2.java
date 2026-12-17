import java.util.*;

class InMemoryDB {

    private static final long NO_EXPIRY = Long.MAX_VALUE;

    private static class Record {
        final String value;
        final long expireAt;

        Record(String value, long expireAt) {
            this.value = value;
            this.expireAt = expireAt;
        }

        boolean isExpired(int timestamp) {
            return expireAt <= timestamp;
        }
    }

    private static class BackupRecord {
        final String value;
        final long remainingTtl;

        BackupRecord(String value, long remainingTtl) {
            this.value = value;
            this.remainingTtl = remainingTtl;
        }
    }

    private final Map<String, TreeMap<String, Record>> db =
            new HashMap<>();

    private final TreeMap<Integer, Map<String, TreeMap<String, BackupRecord>>> backups =
            new TreeMap<>();


    // =========================
    // LEVEL 1: Basic Operations
    // =========================

    public void set(String key, String field, String value) {
        setAtWithTtl(key, field, value, -1, -1);
    }

    public Optional<String> get(String key, String field) {
        return getAt(key, field, -1);
    }

    public boolean delete(String key, String field) {
        return deleteAt(key, field, -1);
    }


    // =========================
    // LEVEL 2: Scanning
    // =========================

    public List<String> scan(String key) {
        return scanByPrefix(key, "");
    }

    public List<String> scanByPrefix(String key, String prefix) {
        return scanByPrefixAt(key, prefix, -1);
    }


    // =========================
    // LEVEL 3: Timestamp and TTL
    // =========================

    public void setAt(String key, String field,
                      String value, int timestamp) {

        setAtWithTtl(key, field, value, timestamp, -1);
    }

    public void setAtWithTtl(String key, String field,
                             String value, int timestamp, int ttl) {

        long expireAt = ttl == -1
                ? NO_EXPIRY
                : (long) timestamp + ttl;

        db.computeIfAbsent(key, k -> new TreeMap<>())
                .put(field, new Record(value, expireAt));
    }

    public Optional<String> getAt(String key, String field,
                                  int timestamp) {

        Map<String, Record> records = db.get(key);

        if (records == null) return Optional.empty();

        Record record = records.get(field);

        if (record == null) return Optional.empty();

        if (record.isExpired(timestamp)) {
            records.remove(field);

            if (records.isEmpty()) {
                db.remove(key);
            }

            return Optional.empty();
        }

        return Optional.of(record.value);
    }

    public boolean deleteAt(String key, String field,
                            int timestamp) {

        Map<String, Record> records = db.get(key);

        if (records == null) return false;

        Record record = records.remove(field);

        if (records.isEmpty()) {
            db.remove(key);
        }

        return record != null && !record.isExpired(timestamp);
    }

    public List<String> scanAt(String key, int timestamp) {
        return scanByPrefixAt(key, "", timestamp);
    }

    public List<String> scanByPrefixAt(String key, String prefix,
                                       int timestamp) {

        List<String> result = new ArrayList<>();
        Map<String, Record> records = db.get(key);

        if (records == null) return result;

        Iterator<Map.Entry<String, Record>> it =
                records.entrySet().iterator();

        while (it.hasNext()) {
            var entry = it.next();

            String field = entry.getKey();
            Record record = entry.getValue();

            if (record.isExpired(timestamp)) {
                it.remove();
                continue;
            }

            if (field.startsWith(prefix)) {
                result.add(field + "(" + record.value + ")");
            }
        }

        if (records.isEmpty()) {
            db.remove(key);
        }

        return result;
    }


    // =========================
    // LEVEL 4: Backup and Restore
    // =========================

    public int backup(int timestamp) {

        Map<String, TreeMap<String, BackupRecord>> snapshot =
                new HashMap<>();

        var outerIterator = db.entrySet().iterator();

        while (outerIterator.hasNext()) {

            var outerEntry = outerIterator.next();

            String key = outerEntry.getKey();
            TreeMap<String, Record> records = outerEntry.getValue();

            TreeMap<String, BackupRecord> backupRecords =
                    new TreeMap<>();

            var innerIterator = records.entrySet().iterator();

            while (innerIterator.hasNext()) {

                var entry = innerIterator.next();
                Record record = entry.getValue();

                if (record.isExpired(timestamp)) {
                    innerIterator.remove();
                    continue;
                }

                long remainingTtl = record.expireAt == NO_EXPIRY
                        ? NO_EXPIRY
                        : record.expireAt - timestamp;

                backupRecords.put(
                        entry.getKey(),
                        new BackupRecord(record.value, remainingTtl)
                );
            }

            if (records.isEmpty()) {
                outerIterator.remove();
            } else {
                snapshot.put(key, backupRecords);
            }
        }

        backups.put(timestamp, snapshot);

        return snapshot.size();
    }

    public void restore(int timestamp, int timestampToRestore) {

        var snapshot =
                backups.floorEntry(timestampToRestore).getValue();

        db.clear();

        for (var outerEntry : snapshot.entrySet()) {

            TreeMap<String, Record> records = new TreeMap<>();

            for (var entry : outerEntry.getValue().entrySet()) {

                BackupRecord backupRecord = entry.getValue();

                long expireAt =
                        backupRecord.remainingTtl == NO_EXPIRY
                        ? NO_EXPIRY
                        : timestamp + backupRecord.remainingTtl;

                records.put(
                        entry.getKey(),
                        new Record(backupRecord.value, expireAt)
                );
            }

            db.put(outerEntry.getKey(), records);
        }
    }
}
