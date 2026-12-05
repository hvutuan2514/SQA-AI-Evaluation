package org.apache.commons.cli;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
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
        assertTrue("getOptions() should be empty", options.getOptions().isEmpty());
        assertTrue("getRequiredOptions() should be empty", options.getRequiredOptions().isEmpty());
        assertTrue("helpOptions() should be empty", options.helpOptions().isEmpty());
        assertTrue("getOptionGroups() should be empty", options.getOptionGroups().isEmpty());
        assertFalse("hasOption('a') should be false", options.hasOption("a"));
        assertFalse("hasShortOption('a') should be false", options.hasShortOption("a"));
        assertFalse("hasLongOption('alpha') should be false", options.hasLongOption("alpha"));
        assertNull("getOption('a') should be null", options.getOption("a"));
        assertTrue("getMatchingOptions('a') should be empty", options.getMatchingOptions("a").isEmpty());
    }

    @Test
    public void testAddOptionShortOnlyTwoArgs() {
        Options returned = options.addOption("a", "alpha description");
        assertEquals("addOption should return this", options, returned);

        assertTrue("hasOption('a') should be true", options.hasOption("a"));
        assertTrue("hasOption('-a') should be true with leading hyphen", options.hasOption("-a"));
        assertTrue("hasShortOption('a') should be true", options.hasShortOption("a"));
        assertFalse("hasLongOption('a') should be false", options.hasLongOption("a"));

        Option opt = options.getOption("a");
        assertNotNull("Option 'a' should exist", opt);
        assertEquals("a", opt.getOpt());
        assertNull("Long option should be null", opt.getLongOpt());
        assertFalse("Option should not have argument", opt.hasArg());
        assertEquals("alpha description", opt.getDescription());
        assertEquals(1, options.getOptions().size());
    }

    @Test
    public void testAddOptionShortWithHasArg() {
        options.addOption("b", true, "beta description");

        assertTrue("hasOption('b') should be true", options.hasOption("b"));
        assertTrue("hasShortOption('b') should be true", options.hasShortOption("b"));

        Option opt = options.getOption("b");
        assertNotNull(opt);
        assertEquals("b", opt.getOpt());
        assertTrue("Option should have argument", opt.hasArg());
        assertEquals("beta description", opt.getDescription());
    }

    @Test
    public void testAddOptionShortAndLong() {
        options.addOption("c", "config", true, "config file");

        assertTrue("hasOption('c') should be true", options.hasOption("c"));
        assertTrue("hasOption('config') should be true", options.hasOption("config"));
        assertTrue("hasOption('--config') should be true with double hyphens", options.hasOption("--config"));
        assertTrue("hasOption('-c') should be true with single hyphen", options.hasOption("-c"));
        assertTrue("hasShortOption('c') should be true", options.hasShortOption("c"));
        assertTrue("hasLongOption('config') should be true", options.hasLongOption("config"));
        assertFalse("hasShortOption('config') should be false", options.hasShortOption("config"));
        assertFalse("hasLongOption('c') should be false", options.hasLongOption("c"));

        Option optByShort = options.getOption("c");
        Option optByLong = options.getOption("config");
        assertEquals("Both queries should return the same Option instance", optByShort, optByLong);
        assertEquals("c", optByShort.getOpt());
        assertEquals("config", optByShort.getLongOpt());
        assertTrue(optByShort.hasArg());
    }

    @Test
    public void testAddOptionLongOnly() {
        Option opt = new Option(null, "verbose", false, "verbose output");
        options.addOption(opt);

        assertTrue("hasOption('verbose') should be true", options.hasOption("verbose"));
        assertTrue("hasLongOption('verbose') should be true", options.hasLongOption("verbose"));
        assertFalse("hasShortOption('verbose') should be false", options.hasShortOption("verbose"));

        Option retrieved = options.getOption("verbose");
        assertEquals(opt, retrieved);
        assertNull("opt.getOpt() should be null", retrieved.getOpt());
        assertEquals("verbose", retrieved.getLongOpt());
    }

    @Test
    public void testAddRequiredOption() {
        Option reqOpt = new Option("r", "require", true, "required option");
        reqOpt.setRequired(true);
        options.addOption(reqOpt);

        List required = options.getRequiredOptions();
        assertEquals(1, required.size());
        assertEquals("r", required.get(0));

        // Re-adding the same required option replaces/moves its position in requiredOpts
        options.addOption(reqOpt);
        assertEquals(1, options.getRequiredOptions().size());
        assertEquals("r", options.getRequiredOptions().get(0));
    }

    @Test
    public void testAddNonRequiredOptionDoesNotAffectRequiredList() {
        Option opt = new Option("o", "optional", false, "optional");
        opt.setRequired(false);
        options.addOption(opt);

        assertTrue(options.getRequiredOptions().isEmpty());
    }

    @Test
    public void testAddOptionGroupNonRequired() {
        OptionGroup group = new OptionGroup();
        Option opt1 = new Option("f", "file", false, "file option");
        Option opt2 = new Option("d", "directory", false, "dir option");
        group.addOption(opt1);
        group.addOption(opt2);

        options.addOptionGroup(group);

        assertTrue(options.hasOption("f"));
        assertTrue(options.hasOption("file"));
        assertTrue(options.hasOption("d"));
        assertTrue(options.hasOption("directory"));

        assertEquals(group, options.getOptionGroup(opt1));
        assertEquals(group, options.getOptionGroup(opt2));

        Collection<OptionGroup> groups = options.getOptionGroups();
        assertEquals(1, groups.size());
        assertTrue(groups.contains(group));

        assertTrue("Required list should be empty for non-required group",
                options.getRequiredOptions().isEmpty());
    }

    @Test
    public void testAddOptionGroupRequired() {
        OptionGroup group = new OptionGroup();
        Option opt1 = new Option("a", "apple", false, "apple");
        opt1.setRequired(true); // Should be reset to false by addOptionGroup
        group.addOption(opt1);
        group.setRequired(true);

        options.addOptionGroup(group);

        assertFalse("Option inside OptionGroup must have required=false", opt1.isRequired());
        assertEquals(1, options.getRequiredOptions().size());
        assertEquals("Required list should contain the group instance", group, options.getRequiredOptions().get(0));
    }

    @Test
    public void testGetOptionGroupNullWhenNotInGroup() {
        Option opt = new Option("x", "exclusive", false, "desc");
        options.addOption(opt);

        assertNull("getOptionGroup should be null for options not in a group",
                options.getOptionGroup(opt));
    }

    @Test
    public void testGetOptionsUnmodifiable() {
        options.addOption("a", "alpha");
        Collection<Option> coll = options.getOptions();

        Option dummy = new Option("b", "beta");
        try {
            coll.add(dummy);
            org.junit.Assert.fail("getOptions() collection should be unmodifiable");
        } catch (UnsupportedOperationException expected) {
            // Expected
        }
    }

    @Test
    public void testGetRequiredOptionsUnmodifiable() {
        Option opt = new Option("r", "req", false, "req");
        opt.setRequired(true);
        options.addOption(opt);

        List list = options.getRequiredOptions();
        try {
            list.add("test");
            org.junit.Assert.fail("getRequiredOptions() list should be unmodifiable");
        } catch (UnsupportedOperationException expected) {
            // Expected
        }
    }

    @Test
    public void testHelpOptions() {
        Option optA = new Option("a", "aaa");
        Option optB = new Option("b", "bbb");
        options.addOption(optA);
        options.addOption(optB);

        List<Option> helpOpts = options.helpOptions();
        assertEquals(2, helpOpts.size());
        assertTrue(helpOpts.contains(optA));
        assertTrue(helpOpts.contains(optB));

        // Modifying helpOptions returned list should not affect internal options
        helpOpts.clear();
        assertEquals(2, options.getOptions().size());
    }

    @Test
    public void testGetMatchingOptionsExactMatch() {
        options.addOption("v", "version", false, "print version");
        options.addOption("ver", "verbose", false, "verbose mode");

        List<String> matches = options.getMatchingOptions("version");
        assertEquals(1, matches.size());
        assertEquals("version", matches.get(0));

        // Exact match with leading dashes
        List<String> matchesWithDashes = options.getMatchingOptions("--version");
        assertEquals(1, matchesWithDashes.size());
        assertEquals("version", matchesWithDashes.get(0));
    }

    @Test
    public void testGetMatchingOptionsPrefixMatches() {
        options.addOption(null, "foo-bar", false, "foo bar");
        options.addOption(null, "foo-baz", false, "foo baz");
        options.addOption(null, "bar", false, "bar");

        List<String> matches = options.getMatchingOptions("foo");
        assertEquals(2, matches.size());
        assertTrue(matches.contains("foo-bar"));
        assertTrue(matches.contains("foo-baz"));

        // Match with leading hyphens
        List<String> matchesWithHyphens = options.getMatchingOptions("--foo");
        assertEquals(2, matchesWithHyphens.size());
        assertTrue(matchesWithHyphens.contains("foo-bar"));
        assertTrue(matchesWithHyphens.contains("foo-baz"));
    }

    @Test
    public void testGetMatchingOptionsNoMatch() {
        options.addOption("a", "apple", false, "apple");

        List<String> matches = options.getMatchingOptions("banana");
        assertNotNull(matches);
        assertTrue(matches.isEmpty());
    }

    @Test
    public void testGetMatchingOptionsEmptyString() {
        options.addOption("a", "apple", false, "apple");
        options.addOption("b", "banana", false, "banana");

        // An empty string (or just hyphens stripped to empty) matches all long options
        List<String> matches = options.getMatchingOptions("--");
        assertEquals(2, matches.size());
        assertTrue(matches.contains("apple"));
        assertTrue(matches.contains("banana"));
    }

    @Test
    public void testGetOptionHyphenStripping() {
        options.addOption("s", "silent", false, "silent mode");

        assertNotNull(options.getOption("s"));
        assertNotNull(options.getOption("-s"));
        assertNotNull(options.getOption("silent"));
        assertNotNull(options.getOption("-silent"));
        assertNotNull(options.getOption("--silent"));

        assertNull(options.getOption("unknown"));
        assertNull(options.getOption("-unknown"));
    }

    @Test
    public void testHasOptionVariants() {
        options.addOption("f", "file", true, "input file");

        assertTrue(options.hasOption("f"));
        assertTrue(options.hasOption("-f"));
        assertTrue(options.hasOption("file"));
        assertTrue(options.hasOption("--file"));

        assertTrue(options.hasShortOption("f"));
        assertTrue(options.hasShortOption("-f"));
        assertFalse(options.hasShortOption("file"));
        assertFalse(options.hasShortOption("--file"));

        assertTrue(options.hasLongOption("file"));
        assertTrue(options.hasLongOption("--file"));
        assertFalse(options.hasLongOption("f"));
        assertFalse(options.hasLongOption("-f"));
    }

    @Test
    public void testToStringFormat() {
        options.addOption("s", "short", false, "description");
        String str = options.toString();

        assertNotNull(str);
        assertTrue("toString should contain '[ Options: [ short '", str.startsWith("[ Options: [ short "));
        assertTrue("toString should contain '[ long '", str.contains("[ long "));
        assertTrue("toString should contain 'short'", str.contains("short"));
        assertTrue("toString should contain 's'", str.contains("s"));
    }

    @Test
    public void testDuplicateOptionOverwrites() {
        Option first = new Option("a", "first description");
        Option second = new Option("a", "second description");

        options.addOption(first);
        options.addOption(second);

        assertEquals("Only one option with key 'a' should exist", 1, options.getOptions().size());
        assertEquals("The second option should overwrite the first",
                "second description", options.getOption("a").getDescription());
    }
}
