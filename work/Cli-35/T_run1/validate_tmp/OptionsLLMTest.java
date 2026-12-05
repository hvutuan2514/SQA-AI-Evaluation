package org.apache.commons.cli;

import org.junit.Before;
import org.junit.Test;

import java.util.Collection;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * Tests for {@link Options}.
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
        assertFalse(options.hasOption("a"));
        assertFalse(options.hasLongOption("opt"));
        assertFalse(options.hasShortOption("a"));
        assertNull(options.getOption("a"));
        assertTrue(options.getMatchingOptions("foo").isEmpty());
    }

    @Test
    public void testAddOptionShortOnlyTwoArgs() {
        Options returned = options.addOption("a", "description A");
        assertSame(options, returned);

        assertTrue(options.hasOption("a"));
        assertTrue(options.hasOption("-a"));
        assertTrue(options.hasShortOption("a"));
        assertTrue(options.hasShortOption("-a"));
        assertFalse(options.hasLongOption("a"));

        Option opt = options.getOption("a");
        assertNotNull(opt);
        assertEquals("a", opt.getOpt());
        assertEquals("description A", opt.getDescription());
        assertFalse(opt.hasArg());
        assertNull(opt.getLongOpt());
    }

    @Test
    public void testAddOptionShortWithHasArg() {
        Options returned = options.addOption("b", true, "description B");
        assertSame(options, returned);

        Option opt = options.getOption("b");
        assertNotNull(opt);
        assertEquals("b", opt.getOpt());
        assertTrue(opt.hasArg());
        assertEquals("description B", opt.getDescription());
    }

    @Test
    public void testAddOptionShortAndLongWithHasArg() {
        Options returned = options.addOption("c", "config", true, "config file");
        assertSame(options, returned);

        assertTrue(options.hasOption("c"));
        assertTrue(options.hasOption("-c"));
        assertTrue(options.hasOption("config"));
        assertTrue(options.hasOption("--config"));

        assertTrue(options.hasShortOption("c"));
        assertTrue(options.hasShortOption("-c"));
        assertFalse(options.hasShortOption("config"));

        assertTrue(options.hasLongOption("config"));
        assertTrue(options.hasLongOption("--config"));
        assertFalse(options.hasLongOption("c"));

        Option optByShort = options.getOption("c");
        Option optByLong = options.getOption("config");
        assertSame(optByShort, optByLong);
        assertEquals("c", optByShort.getOpt());
        assertEquals("config", optByShort.getLongOpt());
        assertTrue(optByShort.hasArg());
        assertEquals("config file", optByShort.getDescription());
    }

    @Test
    public void testAddOptionLongOnly() {
        Option opt = new Option(null, "verbose", false, "verbose output");
        options.addOption(opt);

        assertTrue(options.hasOption("verbose"));
        assertTrue(options.hasOption("--verbose"));
        assertTrue(options.hasLongOption("verbose"));
        assertTrue(options.hasLongOption("--verbose"));

        // When opt is null, opt.getKey() returns the longOpt.
        // Thus shortOpts maps the key ("verbose") as well.
        assertTrue(options.hasShortOption("verbose"));

        assertSame(opt, options.getOption("verbose"));
        assertSame(opt, options.getOption("--verbose"));
    }

    @Test
    public void testAddRequiredOption() {
        Option opt = new Option("r", "required", false, "required option");
        opt.setRequired(true);

        options.addOption(opt);

        List<?> requiredOpts = options.getRequiredOptions();
        assertEquals(1, requiredOpts.size());
        assertEquals("r", requiredOpts.get(0));

        // Re-adding the same required option should not duplicate entry in requiredOpts
        options.addOption(opt);
        assertEquals(1, options.getRequiredOptions().size());
        assertEquals("r", options.getRequiredOptions().get(0));
    }

    @Test
    public void testAddOptionGroupNotRequired() {
        OptionGroup group = new OptionGroup();
        Option optA = new Option("a", "alpha");
        optA.setRequired(true); // Should be reset to false by addOptionGroup
        Option optB = new Option("b", "beta");

        group.addOption(optA);
        group.addOption(optB);

        Options returned = options.addOptionGroup(group);
        assertSame(options, returned);

        assertFalse(optA.isRequired());
        assertFalse(optB.isRequired());
        assertTrue(options.getRequiredOptions().isEmpty());

        assertSame(group, options.getOptionGroup(optA));
        assertSame(group, options.getOptionGroup(optB));

        Collection<OptionGroup> groups = options.getOptionGroups();
        assertEquals(1, groups.size());
        assertTrue(groups.contains(group));
    }

    @Test
    public void testAddOptionGroupRequired() {
        OptionGroup group = new OptionGroup();
        group.setRequired(true);
        Option optA = new Option("a", "alpha");
        group.addOption(optA);

        options.addOptionGroup(group);

        List<?> requiredOpts = options.getRequiredOptions();
        assertEquals(1, requiredOpts.size());
        assertSame(group, requiredOpts.get(0));
    }

    @Test
    public void testGetOptionGroupReturnsNullForUnregisteredOption() {
        Option opt = new Option("u", "unregistered");
        assertNull(options.getOptionGroup(opt));

        options.addOption(opt);
        assertNull(options.getOptionGroup(opt));
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testGetOptionsIsUnmodifiable() {
        options.addOption("a", "alpha");
        Collection<Option> opts = options.getOptions();
        opts.add(new Option("b", "beta"));
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testGetRequiredOptionsIsUnmodifiable() {
        Option opt = new Option("a", "alpha");
        opt.setRequired(true);
        options.addOption(opt);

        List<?> required = options.getRequiredOptions();
        required.clear();
    }

    @Test
    public void testHelpOptionsOrderAndContents() {
        Option opt1 = new Option("b", "second");
        Option opt2 = new Option("a", "first");

        options.addOption(opt1);
        options.addOption(opt2);

        List<Option> help = options.helpOptions();
        assertEquals(2, help.size());
        assertSame(opt1, help.get(0));
        assertSame(opt2, help.get(1));
    }

    @Test
    public void testGetOptionWithHyphens() {
        options.addOption("s", "short-opt");
        options.addOption("l", "long-opt", false, "desc");

        assertSame(options.getOption("s"), options.getOption("-s"));
        assertSame(options.getOption("long-opt"), options.getOption("--long-opt"));
        assertNull(options.getOption("non-existent"));
        assertNull(options.getOption("--non-existent"));
    }

    @Test
    public void testGetMatchingOptionsExactMatch() {
        options.addOption(null, "version", false, "print version");
        options.addOption(null, "verbose", false, "turn on verbose");

        List<String> matches = options.getMatchingOptions("version");
        assertEquals(1, matches.size());
        assertEquals("version", matches.get(0));

        matches = options.getMatchingOptions("--version");
        assertEquals(1, matches.size());
        assertEquals("version", matches.get(0));
    }

    @Test
    public void testGetMatchingOptionsPartialMatches() {
        options.addOption(null, "version", false, "print version");
        options.addOption(null, "verbose", false, "turn on verbose");
        options.addOption(null, "verbosity", false, "level of verbosity");
        options.addOption(null, "output", false, "output file");

        List<String> matches = options.getMatchingOptions("ver");
        assertEquals(3, matches.size());
        assertTrue(matches.contains("version"));
        assertTrue(matches.contains("verbose"));
        assertTrue(matches.contains("verbosity"));

        matches = options.getMatchingOptions("verb");
        assertEquals(2, matches.size());
        assertTrue(matches.contains("verbose"));
        assertTrue(matches.contains("verbosity"));
        assertFalse(matches.contains("version"));

        matches = options.getMatchingOptions("xyz");
        assertTrue(matches.isEmpty());
    }

    @Test
    public void testGetMatchingOptionsWithLeadingHyphens() {
        options.addOption(null, "option-one", false, "desc");
        options.addOption(null, "option-two", false, "desc");

        List<String> matches = options.getMatchingOptions("--option");
        assertEquals(2, matches.size());
        assertTrue(matches.contains("option-one"));
        assertTrue(matches.contains("option-two"));
    }

    @Test
    public void testHasOptionVariations() {
        options.addOption("h", "help", false, "help message");

        assertTrue(options.hasOption("h"));
        assertTrue(options.hasOption("-h"));
        assertTrue(options.hasOption("help"));
        assertTrue(options.hasOption("--help"));

        assertTrue(options.hasShortOption("h"));
        assertTrue(options.hasShortOption("-h"));
        assertFalse(options.hasShortOption("help"));
        assertFalse(options.hasShortOption("--help"));

        assertTrue(options.hasLongOption("help"));
        assertTrue(options.hasLongOption("--help"));
        assertFalse(options.hasLongOption("h"));
        assertFalse(options.hasLongOption("-h"));

        assertFalse(options.hasOption("missing"));
        assertFalse(options.hasShortOption("missing"));
        assertFalse(options.hasLongOption("missing"));
    }

    @Test
    public void testToStringFormat() {
        options.addOption("o", "output", true, "output path");
        String str = options.toString();

        assertNotNull(str);
        assertTrue(str.startsWith("[ Options: [ short "));
        assertTrue(str.contains(" ] [ long "));
        assertTrue(str.endsWith(" ]"));
        assertTrue(str.contains("o"));
        assertTrue(str.contains("output"));
    }

    @Test
    public void testOverwritingOption() {
        Option opt1 = new Option("a", "old");
        Option opt2 = new Option("a", "new");

        options.addOption(opt1);
        assertSame(opt1, options.getOption("a"));

        options.addOption(opt2);
        assertSame(opt2, options.getOption("a"));
        assertEquals(1, options.getOptions().size());
    }
}
