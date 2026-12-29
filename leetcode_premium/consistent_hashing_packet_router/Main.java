
import java.util.*;

/*
 * Consistent-Hash Packet Router
 *
 * Implement a network router that assigns incoming packets
 * to active servers using consistent hashing.
 *
 * Routing must be deterministic, with minimal reassignment
 * when servers are added or removed.
 *
 * Hash Function:
 *
 * Start with x = 0.
 * For each character c in a server or packet ID:
 *
 *     x = (x * 31 + ASCII(c)) % 1000000007
 *
 * The result represents its position on a circular ring.
 *
 * Routing Rules:
 *
 * Select the active server at the packet's position or
 * the nearest clockwise position, wrapping around if needed.
 *
 * Operations:
 *
 * ADD    - Activate the specified server.
 * REMOVE - Deactivate the specified server.
 * ROUTE  - Determine the packet's destination server.
 *
 * Execute operations sequentially, pairing each operation
 * with the corresponding entry in values.
 *
 * Return destinations for ROUTE operations only.
 *
 * --------------------------------------------------
 * Example 1:
 *
 * servers = ["server1", "server2", "server3"]
 *
 * operations = ["ROUTE", "ROUTE", "ROUTE"]
 *
 * values = [
 *     "192.168.1.1:8080",
 *     "10.0.0.5:8080",
 *     "192.168.1.1:8080"
 * ]
 *
 * Output: ["server1", "server1", "server1"]
 *
 * --------------------------------------------------
 * Example 2:
 *
 * servers = ["a", "z"]
 * operations = ["ROUTE", "ADD", "ROUTE", "REMOVE", "ROUTE"]
 * values = ["1.1.1.1:1", "0", "1.1.1.1:1", "0", "1.1.1.1:1"]
 *
 * Output: ["a", "0", "a"]
 *
 * --------------------------------------------------
 * Constraints:
 *
 * - 1 <= servers.length <= 1000
 * - 1 <= operations.length <= 2000
 * - operations.length == values.length
 * - At least one ROUTE operation exists.
 * - Server IDs contain 1-20 lowercase letters, digits or hyphens.
 * - Packet IDs use IPv4:port notation.
 * - IPv4 components: 0-255; ports: 0-65535.
 * - Numeric components have no leading zeros.
 * - Initial server IDs are unique.
 * - Distinct server IDs never share hash positions.
 * - ADD targets an inactive server.
 * - REMOVE targets an active server.
 * - ROUTE always has at least one available server.
 *
 */

/*
    hash the servers and put them into treemap
    get ceiling value of hash(ip) from the treemap
    if too high then wrap to first value of treemap

    servers = ["origin","storage","backend"]
    operations = ["ROUTE","ADD","ROUTE","ROUTE","REMOVE","ROUTE","ROUTE","ROUTE"]
    values = ["10.0.0.5:8080","frontend","10.0.0.5:8080","10.0.0.1:80","storage","10.0.0.1:80","172.16.0.9:22","8.8.8.8:53"]
    return = ["backend","frontend","storage","frontend","origin","origin"]

    "123123" : origin
    "353434" : storage
    "898394" : backend


 */
public class Main {

    private static long hash(String val) {
        long x = 0;
        for (char ch : val.toCharArray()) {
            x = (x * 31 + (int)ch) % 1000000007;
        }
        return x;
    }

    public static String[] routePackets(String[] servers, String[] operations, String[] values) {
        TreeMap<Long, String> ring = new TreeMap<>();
        for (String server : servers) {
            ring.put(hash(server), server);
        }
        List<String> resList = new ArrayList<>();
        for (int i = 0; i < operations.length; i++) {
            String op = operations[i];
            String val = values[i];
            if (op.equals("ADD")) {
                ring.put(hash(val), val);
            } else if (op.equals("REMOVE")) {
                ring.remove(hash(val));
            } else { // ROUTING
                long hash = hash(val);
                Map.Entry<Long, String> ceil = ring.ceilingEntry(hash);
                if (ceil == null) {
                    resList.add(ring.firstEntry().getValue());
                } else {
                    resList.add(ceil.getValue());
                }
            }
        }

        return resList.toArray(new String[0]);
    }

    public static void main(String[] args) {
        
        // Test Case 1: Repeated packets
        test(
                new String[]{"server1", "server2", "server3"},
                new String[]{"ROUTE", "ROUTE", "ROUTE"},
                new String[]{
                        "192.168.1.1:8080",
                        "10.0.0.5:8080",
                        "192.168.1.1:8080"
                },
                new String[]{"server1", "server1", "server1"}
        );

        // Test Case 2: Adding and removing servers
        test(
                new String[]{"origin", "storage", "backend"},
                new String[]{
                        "ROUTE", "ADD", "ROUTE", "ROUTE",
                        "REMOVE", "ROUTE", "ROUTE", "ROUTE"
                },
                new String[]{
                        "10.0.0.5:8080",
                        "frontend",
                        "10.0.0.5:8080",
                        "10.0.0.1:80",
                        "storage",
                        "10.0.0.1:80",
                        "172.16.0.9:22",
                        "8.8.8.8:53"
                },
                new String[]{
                        "backend", "frontend", "storage",
                        "frontend", "origin", "origin"
                }
        );

        // Test Case 3: Equal hash positions
        test(
                new String[]{"origin", "edge-01affqrm"},
                new String[]{"ROUTE", "REMOVE", "ROUTE"},
                new String[]{
                        "10.0.0.1:80",
                        "edge-01affqrm",
                        "10.0.0.1:80"
                },
                new String[]{"edge-01affqrm", "origin"}
        );

        // Test Case 4: Single server
        test(
                new String[]{"server1"},
                new String[]{"ROUTE", "ROUTE"},
                new String[]{"127.0.0.1:80", "8.8.8.8:53"},
                new String[]{"server1", "server1"}
        );

        // Test Case 5: Remove and re-add a server
        test(
                new String[]{"server1", "server2"},
                new String[]{"ROUTE", "REMOVE", "ROUTE", "ADD", "ROUTE"},
                new String[]{
                        "10.0.0.5:8080",
                        "server1",
                        "10.0.0.5:8080",
                        "server1",
                        "10.0.0.5:8080"
                },
                new String[]{"server1", "server2", "server1"}
        );
    }

    private static void test(
            String[] servers,
            String[] operations,
            String[] values,
            String[] expected) {

        String[] actual = routePackets(servers, operations, values);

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

