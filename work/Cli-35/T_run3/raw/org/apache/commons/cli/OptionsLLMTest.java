package org.apache.commons.cli;

import org.junit.Before;
import org.junit.Test;

import java.util.Collection;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for {@link Options}.
 */
public class OptionsLLMTest {

    private Options options;

    @Before
    public void setUp() {
        options = new Options();
    }

    @Test
    public void testEmptyOptions() {
        assertTrue(options.getOptions().isEmpty());
        assertTrue(options.getRequiredOptions().isEmpty());
        assertTrue(options.getOptionGroups().isEmpty());
        assertNull(options.getOption("a"));
        assertFalse(options.hasOption("a"));
        assertFalse(options.hasShortOption("a"));
        assertFalse(options.hasLongOption("a"));
        assertTrue(options.getMatchingOptions("a").isEmpty());
        assertEquals("[ Options: [ short {} ] [ long {} ]", options.toString());
    }

    @Test
    public void testAddOptionShortOnly() {
        Options result = options.addOption("a", "description a");
        assertEquals(options, result);

        assertTrue(options.hasOption("a"));
        assertTrue(options.hasOption("-a"));
        assertTrue(options.hasShortOption("a"));
        assertTrue(options.hasShortOption("-a"));
        assertFalse(options.hasLongOption("a"));

        Option opt = options.getOption("a");
        assertNotNull(opt);
        assertEquals("a", opt.getOpt());
        assertEquals("description a", opt.getDescription());
        assertFalse(opt.hasArg());
        assertNull(opt.getLongOpt());
    }

    @Test
    public void testAddOptionShortWithArg() {
        Options result = options.addOption("b", true, "description b");
        assertEquals(options, result);

        assertTrue(options.hasOption("b"));
        assertTrue(options.hasShortOption("b"));
        assertFalse(options.hasLongOption("b"));

        Option opt = options.getOption("b");
        assertNotNull(opt);
        assertEquals("b", opt.getOpt());
        assertEquals("description b", opt.getDescription());
        assertTrue(opt.hasArg());
    }

    @Test
    public void testAddOptionShortAndLongWithArg() {
        Options result = options.addOption("c", "count", false, "item count");
        assertEquals(options, result);

        assertTrue(options.hasOption("c"));
        assertTrue(options.hasOption("count"));
        assertTrue(options.hasOption("-c"));
        assertTrue(options.hasOption("--count"));

        assertTrue(options.hasShortOption("c"));
        assertFalse(options.hasShortOption("count"));

        assertTrue(options.hasLongOption("count"));
        assertFalse(options.hasLongOption("c"));

        assertEquals(options.getOption("c"), options.getOption("count"));
        assertEquals(options.getOption("-c"), options.getOption("--count"));
        assertEquals("item count", options.getOption("count").getDescription());
        assertFalse(options.getOption("c").hasArg());
    }

    @Test
    public void testAddOptionLongOnly() {
        // Option with no short name (null opt, only longOpt)
        Option longOnly = Option.builder().longOpt("verbose").desc("verbose mode").build();
        options.addOption(longOnly);

        assertTrue(options.hasOption("verbose"));
        assertTrue(options.hasOption("--verbose"));
        assertTrue(options.hasLongOption("verbose"));
        assertTrue(options.hasLongOption("--verbose"));
        // Since opt is null, opt.getKey() returns the longOpt.
        // Therefore, it gets placed in shortOpts under key "verbose" as well.
        assertTrue(options.hasShortOption("verbose"));

        Option retrieved = options.getOption("verbose");
        assertNotNull(retrieved);
        assertEquals(longOnly, retrieved);
    }

    @Test
    public void testAddOptionRequired() {
        Option reqOpt = Option.builder("r").longOpt("require").required().build();
        options.addOption(reqOpt);

        List<?> required = options.getRequiredOptions();
        assertEquals(1, required.size());
        assertEquals("r", required.get(0));

        // Adding the same required option again should not create duplicate entries in requiredOpts
        options.addOption(reqOpt);
        assertEquals(1, options.getRequiredOptions().size());
        assertEquals("r", options.getRequiredOptions().get(0));
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testGetOptionsIsUnmodifiable() {
        options.addOption("a", "test");
        Collection<Option> coll = options.getOptions();
        coll.clear();
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testGetRequiredOptionsIsUnmodifiable() {
        Option req = Option.builder("r").required().build();
        options.addOption(req);
        List<?> reqList = options.getRequiredOptions();
        reqList.clear();
    }

    @Test
    public void testHelpOptionsOrderAndContents() {
        Option a = new Option("a", "Option A");
        Option b = new Option("b", "Option B");
        options.addOption(a);
        options.addOption(b);

        List<Option> helpOpts = options.helpOptions();
        assertEquals(2, helpOpts.size());
        assertEquals(a, helpOpts.get(0));
        assertEquals(b, helpOpts.get(1));
    }

    @Test
    public void testAddOptionGroupNotRequired() {
        OptionGroup group = new OptionGroup();
        Option optA = new Option("a", "option A");
        Option optB = new Option("b", "option B");
        optA.setRequired(true); // Should be reset to false by addOptionGroup
        group.addOption(optA);
        group.addOption(optB);
        group.setRequired(false);

        options.addOptionGroup(group);

        assertFalse(optA.isRequired());
        assertFalse(optB.isRequired());
        assertTrue(options.getRequiredOptions().isEmpty());

        assertEquals(group, options.getOptionGroup(optA));
        assertEquals(group, options.getOptionGroup(optB));

        Collection<OptionGroup> groups = options.getOptionGroups();
        assertEquals(1, groups.size());
        assertTrue(groups.contains(group));
    }

    @Test
    public void testAddOptionGroupRequired() {
        OptionGroup group = new OptionGroup();
        Option optA = new Option("a", "option A");
        group.addOption(optA);
        group.setRequired(true);

        options.addOptionGroup(group);

        List<?> required = options.getRequiredOptions();
        assertEquals(1, required.size());
        assertEquals(group, required.get(0));
        assertEquals(group, options.getOptionGroup(optA));
    }

    @Test
    public void testGetOptionGroupReturnsNullForUnboundOption() {
        Option standalone = new Option("s", "standalone");
        options.addOption(standalone);

        assertNull(options.getOptionGroup(standalone));
    }

    @Test
    public void testGetOptionWithHyphens() {
        Option opt = new Option("f", "file", true, "file path");
        options.addOption(opt);

        assertEquals(opt, options.getOption("f"));
        assertEquals(opt, options.getOption("-f"));
        assertEquals(opt, options.getOption("file"));
        assertEquals(opt, options.getOption("--file"));
        assertNull(options.getOption("unknown"));
        assertNull(options.getOption("--unknown"));
    }

    @Test
    public void testGetMatchingOptionsExactMatch() {
        options.addOption("v", "version", false, "display version");
        options.addOption("ver", "verbose", false, "enable verbosity");

        List<String> matches = options.getMatchingOptions("version");
        assertEquals(1, matches.size());
        assertEquals("version", matches.get(0));

        // Exact match with leading dashes
        matches = options.getMatchingOptions("--version");
        assertEquals(1, matches.size());
        assertEquals("version", matches.get(0));
    }

    @Test
    public void testGetMatchingOptionsPartialMatches() {
        options.addOption(null, "foo-bar", false, "foo bar");
        options.addOption(null, "foo-baz", false, "foo baz");
        options.addOption(null, "bar", false, "bar");

        List<String> matches = options.getMatchingOptions("foo");
        assertEquals(2, matches.size());
        assertTrue(matches.contains("foo-bar"));
        assertTrue(matches.contains("foo-baz"));

        List<String> matchesDashes = options.getMatchingOptions("--foo");
        assertEquals(2, matchesDashes.size());
        assertTrue(matchesDashes.contains("foo-bar"));
        assertTrue(matchesDashes.contains("foo-baz"));
    }

    @Test
    public void testGetMatchingOptionsNoMatch() {
        options.addOption("a", "apple", false, "apple");
        options.addOption("b", "banana", false, "banana");

        List<String> matches = options.getMatchingOptions("orange");
        assertNotNull(matches);
        assertTrue(matches.isEmpty());
    }

    @Test
    public void testGetMatchingOptionsEmptyStringMatchesAllLongOptions() {
        options.addOption("a", "apple", false, "apple");
        options.addOption("b", "banana", false, "banana");
        options.addOption("c", false, "cherry without longOpt");

        List<String> matches = options.getMatchingOptions("");
        assertEquals(2, matches.size());
        assertTrue(matches.contains("apple"));
        assertTrue(matches.contains("banana"));
    }

    @Test
    public void testToString() {
        options.addOption("a", "all", false, "do all");
        String str = options.toString();
        assertTrue(str.startsWith("[ Options: [ short "));
        assertTrue(str.contains("a="));
        assertTrue(str.contains("long "));
        assertTrue(str.contains("all="));
        assertTrue(str.endsWith(" ]"));
    }

    @Test
    public void testAddOptionOverwritesPrevious() {
        Option first = new Option("a", "first description");
        Option second = new Option("a", "second description");

        options.addOption(first);
        assertEquals("first description", options.getOption("a").getDescription());

        options.addOption(second);
        assertEquals("second description", options.getOption("a").getDescription());
        assertEquals(1, options.getOptions().size());
    }
}
