
import java.util.*;

/*
 * Ring Buffer Operations
 *
 * Implement a fixed-capacity ring buffer that stores integers.
 * Initially, the buffer is empty.
 *
 * Given capacity, operations[], and values[], execute each
 * operation sequentially and return its result.
 *
 * Supported operations:
 *
 * write:
 *     Insert values[i] at the end of the buffer.
 *     Return 1 if successful.
 *     Return 0 if the buffer is full.
 *     Do not overwrite existing values.
 *
 * read:
 *     Remove and return the oldest stored value.
 *     Return -1 if empty.
 *
 * peek:
 *     Return the oldest stored value without removing it.
 *     Return -1 if empty.
 *
 * size:
 *     Return the current number of stored values.
 *
 * Every operation produces exactly one result.
 * Only write operations use values[i].
 *
 * --------------------------------------------------
 * Example 1:
 *
 * capacity = 2
 * operations = ["write", "write", "write", "read",
 *               "write", "peek", "size"]
 * values = [5, 7, 9, 0, 9, 0, 0]
 *
 * Output: [1, 1, 0, 5, 1, 7, 2]
 *
 * Explanation:
 *
 * Operation    Buffer     Result
 * write 5      [5]        1
 * write 7      [5, 7]     1
 * write 9      [5, 7]     0
 * read         [7]        5
 * write 9      [7, 9]     1
 * peek         [7, 9]     7
 * size         [7, 9]     2
 *
 * --------------------------------------------------
 * Example 2:
 *
 * capacity = 3
 * operations = ["read", "peek", "size", "write",
 *               "read", "read"]
 * values = [0, 0, 0, 42, 0, 0]
 *
 * Output: [-1, -1, 0, 1, 42, -1]
 *
 * --------------------------------------------------
 * Example 3:
 *
 * capacity = 3
 * operations = ["write", "write", "write", "read",
 *               "read", "write", "write", "read",
 *               "read", "read"]
 * values = [1, 2, 3, 0, 0, 4, 5, 0, 0, 0]
 *
 * Output: [1, 1, 1, 1, 2, 1, 1, 3, 4, 5]
 *
 * --------------------------------------------------
 * Constraints:
 *
 * - 1 <= capacity <= 1000
 * - 1 <= operations.length <= 2000
 * - operations.length == values.length
 * - Operations are "write", "read", "peek", or "size".
 * - 0 <= values[i] <= 10^9
 * - values[i] == 0 for non-write operations.
 *
 */
/*
    [0 0 0] cap=3
         l
         r
    dynamic size = 3
 */
public class Main {

    public static int[] runRingBuffer2(int capacity, String[] operations, int[] values) {
        int[] ring = new int[capacity];
        int size = 0;
        int l = 0, r = 0;
        int[] res = new int[operations.length];
        for (int i = 0; i < operations.length; i++) {
            String op = operations[i];
            int val = values[i];
            switch (op) {
                case "read":
                    if (size == 0) {
                        res[i] = -1;
                    } else {
                        res[i] = ring[l];
                        l = (l + 1) % capacity;
                        size--;
                    }
                    break;
                case "write":
                    if (size == capacity) {
                        res[i] = 0;
                    } else {
                        res[i] = 1;
                        ring[r] = val;
                        r = (r + 1) % capacity;
                        size++;
                    }
                    break;
                case "peek":
                    if (size == 0) {
                        res[i] = -1;
                    } else {
                        res[i] = ring[l];
                    }
                    break;
                default:   // size
                    res[i] = size;
                    break;
            }
        }
        return res;
    }

    public static int[] runRingBuffer(int capacity, String[] operations, int[] values) {
        Deque<Integer> deque = new ArrayDeque<>();
        int[] res = new int[operations.length];
        for (int i = 0; i < operations.length; i++) {
            String op = operations[i];
            int val = values[i];
            switch (op) {
                case "read":
                    res[i] = deque.isEmpty() ? -1 : deque.pollFirst();
                    break;
                case "write":
                    if (deque.size() == capacity) {
                        res[i] = 0;
                    } else {
                        deque.offerLast(val);
                        res[i] = 1;
                    }
                    break;
                case "peek":
                    res[i] = deque.isEmpty() ? -1 : deque.peekFirst();
                    break;
                default:   // size
                    res[i] = deque.size();
                    break;
            }
        }

        return res;
    }

    public static void main(String[] args) {

        // Test Case 1: Full buffer
        test(
                2,
                new String[]{
                        "write", "write", "write", "read",
                        "write", "peek", "size"
                },
                new int[]{5, 7, 9, 0, 9, 0, 0},
                new int[]{1, 1, 0, 5, 1, 7, 2}
        );

        // Test Case 2: Empty buffer
        test(
                3,
                new String[]{
                        "read", "peek", "size",
                        "write", "read", "read"
                },
                new int[]{0, 0, 0, 42, 0, 0},
                new int[]{-1, -1, 0, 1, 42, -1}
        );

        // Test Case 3: Wraparound
        test(
                3,
                new String[]{
                        "write", "write", "write",
                        "read", "read", "write", "write",
                        "read", "read", "read"
                },
                new int[]{1, 2, 3, 0, 0, 4, 5, 0, 0, 0},
                new int[]{1, 1, 1, 1, 2, 1, 1, 3, 4, 5}
        );

        // Test Case 4: Capacity of one
        test(
                1,
                new String[]{
                        "write", "write", "peek", "size",
                        "read", "read", "write", "read"
                },
                new int[]{10, 20, 0, 0, 0, 0, 30, 0},
                new int[]{1, 0, 10, 1, 10, -1, 1, 30}
        );

        // Test Case 5: Zero as a valid value
        test(
                2,
                new String[]{
                        "write", "peek", "peek", "size",
                        "read", "size", "peek"
                },
                new int[]{0, 0, 0, 0, 0, 0, 0},
                new int[]{1, 0, 0, 1, 0, 0, -1}
        );
    }

    private static void test(
            int capacity,
            String[] operations,
            int[] values,
            int[] expected) {

        int[] actual = runRingBuffer2(
                capacity, operations, values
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

