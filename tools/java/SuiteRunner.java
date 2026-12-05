import org.junit.runner.*;
import org.junit.runner.notification.*;
import java.util.*;

/**
 * Runs JUnit test classes and prints one JSON line per test method:
 *   {"class":"X","method":"y","status":"pass|fail|ignored","msg":"..."}
 * Usage: java -cp <cp> SuiteRunner Class1 Class2 ...
 * Exit code is always 0 so the caller reads the JSON, not the exit status.
 */
public class SuiteRunner {
    static String esc(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c == '"' || c == '\\') b.append('\\').append(c);
            else if (c == '\n') b.append("\\n");
            else if (c == '\r') b.append("\\r");
            else if (c == '\t') b.append("\\t");
            else if (c < 32) b.append(' ');
            else b.append(c);
        }
        String r = b.toString();
        return r.length() > 300 ? r.substring(0, 300) : r;
    }
    public static void main(String[] args) throws Exception {
        final Set<String> failed = new HashSet<>();
        final List<String[]> rows = new ArrayList<>();
        JUnitCore core = new JUnitCore();
        core.addListener(new RunListener() {
            public void testFailure(Failure f) {
                Description d = f.getDescription();
                String key = d.getClassName() + "#" + d.getMethodName();
                failed.add(key);
                rows.add(new String[]{d.getClassName(), String.valueOf(d.getMethodName()), "fail",
                        String.valueOf(f.getException())});
            }
            public void testIgnored(Description d) {
                rows.add(new String[]{d.getClassName(), String.valueOf(d.getMethodName()), "ignored", ""});
            }
            public void testFinished(Description d) {
                String key = d.getClassName() + "#" + d.getMethodName();
                if (!failed.contains(key))
                    rows.add(new String[]{d.getClassName(), String.valueOf(d.getMethodName()), "pass", ""});
            }
        });
        for (String cn : args) {
            try {
                core.run(Class.forName(cn));
            } catch (Throwable t) {
                rows.add(new String[]{cn, "<load>", "fail", String.valueOf(t)});
            }
        }
        for (String[] r : rows)
            System.out.println("{\"class\":\"" + esc(r[0]) + "\",\"method\":\"" + esc(r[1]) +
                    "\",\"status\":\"" + r[2] + "\",\"msg\":\"" + esc(r[3]) + "\"}");
        System.out.flush();
        System.exit(0);
    }
}
