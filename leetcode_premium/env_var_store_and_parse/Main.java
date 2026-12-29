
import java.util.*;

/*
 * Environment Variable Store and Substitution
 *
 * Implement an environment variable management system.
 * Initially, no environment variables are defined.
 *
 * Process the operations sequentially.
 *
 * Supported operations:
 *
 * ["SET", key, value]
 *     Store a variable or overwrite its existing value.
 *     Does not produce any output.
 *
 * ["GET", key]
 *     Return the stored value.
 *     If the key does not exist, return "NULL".
 *
 * ["PARSE", text]
 *     Replace complete %KEY% placeholders in the text
 *     with their corresponding stored values.
 *
 *     If a key does not exist, leave its placeholder
 *     unchanged.
 *
 *     Substitution happens in a single pass.
 *     Replacement values must not be expanded again
 *     during the same PARSE operation.
 *
 * Return the results of GET and PARSE operations
 * in their original order.
 *
 * --------------------------------------------------
 * Example 1:
 *
 * operations = [
 *     ["SET", "NAME", "Tom"],
 *     ["PARSE", "Hello I am %NAME%"]
 * ]
 *
 * Output: ["Hello I am Tom"]
 *
 * --------------------------------------------------
 * Example 2:
 *
 * operations = [
 *     ["GET", "MISSING"],
 *     ["PARSE", "%MISSING%"]
 * ]
 *
 * Output: ["NULL", "%MISSING%"]
 *
 * --------------------------------------------------
 * Example 3:
 *
 * operations = [
 *     ["SET", "A", "%B%"],
 *     ["SET", "B", "hello"],
 *     ["PARSE", "%A%"]
 * ]
 *
 * Output: ["%B%"]
 *
 * --------------------------------------------------
 * Constraints:
 *
 * - 1 <= operations.length <= 100000
 * - Keys are nonempty.
 * - Keys contain letters, digits or underscores.
 * - Each operation has all its required arguments.
 *
 */

/*
    PARSE "hello %key1% my name is %key2% hi there %key1%"
                                                   i
                                                        j
 */

public class Main {

    private static String getParsedText(Map<String, String> map, String text) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            while (i < text.length() && text.charAt(i) != '%') {
                sb.append(text.charAt(i++));
            }
            if (i == text.length()) {
                return sb.toString();
            }
            int j = i + 1;
            while (j < text.length() && text.charAt(j) != '%') {
                j++;
            }
            String checkKey = text.substring(i + 1, j);
            if (j == text.length() || !map.containsKey(checkKey)) {
                while (i < j) {
                    sb.append(text.charAt(i++));
                }
            } else {
                sb.append(map.get(checkKey));
                i = j + 1;
            }
        }
        return sb.toString();
    }

    public static String[] processEnvironment(String[][] operations) {
        Map<String, String> map = new HashMap<>();
        List<String> resList = new ArrayList<>();
        for (String[] op : operations) {
            if (op[0].equals("SET")) {
                String key = op[1];
                String val = op[2];
                map.put(key, val);
            } else if (op[0].equals("GET")) {
                String key = op[1];
                if (map.containsKey(key)) {
                    resList.add(map.get(key));
                } else {
                    resList.add("NULL");
                }
            } else { // parse
                resList.add(getParsedText(map, op[1]));
            }
        }

        return resList.toArray(new String[0]);
    }

    public static void main(String[] args) {

        // Test Case 1: Basic substitution
        test(
                new String[][]{
                        {"SET", "NAME", "Tom"},
                        {"PARSE", "Hello I am %NAME%"}
                },
                new String[]{"Hello I am Tom"}
        );

        // Test Case 2: Missing variables
        test(
                new String[][]{
                        {"GET", "MISSING"},
                        {"PARSE", "%MISSING%"}
                },
                new String[]{"NULL", "%MISSING%"}
        );

        // Test Case 3: Overwriting variables
        test(
                new String[][]{
                        {"SET", "PORT", "8080"},
                        {"GET", "PORT"},
                        {"SET", "PORT", "9090"},
                        {"GET", "PORT"},
                        {"PARSE", "Listening on port %PORT%"}
                },
                new String[]{
                        "8080",
                        "9090",
                        "Listening on port 9090"
                }
        );

        // Test Case 4: Multiple and repeated placeholders
        test(
                new String[][]{
                        {"SET", "HOST", "localhost"},
                        {"SET", "PORT", "8080"},
                        {"PARSE", "http://%HOST%:%PORT%"},
                        {"PARSE", "%HOST%-%HOST%"},
                        {"PARSE", "%HOST%%PORT%"}
                },
                new String[]{
                        "http://localhost:8080",
                        "localhost-localhost",
                        "localhost8080"
                }
        );

        // Test Case 5: No recursive substitution
        test(
                new String[][]{
                        {"SET", "A", "%B%"},
                        {"SET", "B", "hello"},
                        {"PARSE", "%A%"},
                        {"PARSE", "%A% %B%"},
                        {"GET", "A"}
                },
                new String[]{
                        "%B%",
                        "%B% hello",
                        "%B%"
                }
        );

        // Test Case 6: Incomplete placeholders
        test(
                new String[][]{
                        {"SET", "USER", "admin"},
                        {"PARSE", "Hello %USER"},
                        {"PARSE", "Hello %USER%"},
                        {"PARSE", "100%"},
                        {"PARSE", "No variables here"},
                        {"PARSE", "%USER% %UNKNOWN%"}
                },
                new String[]{
                        "Hello %USER",
                        "Hello admin",
                        "100%",
                        "No variables here",
                        "admin %UNKNOWN%"
                }
        );

        // Test Case 7: Empty values and text
        test(
                new String[][]{
                        {"SET", "EMPTY", ""},
                        {"GET", "EMPTY"},
                        {"PARSE", "A%EMPTY%B"},
                        {"PARSE", ""}
                },
                new String[]{"", "AB", ""}
        );

        // Test Case 8: No output operations
        test(
                new String[][]{
                        {"SET", "A", "123"},
                        {"SET", "B", "456"}
                },
                new String[]{}
        );
    }

    private static void test(
            String[][] operations,
            String[] expected) {

        String[] actual = processEnvironment(operations);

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

