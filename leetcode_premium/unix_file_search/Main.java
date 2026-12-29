
import java.util.*;

/*
 * Unix-Like File Search with Composable Filters
 *
 * Implement a file search utility over an in-memory
 * representation of a Unix-like file system.
 *
 * Each node is identified by its array index.
 *
 * Input:
 *
 * paths[i]       : Absolute canonical path of node i.
 * kinds[i]       : Type of node i.
 *                  0 = Directory
 *                  1 = Regular file
 *                  2 = Symbolic link
 * sizes[i]       : File size in bytes.
 * children[i]    : Direct children of a directory.
 * linkTargets[i] : Destination of a symbolic link.
 *                  -1 for other node types.
 *
 * Search from the given root node:
 *
 * - Explore directories and follow symbolic links.
 * - Handle cycles and avoid duplicate results.
 * - Include regular files only.
 *
 * Both filters must pass:
 *
 * 1. The filename (not the full path) must contain
 *    nameContains. Matching is case-sensitive.
 *
 * 2. File size must be >= minSize.
 *
 * Return matching canonical paths in lexicographic order.
 *
 * --------------------------------------------------
 * Example 1:
 *
 * paths = [
 *     "/",
 *     "/logs",
 *     "/logs/app.log",
 *     "/logs/app.tmp",
 *     "/latest"
 * ]
 *
 * kinds = [0, 0, 1, 1, 2]
 * sizes = [0, 0, 900, 120, 0]
 *
 * children = [
 *     [1, 4],
 *     [2, 3],
 *     [],
 *     [],
 *     []
 * ]
 *
 * linkTargets = [-1, -1, -1, -1, 1]
 *
 * root = 0
 * nameContains = ".log"
 * minSize = 500
 *
 * File system:
 *
 * /
 * ├── logs/
 * │   ├── app.log (900 bytes)
 * │   └── app.tmp (120 bytes)
 * └── latest -> /logs
 *
 * Output: ["/logs/app.log"]
 *
 * --------------------------------------------------
 * Constraints:
 *
 * - 1 <= n <= 100000
 * - All node arrays have length n.
 * - All referenced indices are valid.
 * - Paths are unique.
 * - Only directories have children.
 * - Child lists contain no duplicate indices.
 * - 0 <= sizes[i], minSize <= 10^9
 * - 0 <= nameContains.length() <= 100
 * - Every symbolic link has a valid target.
 *
 */

/*
    ["/", "/link1", "/link2", "/data.txt"]
    [0, 2, 2, 1]
    [0, 0, 0, 500]
    {{1}, {}, {}, {}},
    {-1, 2, 3, -1},
    0,
    ".txt",
    500,
    res = {"/data.txt"}

    dfs(node):
        if visited(nb): return
        mark visited
        if node is file:
            check and add
            return
        if node is link:
            dfs(link)
            return
        for nb in graph[node]:
            dfs(nb)

    Iterative:
        a---b---c
            \------d---e
        a:[b]
        b:[c,d]
        c:[]
        d:[e]
        e:[]

       stack = []
       a b c d e
 */

public class Main {

    private static void dfs(String[] paths, int[] kinds, int[] sizes, int[][] children, int[] linkTargets, int root, String nameContains, int minSize, List<String> res, boolean[] visited) {
        if (visited[root]) return;
        visited[root] = true;
        if (kinds[root] == 1) {
            String path = paths[root];
            String file = path.substring(path.lastIndexOf('/') + 1);
            if (file.indexOf(nameContains) != -1 && sizes[root] >= minSize) {
                res.add(path);
            }
            return;
        }
        if (kinds[root] == 2) {
            dfs(paths, kinds, sizes, children, linkTargets, linkTargets[root], nameContains, minSize, res, visited);
            return;
        }
        for (int nb : children[root]) {
            dfs(paths, kinds, sizes, children, linkTargets, nb, nameContains, minSize, res, visited);
        }
    }

    private static String[] iterative(String[] paths, int[] kinds, int[] sizes, int[][] children, int[] linkTargets, int root, String nameContains, int minSize) {
        List<String> res = new ArrayList<>();
        Stack<Integer> stack = new Stack<>();
        stack.push(root);
        boolean[] visited = new boolean[paths.length];
        while (!stack.isEmpty()) {
            int curr = stack.pop();
            if (visited[curr]) continue;  // to avoid recursive sym link and stack may contain same file multiple times before being marked visited
            visited[curr] = true;
            if (kinds[curr] == 0) { // directory
                for (int nb : children[curr]) {
                    if (!visited[nb])
                        stack.push(nb);
                }
            } else if (kinds[curr] == 1) { // file
                String path = paths[curr];
                String file = path.substring(path.lastIndexOf('/') + 1);
                if (file.indexOf(nameContains) != -1 && sizes[curr] >= minSize) {
                    res.add(path);
                }
            } else { // symbolic link
                if (!visited[linkTargets[curr]])
                    stack.push(linkTargets[curr]);
            }
        }
        res.sort((a, b) -> a.compareTo(b));
        return res.toArray(new String[0]);
    }

    public static String[] searchFiles(String[] paths, int[] kinds, int[] sizes, int[][] children, int[] linkTargets, int root, String nameContains, int minSize) {
        return iterative(paths, kinds, sizes, children, linkTargets, root, nameContains, minSize);
//        List<String> res = new ArrayList<>();
//        dfs(paths, kinds, sizes, children, linkTargets, root, nameContains, minSize, res, new boolean[paths.length]);
//        res.sort((a, b) -> a.compareTo(b));
//        return res.toArray(new String[0]);
    }

    public static void main(String[] args) {

        // Test Case 1: Directory and symbolic link
        test(
                new String[]{
                        "/", "/logs", "/logs/app.log",
                        "/logs/app.tmp", "/latest"
                },
                new int[]{0, 0, 1, 1, 2},
                new int[]{0, 0, 900, 120, 0},
                new int[][]{
                        {1, 4}, {2, 3}, {}, {}, {}
                },
                new int[]{-1, -1, -1, -1, 1},
                0,
                ".log",
                500,
                new String[]{"/logs/app.log"}
        );

        // Test Case 2: Symbolic link creates a cycle
        test(
                new String[]{
                        "/", "/data", "/data/report.csv",
                        "/data/report.tmp", "/alias",
                        "/data/back"
                },
                new int[]{0, 0, 1, 1, 2, 2},
                new int[]{0, 0, 400, 150, 0, 0},
                new int[][]{
                        {1, 4}, {2, 3, 5}, {}, {}, {}, {}
                },
                new int[]{-1, -1, -1, -1, 1, 0},
                0,
                "report",
                200,
                new String[]{"/data/report.csv"}
        );

        // Test Case 3: Lexicographic ordering
        test(
                new String[]{
                        "/", "/z.log", "/b.log", "/a.log"
                },
                new int[]{0, 1, 1, 1},
                new int[]{0, 500, 600, 700},
                new int[][]{
                        {1, 2, 3}, {}, {}, {}
                },
                new int[]{-1, -1, -1, -1},
                0,
                ".log",
                500,
                new String[]{"/a.log", "/b.log", "/z.log"}
        );

        // Test Case 4: Filename vs full path
        test(
                new String[]{
                        "/", "/logs", "/logs/data.txt",
                        "/logs/error.log"
                },
                new int[]{0, 0, 1, 1},
                new int[]{0, 0, 1000, 1000},
                new int[][]{
                        {1}, {2, 3}, {}, {}
                },
                new int[]{-1, -1, -1, -1},
                0,
                "log",
                100,
                new String[]{"/logs/error.log"}
        );

        // Test Case 5: Symbolic link chain
        test(
                new String[]{
                        "/", "/link1", "/link2", "/data.txt"
                },
                new int[]{0, 2, 2, 1},
                new int[]{0, 0, 0, 500},
                new int[][]{
                        {1}, {}, {}, {}
                },
                new int[]{-1, 2, 3, -1},
                0,
                ".txt",
                500,
                new String[]{"/data.txt"}
        );

        // Test Case 6: Search from a subdirectory
        test(
                new String[]{
                        "/", "/a", "/b",
                        "/a/file.txt", "/b/file.txt"
                },
                new int[]{0, 0, 0, 1, 1},
                new int[]{0, 0, 0, 500, 500},
                new int[][]{
                        {1, 2}, {3}, {4}, {}, {}
                },
                new int[]{-1, -1, -1, -1, -1},
                1,
                ".txt",
                100,
                new String[]{"/a/file.txt"}
        );

        // Test Case 7: Empty filter and zero-byte file
        test(
                new String[]{
                        "/", "/empty.txt", "/data.txt"
                },
                new int[]{0, 1, 1},
                new int[]{0, 0, 100},
                new int[][]{
                        {1, 2}, {}, {}
                },
                new int[]{-1, -1, -1},
                0,
                "",
                0,
                new String[]{"/data.txt", "/empty.txt"}
        );

        // Test Case 8: No matching files
        test(
                new String[]{"/", "/app.log"},
                new int[]{0, 1},
                new int[]{0, 100},
                new int[][]{
                        {1}, {}
                },
                new int[]{-1, -1},
                0,
                ".log",
                200,
                new String[]{}
        );

        // Test Case 9: Symbolic links pointing to each other
        test(
                new String[]{"/", "/link1", "/link2"},
                new int[]{0, 2, 2},
                new int[]{0, 0, 0},
                new int[][]{
                        {1}, {}, {}
                },
                new int[]{-1, 2, 1},
                0,
                "",
                0,
                new String[]{}
        );
    }

    private static void test(
            String[] paths,
            int[] kinds,
            int[] sizes,
            int[][] children,
            int[] linkTargets,
            int root,
            String nameContains,
            int minSize,
            String[] expected) {

        String[] actual = searchFiles(
                paths, kinds, sizes, children,
                linkTargets, root, nameContains, minSize
        );

        if (Arrays.equals(actual, expected)) {
            System.out.println("PASSED");
        } else {
            System.out.println("FAILED");
            System.out.println("Expected: "
                    + Arrays.toString(expected));
            System.out.println("Actual:   "
                    + Arrays.toString(actual));
        }

        System.out.println("--------------------");
    }
}

