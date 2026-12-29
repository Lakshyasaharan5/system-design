
import java.util.*;

/*
 * Bounded IPv4 Filter
 *
 * Implement an IPv4 address pool that can store a maximum
 * of 128 unique IP addresses.
 *
 * Initially, the pool is empty.
 *
 * Given two arrays, operations[] and addresses[],
 * process each operation in sequential order.
 *
 * Supported operations:
 *
 * add_ip:
 *     Insert the specified IP address into the pool.
 *     Ignore duplicate addresses.
 *     Reject new addresses when capacity is exhausted.
 *     Existing addresses must not be evicted.
 *
 * remove_ip:
 *     Delete the specified address if present.
 *     Otherwise, do nothing.
 *
 * check_ip:
 *     Return true if the address exists, false otherwise.
 *
 * Only check_ip operations contribute to the result.
 *
 * --------------------------------------------------
 * Example 1:
 *
 * operations = ["check_ip", "add_ip", "check_ip",
 *               "add_ip", "remove_ip", "check_ip"]
 *
 * addresses = ["10.0.0.1", "10.0.0.1", "10.0.0.1",
 *              "10.0.0.1", "10.0.0.1", "10.0.0.1"]
 *
 * Output: [false, true, false]
 *
 * --------------------------------------------------
 * Example 2:
 *
 * operations = ["add_ip", "add_ip", "remove_ip",
 *               "check_ip", "check_ip", "check_ip"]
 *
 * addresses = ["0.0.0.0", "255.255.255.255", "128.0.0.0",
 *              "255.255.255.255", "128.0.0.0", "0.0.0.0"]
 *
 * Output: [true, false, true]
 *
 * --------------------------------------------------
 * Example 3:
 *
 * operations = ["add_ip", "remove_ip"]
 * addresses = ["192.168.1.1", "192.168.1.1"]
 *
 * Output: []
 *
 * --------------------------------------------------
 * Constraints:
 *
 * - 0 <= operations.length <= 10000
 * - operations.length == addresses.length
 * - All operations and IPv4 addresses are valid.
 * - Each IPv4 address has four components (0-255).
 * - Components have no unnecessary leading zeros.
 * - Maximum pool capacity: 128 unique addresses.
 * - Only exact address matching is supported.
 *
 * Consider memory consumption as well as runtime.
 * Any data structure is permitted.
 *
 */

public class Main {

    private static int encodeIp(String ip) {
        String[] parts = ip.split("\\.");
        int x = 0;

        for (String part : parts) {
            x = (x << 8) | Integer.parseInt(part);
        }

        return x;
    }

    public static boolean[] processIpOperations(
            String[] operations, String[] addresses) {

        int capacity = 128;
        int[] pool = new int[capacity];
        int size = 0;

        int count = 0;
        for (String op : operations) {
            if (op.equals("check_ip")) {
                count++;
            }
        }

        boolean[] res = new boolean[count];
        int idx = 0;

        for (int i = 0; i < operations.length; i++) {
            String op = operations[i];
            int ip = encodeIp(addresses[i]);

            int pos = -1;

            for (int j = 0; j < size; j++) {
                if (pool[j] == ip) {
                    pos = j;
                    break;
                }
            }

            switch (op) {
                case "add_ip":
                    if (pos == -1 && size < capacity) {
                        pool[size] = ip;
                        size++;
                    }
                    break;

                case "remove_ip":
                    if (pos != -1) {
                        pool[pos] = pool[size - 1];
                        size--;
                    }
                    break;

                case "check_ip":
                    res[idx++] = pos != -1;
                    break;
            }
        }

        return res;
    }
    public static void main(String[] args) {

        // Test Case 1: Duplicate insertion
        test(
                new String[]{
                        "check_ip", "add_ip", "check_ip",
                        "add_ip", "remove_ip", "check_ip"
                },
                new String[]{
                        "10.0.0.1", "10.0.0.1", "10.0.0.1",
                        "10.0.0.1", "10.0.0.1", "10.0.0.1"
                },
                new boolean[]{false, true, false}
        );

        // Test Case 2: IPv4 boundary values
        test(
                new String[]{
                        "add_ip", "add_ip", "remove_ip",
                        "check_ip", "check_ip", "check_ip"
                },
                new String[]{
                        "0.0.0.0",
                        "255.255.255.255",
                        "128.0.0.0",
                        "255.255.255.255",
                        "128.0.0.0",
                        "0.0.0.0"
                },
                new boolean[]{true, false, true}
        );

        // Test Case 3: No check operations
        test(
                new String[]{"add_ip", "remove_ip"},
                new String[]{"192.168.1.1", "192.168.1.1"},
                new boolean[]{}
        );

        // Test Case 4: Empty input
        test(
                new String[]{},
                new String[]{},
                new boolean[]{}
        );

        // Test Case 5: Similar but different addresses
        test(
                new String[]{
                        "add_ip", "check_ip", "check_ip",
                        "remove_ip", "check_ip"
                },
                new String[]{
                        "192.168.1.1", "192.168.1.10",
                        "192.168.1.1", "192.168.1.10",
                        "192.168.1.1"
                },
                new boolean[]{false, true, true}
        );

        // Test Case 6: Capacity limit and slot reuse
        List<String> ops = new ArrayList<>();
        List<String> ips = new ArrayList<>();

        // Fill the pool with 128 unique addresses
        for (int i = 0; i < 128; i++) {
            ops.add("add_ip");
            ips.add("10.0.0." + i);
        }

        // Try adding a 129th address
        ops.add("add_ip");
        ips.add("10.0.0.128");

        ops.add("check_ip");
        ips.add("10.0.0.128");

        // Verify existing address was not evicted
        ops.add("check_ip");
        ips.add("10.0.0.0");

        // Free one slot
        ops.add("remove_ip");
        ips.add("10.0.0.0");

        // Retry insertion
        ops.add("add_ip");
        ips.add("10.0.0.128");

        ops.add("check_ip");
        ips.add("10.0.0.128");

        ops.add("check_ip");
        ips.add("10.0.0.0");

        test(
                ops.toArray(new String[0]),
                ips.toArray(new String[0]),
                new boolean[]{false, true, true, false}
        );
    }

    private static void test(
            String[] operations,
            String[] addresses,
            boolean[] expected) {

        boolean[] actual = processIpOperations(
                operations, addresses
        );

        if (Arrays.equals(actual, expected)) {
            System.out.println("PASSED");
        } else {
            System.out.println("FAILED");
            System.out.println("Expected: " + Arrays.toString(expected));
            System.out.println("Actual:   " + Arrays.toString(actual));
        }

        System.out.println("--------------------");
    }
}

