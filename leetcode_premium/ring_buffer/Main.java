
import java.util.*;

/*
 * Three-Level Priority Task Buffer
 *
 * Design a fixed-capacity buffer for storing tasks.
 * Each task has an integer ID and a priority.
 *
 * Priority levels:
 *     1 - Highest
 *     2 - Medium
 *     3 - Lowest
 *
 * Initially, the buffer is empty.
 *
 * All three priorities must share a single array
 * with a total capacity of 'capacity' tasks.
 *
 * Do not use built-in priority queues, heaps or deques.
 *
 * Supported operations:
 *
 * push:
 *     Insert tasks[i] with priority priorities[i].
 *     Return 1 if successfully inserted.
 *     Return 0 if the buffer is full.
 *
 *     A full buffer rejects every incoming task,
 *     regardless of its priority.
 *
 * pop:
 *     Remove and return the ID of the highest-priority
 *     available task.
 *
 *     If multiple tasks have the same priority,
 *     remove the earliest inserted task (FIFO).
 *
 *     Return -1 if the buffer is empty.
 *
 * Process operations in their given order.
 * Return one integer result for each operation.
 *
 * --------------------------------------------------
 * Example 1:
 *
 * capacity = 4
 *
 * operations = ["push", "push", "push", "push",
 *               "pop", "pop", "pop", "pop", "pop"]
 *
 * tasks      = [30, 11, 25, 12, 0, 0, 0, 0, 0]
 * priorities = [3,   1,  2,  1, 0, 0, 0, 0, 0]
 *
 * Output: [1, 1, 1, 1, 11, 12, 25, 30, -1]
 *
 * Explanation:
 *
 * Priority 1: [11, 12]
 * Priority 2: [25]
 * Priority 3: [30]
 *
 * Tasks are removed in the order 11, 12, 25, 30.
 * The final pop returns -1.
 *
 * --------------------------------------------------
 * Example 2:
 *
 * capacity = 3
 *
 * operations = ["push", "push", "push", "push",
 *               "pop", "push", "pop", "pop"]
 *
 * tasks      = [7, 8, 9, 5, 0, 5, 0, 0]
 * priorities = [2, 2, 3, 1, 0, 1, 0, 0]
 *
 * Output: [1, 1, 1, 0, 7, 1, 5, 8]
 *
 * The first insertion of task 5 fails because
 * the buffer is full, despite its higher priority.
 *
 * --------------------------------------------------
 * Example 3:
 *
 * capacity = 2
 *
 * operations = ["push", "push", "pop", "push",
 *               "push", "pop", "push", "pop",
 *               "pop", "pop"]
 *
 * tasks      = [100, 200, 0, 300, 400, 0, 400, 0, 0, 0]
 * priorities = [3,     3, 0,   2,   3, 0,   3, 0, 0, 0]
 *
 * Output: [1, 1, 100, 1, 0, 300, 1, 200, 400, -1]
 *
 * --------------------------------------------------
 * Constraints:
 *
 * - 1 <= capacity <= 1000
 * - 1 <= operations.length <= 1000
 * - operations.length == tasks.length == priorities.length
 * - 0 <= tasks[i] <= 10^9
 * - Operations are either "push" or "pop".
 * - For push, priorities[i] is 1, 2 or 3.
 * - For pop, tasks[i] and priorities[i] are both 0.
 *
 */
/*
    queue[]
    q1 : []
    q2 : []

    [3 2 3 1 3]
     0 1 2 3 4

     3 : h-0-2-4-t
     2 : h-1-t
     1 : h-3-t

     [2 2 3 1 3]
      0 1 2 3 4

     Task(id, next)

     [21 2-1
 */
public class Main {

    private static class Task {
        int id;
        int next;

        Task(int id, int next) {
            this.id = id;
            this.next = next;
        }
    }

    public static int[] runPriorityBuffer2(int capacity, String[] operations, int[] tasks, int[] priorities) {
        Task[] buffer = new Task[capacity];

        int[] head = new int[4];
        int[] tail = new int[4];

        Arrays.fill(head, -1);
        Arrays.fill(tail, -1);

        // Initialize free list
        for (int i = 0; i < capacity; i++) {
            buffer[i] = new Task(0, i + 1);
        }

        buffer[capacity - 1].next = -1;

        int free = 0;
        int[] res = new int[operations.length];

        for (int i = 0; i < operations.length; i++) {
            String op = operations[i];
            int task = tasks[i];
            int priority = priorities[i];

            if (op.equals("push")) {
                if (free == -1) {
                    res[i] = 0;
                } else {
                    // Get available slot
                    int idx = free;
                    free = buffer[idx].next;

                    buffer[idx].id = task;
                    buffer[idx].next = -1;

                    // Append task
                    if (head[priority] == -1) {
                        head[priority] = idx;
                    } else {
                        buffer[tail[priority]].next = idx;
                    }

                    tail[priority] = idx;
                    res[i] = 1;
                }
            } else {
                res[i] = -1;

                for (int p = 1; p <= 3; p++) {
                    if (head[p] == -1) {
                        continue;
                    }

                    // Remove task
                    int idx = head[p];
                    res[i] = buffer[idx].id;

                    head[p] = buffer[idx].next;

                    if (head[p] == -1) {
                        tail[p] = -1;
                    }

                    // Release slot
                    buffer[idx].next = free;
                    free = idx;

                    break;
                }
            }
        }

        return res;
    }

    public static int[] runPriorityBuffer(int capacity, String[] operations, int[] tasks, int[] priorities) {
        int size = 0;
        Queue<Integer>[] buffer = new LinkedList[4];
        for (int i = 1; i <= 3; i++) {
            buffer[i] = new LinkedList<>();
        }
        int n = operations.length;
        int[] res = new int[n];
        for (int i = 0; i < n; i++) {
            String op = operations[i];
            int task = tasks[i];
            int priority = priorities[i];
            if (op.equals("push")) {
                if (size == capacity) {
                    res[i] = 0;
                } else {
                    res[i] = 1;
                    buffer[priority].offer(task);
                    size++;
                }
            } else {
                if (size == 0) {
                    res[i] = -1;
                } else {
                    for (int p = 1; p <= 3; p++) {
                        if (!buffer[p].isEmpty()) {
                            res[i] = buffer[p].poll();
                            break;
                        }
                    }
                    size--;
                }
            }
        }
        return res;
    }

    public static void main(String[] args) {

        // Test Case 1: Priority ordering and FIFO
        test(
                4,
                new String[]{
                        "push", "push", "push", "push",
                        "pop", "pop", "pop", "pop", "pop"
                },
                new int[]{30, 11, 25, 12, 0, 0, 0, 0, 0},
                new int[]{3, 1, 2, 1, 0, 0, 0, 0, 0},
                new int[]{1, 1, 1, 1, 11, 12, 25, 30, -1}
        );

        // Test Case 2: Full buffer rejects high priority
        test(
                3,
                new String[]{
                        "push", "push", "push", "push",
                        "pop", "push", "pop", "pop"
                },
                new int[]{7, 8, 9, 5, 0, 5, 0, 0},
                new int[]{2, 2, 3, 1, 0, 1, 0, 0},
                new int[]{1, 1, 1, 0, 7, 1, 5, 8}
        );

        // Test Case 3: Reusing freed capacity
        test(
                2,
                new String[]{
                        "push", "push", "pop", "push",
                        "push", "pop", "push", "pop",
                        "pop", "pop"
                },
                new int[]{100, 200, 0, 300, 400, 0, 400, 0, 0, 0},
                new int[]{3, 3, 0, 2, 3, 0, 3, 0, 0, 0},
                new int[]{1, 1, 100, 1, 0, 300, 1, 200, 400, -1}
        );

        // Test Case 4: Capacity of one
        test(
                1,
                new String[]{
                        "pop", "push", "push", "pop",
                        "push", "pop", "pop"
                },
                new int[]{0, 10, 20, 0, 30, 0, 0},
                new int[]{0, 3, 1, 0, 2, 0, 0},
                new int[]{-1, 1, 0, 10, 1, 30, -1}
        );

        // Test Case 5: Duplicate IDs and zero
        test(
                4,
                new String[]{
                        "push", "push", "push", "push",
                        "pop", "pop", "pop", "pop", "pop"
                },
                new int[]{5, 0, 5, 10, 0, 0, 0, 0, 0},
                new int[]{3, 1, 1, 2, 0, 0, 0, 0, 0},
                new int[]{1, 1, 1, 1, 0, 5, 10, 5, -1}
        );
    }

    private static void test(
            int capacity,
            String[] operations,
            int[] tasks,
            int[] priorities,
            int[] expected) {

        int[] actual = runPriorityBuffer2(
                capacity, operations, tasks, priorities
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

