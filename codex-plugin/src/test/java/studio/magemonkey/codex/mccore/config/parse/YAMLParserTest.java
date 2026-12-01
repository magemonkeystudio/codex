package studio.magemonkey.codex.mccore.config.parse;

import lombok.extern.log4j.Log4j2;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import studio.magemonkey.codex.CodexEngine;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

@Log4j2
class YAMLParserTest {
    private static YAMLParser                yamlParser = new YAMLParser();
    private static MockedStatic<CodexEngine> engineMock;
    private static CodexEngine               engine;
    private static Logger                    logger;

    @BeforeAll
    static void setUp() {
        engineMock = mockStatic(CodexEngine.class);
        engine = mock(CodexEngine.class);
        logger = mock(Logger.class);
        doAnswer(invocation -> {
            log.info((String) invocation.getArgument(0));
            return null;
        }).when(logger).info(anyString());
        engineMock.when(CodexEngine::get).thenReturn(engine);
        when(engine.getLogger()).thenReturn(logger);
    }

    @AfterAll
    static void tearDown() {
        engineMock.close();
    }

    @Test
    void parseText_normalText() {
        String text =
                "test:\n    one: 'one-txt'\n    two: 'two-txt'\n    three: 'three-txt'\nother-item: 'other-txt'";

        DataSection data = yamlParser.parseText(text);

        assertEquals("one-txt", data.getString("test.one"));
        assertEquals("two-txt", data.getString("test.two"));
        assertEquals("three-txt", data.getString("test.three"));
        assertEquals("other-txt", data.getString("other-item"));
    }

    @Test
    void parseText_listsParse() {
        String text =
                "this-list: [one, two, three]\nother-list:\n- one\n- two\n- three\nthird-list: ['quoted-one', 'quoted-two', 'quoted-three']";

        DataSection data = yamlParser.parseText(text);

        assertEquals("one", data.getList("this-list").get(0));
        assertEquals("two", data.getList("other-list").get(1));
        assertEquals("quoted-three", data.getList("third-list").get(2));
    }

    @Test
    void parseText_indentedListParses() {
        String text = "other-list:\n  - one\n  - two\n  - three";

        DataSection data = yamlParser.parseText(text);

        assertEquals("one", data.getList("other-list").get(0));
        assertEquals("two", data.getList("other-list").get(1));
        assertEquals("three", data.getList("other-list").get(2));
    }

    @Test
    void parseText_parsesNonPipedMultilineString() {
        String text =
                "multiline: \"This is a\n  multiline\n  string\n  that spans\n  multiple lines.\"\ndummy: data after";

        DataSection data = yamlParser.parseText(text);

        assertEquals("This is a multiline string that spans multiple lines.", data.getString("multiline"));
        assertEquals("data after", data.getString("dummy"));
    }

    @Test
    void parseText_listContainsColon() {
        String text = "list:\n  - \"one:\n    two: three\"\n  - four: five\ndummy: data after";

        DataSection data = yamlParser.parseText(text);

        assertEquals("one: two: three", data.getList("list").get(0));
        assertEquals("four: five", data.getList("list").get(1));
        assertEquals("data after", data.getString("dummy"));
    }

    @Test
    void parseText_russian() {
        String text = "message: \"&4[&fБоевой чат&4] &4&lЯрость утихла, гнев ослаб, вы больше не в силах\n"
                + "  сопротивляться смерти.\"";

        DataSection data = yamlParser.parseText(text);

        assertEquals("&4[&fБоевой чат&4] &4&lЯрость утихла, гнев ослаб, вы больше не в силах сопротивляться смерти.",
                data.getString("message"));
    }

    @Test
    void parseText_parsesPipedMultilineString() {
        String text = "multiline: |\n  This is a\n  multiline\n  string\n  that spans\n  multiple lines. ";

        DataSection data = yamlParser.parseText(text);

        assertEquals("This is a\nmultiline\nstring\nthat spans\nmultiple lines. ", data.getString("multiline"));
    }

    @Test
    void parseText_parsesFoldedMultilineString() {
        String text =
                "multiline: >\n  This is a\n  multiline\n  string\n  that spans\n  multiple lines.\ndummy: data after";

        DataSection data = yamlParser.parseText(text);

        assertEquals("This is a multiline string that spans multiple lines.", data.getString("multiline"));
    }

    @Test
    void parseText_parsesMultilineWithoutQuotes() {
        String text =
                "multiline: This is a\n  multi: line\n  string\n  that spans\n  multiple lines.\ndummy: data after";

        DataSection data = yamlParser.parseText(text);

        assertEquals("This is a multi: line string that spans multiple lines.", data.getString("multiline"));
    }

    @Test
    void parseText_parsesSectionIfKeyIsInQuotes() {
        String text = "\"quoted-key\": \nkey: 'value'";

        DataSection data = yamlParser.parseText(text);

        assertNotNull(data.getSection("quoted-key"));
        assertEquals("value", data.getString("key"));
    }

    @Test
    void dump_quotesKeyIfNonAlphaNumeric() {
        DataSection data = new DataSection();
        data.set("key", "value");
        data.set("key with spaces", "value");
        data.set("key-with-dashes", "value");
        data.set("key_with_underscores", "value");
        data.set("key#with#hashes", "value");
        data.set("key$with$symbols", "value");
        data.set("key%with%symbols", "value");
        data.set("key^with^symbols", "value");
        data.set("key&with&symbols", "value");
        data.set("key*with*symbols", "value");
        data.set("key(with(symbols", "value");
        data.set("key)with)symbols", "value");
        data.set("key-with-symbols", "value");
        data.set("key=with=symbols", "value");
        data.set("key+with+symbols", "value");
        data.set("key\\with\\symbols", "value");
        data.set("key|with|symbols", "value");
        data.set("key`with`symbols", "value");
        data.set("key~with~symbols", "value");
        data.set("key!with!symbols", "value");
        data.set("key@with@symbols", "value");
        data.set("key:with:symbols", "value");
        data.set("key;with;symbols", "value");
        data.set("key'with'symbols", "value");
        data.set("key\"with'symbols", "value");
        data.set("key\"with\"symbols", "value");
        data.set("key<with<symbols", "value");
        data.set("key>with>symbols", "value");
        data.set("key,with,symbols", "value");
        data.set("key?with?symbols", "value");
        data.set("key/with/symbols", "value");
        data.set("key[with[symbols", "value");
        data.set("key]with]symbols", "value");
        data.set("key{with{symbols", "value");
        data.set("key}with}symbols", "value");
        data.set("key-1", "value");
        data.set("1key", "value");
        data.set("1key1", "value");

        StringBuilder builder = new StringBuilder();
        yamlParser.dump(data, builder, 0, '\'');

        String text = builder.toString();
        final String expected = "key: 'value'\n" + "'key with spaces': 'value'\n" + "'key-with-dashes': 'value'\n"
                + "key_with_underscores: 'value'\n" + "'key#with#hashes': 'value'\n" + "'key$with$symbols': 'value'\n"
                + "'key%with%symbols': 'value'\n" + "'key^with^symbols': 'value'\n" + "'key&with&symbols': 'value'\n"
                + "'key*with*symbols': 'value'\n" + "'key(with(symbols': 'value'\n" + "'key)with)symbols': 'value'\n"
                + "'key-with-symbols': 'value'\n" + "'key=with=symbols': 'value'\n" + "'key+with+symbols': 'value'\n"
                + "'key\\with\\symbols': 'value'\n" + "'key|with|symbols': 'value'\n" + "'key`with`symbols': 'value'\n"
                + "'key~with~symbols': 'value'\n" + "'key!with!symbols': 'value'\n" + "'key@with@symbols': 'value'\n"
                + "'key:with:symbols': 'value'\n" + "'key;with;symbols': 'value'\n" + "\"key'with'symbols\": 'value'\n"
                + "\"key\\\"with'symbols\": 'value'\n" + "'key\"with\"symbols': 'value'\n"
                + "'key<with<symbols': 'value'\n" + "'key>with>symbols': 'value'\n" + "'key,with,symbols': 'value'\n"
                + "'key?with?symbols': 'value'\n" + "'key/with/symbols': 'value'\n" + "'key[with[symbols': 'value'\n"
                + "'key]with]symbols': 'value'\n" + "'key{with{symbols': 'value'\n" + "'key}with}symbols': 'value'\n"
                + "'key-1': 'value'\n" + "1key: 'value'\n" + "1key1: 'value'\n";
        assertEquals(expected, text);
    }

    // A regex like the ones Fabled's Value Lore mechanics use: \( and \) match literal brackets
    private static final String REGEX = "Damage: .+ \\(([+-]?[0-9]+([.,][0-9]+)?)\\)";

    @Test
    void parseText_doubleQuotedValue_unescapesBackslashes() {
        // How the Fabled web editor (the "yaml" npm library) writes the regex above
        String text = "regex: \"Damage: .+ \\\\(([+-]?[0-9]+([.,][0-9]+)?)\\\\)\"";

        DataSection data = yamlParser.parseText(text);

        assertEquals(REGEX, data.getString("regex"));
    }

    @Test
    void parseText_doubleQuotedValue_unescapesQuotes() {
        DataSection data = yamlParser.parseText("value: \"say \\\"hi\\\" and \\'bye\\'\"");

        assertEquals("say \"hi\" and 'bye'", data.getString("value"));
    }

    @Test
    void parseText_doubleQuotedValue_keepsUnknownEscapes() {
        // Hand-written files that put a single backslash inside double quotes must keep working
        DataSection data = yamlParser.parseText("regex: \"Damage: .+ \\(([+-]?[0-9]+([.,][0-9]+)?)\\)\"\n"
                + "newline: \"one\\ntwo\"");

        assertEquals(REGEX, data.getString("regex"));
        assertEquals("one\\ntwo", data.getString("newline"));
    }

    @Test
    void parseText_singleQuotedAndPlainValues_keepBackslashes() {
        DataSection data = yamlParser.parseText("single: 'Damage: .+ \\(([+-]?[0-9]+([.,][0-9]+)?)\\)'\n"
                + "plain: \\(([+-]?[0-9]+([.,][0-9]+)?)\\)");

        assertEquals(REGEX, data.getString("single"));
        assertEquals("\\(([+-]?[0-9]+([.,][0-9]+)?)\\)", data.getString("plain"));
    }

    @Test
    void parseText_doubleQuotedListEntries_unescapeBackslashes() {
        DataSection data = yamlParser.parseText("list:\n- \"a\\\\b\"\n- 'c\\d'\ninline: [\"e\\\\f\", 'g\\h']");

        assertEquals(java.util.List.of("a\\b", "c\\d"), data.getList("list"));
        assertEquals(java.util.List.of("e\\f", "g\\h"), data.getList("inline"));
    }

    @Test
    void parseText_doubleQuotedMultiline_unescapesBackslashes() {
        DataSection data = yamlParser.parseText("value: \"first \\\\(\n  second \\\\)\"");

        assertEquals("first \\( second \\)", data.getString("value"));
    }

    @Test
    void dump_roundTripsBackslashesAndQuotes() {
        DataSection data = new DataSection();
        data.set("regex", REGEX);
        data.set("apostrophe", "it's \\(x\\) and \\\\ \"quoted\"");
        data.set("key\"with'back\\slash", "value");
        data.set("list", java.util.List.of(REGEX, "it's \\\\"));

        StringBuilder builder = new StringBuilder();
        yamlParser.dump(data, builder, 0, '\'');
        DataSection reloaded = yamlParser.parseText(builder.toString());

        assertEquals(REGEX, reloaded.getString("regex"));
        assertEquals("it's \\(x\\) and \\\\ \"quoted\"", reloaded.getString("apostrophe"));
        assertEquals("value", reloaded.getString("key\"with'back\\slash"));
        assertEquals(java.util.List.of(REGEX, "it's \\\\"), reloaded.getList("list"));
    }

    @Test
    void parseText_list_parsesWithMultilineEntry() {
        String text =
                "list:\n  - This is a\n    multi: line\n    entry\n  - This is a single line entry\ndummy: data after";

        DataSection data = yamlParser.parseText(text);

        assertEquals("This is a multi: line entry", data.getList("list").get(0));
        assertEquals("This is a single line entry", data.getList("list").get(1));
    }

    @Test
    void parseText_list_parsesWithQuotedMultilineEntry() {
        String text =
                "list:\n  - 'This is a\n    multi: line\n    entry'\n  - This is a single line entry\ndummy: data after";

        DataSection data = yamlParser.parseText(text);

        assertEquals("This is a multi: line entry", data.getList("list").get(0));
        assertEquals("This is a single line entry", data.getList("list").get(1));
        assertEquals("data after", data.getString("dummy"));
    }

    @Test
    void parseText_list_parsesPipedMultilineEntry() {
        String text =
                "list:\n  - |\n    This is a\n    multi: line\n    entry\n  - This is a single line entry\ndummy: data after";

        DataSection data = yamlParser.parseText(text);

        assertEquals("This is a\nmulti: line\nentry", data.getList("list").get(0));
        assertEquals("This is a single line entry", data.getList("list").get(1));
        assertEquals("data after", data.getString("dummy"));
    }

    @Test
    void parseText_list_parsesFoldedMultilineEntry() {
        String text =
                "list:\n  - >\n    This is a\n    multi: line\n    entry\n  - This is a single line entry\ndummy: data after";

        DataSection data = yamlParser.parseText(text);

        assertEquals("This is a multi: line entry", data.getList("list").get(0));
        assertEquals("This is a single line entry", data.getList("list").get(1));
        assertEquals("data after", data.getString("dummy"));
    }

    @Test
    void parse_parsesSapiDefaultConfig() {
        // Get fabled-config from classpath
        InputStream in = this.getClass().getClassLoader().getResourceAsStream("fabled-config.yml");
        assertNotNull(in);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in))) {
            StringBuilder builder = new StringBuilder();
            reader.lines().forEach(line -> builder.append(line).append("\n"));
            DataSection data = yamlParser.parseText(builder.toString());
            assertNotNull(data);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}