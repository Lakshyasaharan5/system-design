import java.util.*;

class FileSystem {
    /*
        mkdir -> a/b/c
        addContentFile -> a/b/d, "hello"
        addContentFile -> a/b/c/d, "hello"
                a:
                  b:
                    d(hello)
                    c:
                      d(hello)

               Node:
                String name
                boolean isFile
                String content
                TreeMap<String, Node> children
     */
    private class Node {
        String name;
        boolean isFile;
        String content = "";
        TreeMap<String, Node> children;
        Node(String name) {
            this.name = name;
            children = new TreeMap<>();
        }
    }
    Node root;
    public FileSystem() {
        root = new Node("/");
    }

    public List<String> ls(String path) {
        String[] parts = path.split("/");
        Node curr = root;
        for (int i = 1; i < parts.length; i++) {
            String name = parts[i];
            curr = curr.children.get(name);
        }
        if (curr.isFile) {
            return new ArrayList<>(Arrays.asList(curr.name));
        }
        return new ArrayList<>(curr.children.keySet());
    }

    public void mkdir(String path) {
        String[] parts = path.split("/");
        Node curr = root;
        for (int i = 1; i < parts.length; i++) {
            String dirName = parts[i];
            if (!curr.children.containsKey(dirName)) {
                curr.children.put(dirName, new Node(dirName));
            }
                curr = curr.children.get(dirName);
        }
    }

    public void addContentToFile(String filePath, String content) {
        String[] parts = filePath.split("/");
        Node curr = root;
        for (int i = 1; i < parts.length; i++) {
            String name = parts[i];
            if (!curr.children.containsKey(name)) {
                curr.children.put(name, new Node(name));
            }
            curr = curr.children.get(name);
        }
        curr.isFile = true;
        curr.content += content;
    }

    public String readContentFromFile(String filePath) {
        String[] parts = filePath.split("/");
        Node curr = root;
        for (int i = 1; i < parts.length; i++) {
            String name = parts[i];
            curr = curr.children.get(name);
        }
        return curr.content;
    }
}

public class Main {

        static void check(Object expected, Object actual, String test) {
            if (!Objects.equals(expected, actual)) {
                System.out.println("FAILED: " + test);
                System.out.println("Expected: " + expected);
                System.out.println("Actual:   " + actual);
                throw new AssertionError(test);
            }
            System.out.println("PASSED: " + test);
        }

        public static void main(String[] args) {

            FileSystem fs = new FileSystem();

            // 1. Create nested directories
            fs.mkdir("/zeta/alpha/deep");
            fs.mkdir("/alpha/beta");
            fs.mkdir("/alpha/charlie");
            fs.mkdir("/alpha/beta"); // Already exists

            // 2. Add files at different levels
            fs.addContentToFile("/alpha/beta/readme", "hello");
            fs.addContentToFile("/alpha/beta/config", "v1");
            fs.addContentToFile("/alpha/notes", "top-level");

            fs.addContentToFile("/alpha/charlie/events", "event-data");

            fs.addContentToFile("/zeta/alpha/deep/data", "payload");
            fs.addContentToFile("/zeta/alpha/summary", "summary");

            // 3. Append content to existing files
            fs.addContentToFile("/alpha/beta/readme", " world");
            fs.addContentToFile("/alpha/beta/readme", "!");

            // 4. Add a file directly under root
            fs.addContentToFile("/rootfile", "root-content");

            // 5. Test root listing and sorting
            check(
                    Arrays.asList("alpha", "rootfile", "zeta"),
                    fs.ls("/"),
                    "Root directory listing"
            );

            // 6. Test nested directory listing
            check(
                    Arrays.asList("beta", "charlie", "notes"),
                    fs.ls("/alpha"),
                    "Alpha directory listing"
            );

            check(
                    Arrays.asList("config", "readme"),
                    fs.ls("/alpha/beta"),
                    "Beta directory listing and sorting"
            );

            check(
                    Arrays.asList("deep", "summary"),
                    fs.ls("/zeta/alpha"),
                    "Zeta nested directory listing"
            );

            check(
                    Arrays.asList("data"),
                    fs.ls("/zeta/alpha/deep"),
                    "Deep directory listing"
            );

            // 7. ls() on a file should return only its name
            check(
                    Arrays.asList("readme"),
                    fs.ls("/alpha/beta/readme"),
                    "ls on a file"
            );

            check(
                    Arrays.asList("rootfile"),
                    fs.ls("/rootfile"),
                    "ls on root-level file"
            );

            // 8. Verify file contents
            check(
                    "hello world!",
                    fs.readContentFromFile("/alpha/beta/readme"),
                    "Multiple append operations"
            );

            check(
                    "v1",
                    fs.readContentFromFile("/alpha/beta/config"),
                    "Read config file"
            );

            check(
                    "payload",
                    fs.readContentFromFile("/zeta/alpha/deep/data"),
                    "Read deeply nested file"
            );

            check(
                    "root-content",
                    fs.readContentFromFile("/rootfile"),
                    "Read root-level file"
            );

            System.out.println("\nALL TESTS PASSED!");
        }
    }



