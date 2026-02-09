package uk.starlake.nunjucks;

import uk.starlake.nunjucks.exception.TemplateNotFoundException;
import uk.starlake.nunjucks.exception.TemplateSyntaxException;
import uk.starlake.nunjucks.loader.ClasspathTemplateLoader;
import uk.starlake.nunjucks.loader.StringTemplateLoader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class NunjucksEngineTest {

    private NunjucksEngine engine;

    @BeforeEach
    void setUp() {
        engine = NunjucksEngine.builder()
                .templateLoader(new ClasspathTemplateLoader("/templates/"))
                .autoescape(false)
                .build();
    }

    // === Basic rendering ===

    @Test
    void testSimpleVariable() {
        String result = engine.renderString("Hello, {{ name }}!", Map.of("name", "World"));
        assertEquals("Hello, World!", result);
    }

    @Test
    void testRenderFromFile() {
        String result = engine.render("hello.njk", Map.of("name", "World"));
        assertEquals("Hello, World!\n", result);
    }

    @Test
    void testMultipleVariables() {
        String result = engine.renderString("{{ first }} {{ last }}", Map.of("first", "John", "last", "Doe"));
        assertEquals("John Doe", result);
    }

    @Test
    void testNullModel() {
        String result = engine.renderString("Hello!", null);
        assertEquals("Hello!", result);
    }

    // === If/Elif/Else ===

    @Test
    void testIfTrue() {
        String result = engine.renderString("{% if show %}visible{% endif %}", Map.of("show", true));
        assertEquals("visible", result);
    }

    @Test
    void testIfFalse() {
        String result = engine.renderString("{% if show %}visible{% endif %}", Map.of("show", false));
        assertEquals("", result);
    }

    @Test
    void testIfElse() {
        String result = engine.renderString("{% if show %}yes{% else %}no{% endif %}", Map.of("show", false));
        assertEquals("no", result);
    }

    @Test
    void testIfElif() {
        String tmpl = "{% if x == 1 %}one{% elif x == 2 %}two{% else %}other{% endif %}";
        assertEquals("one", engine.renderString(tmpl, Map.of("x", 1L)));
        assertEquals("two", engine.renderString(tmpl, Map.of("x", 2L)));
        assertEquals("other", engine.renderString(tmpl, Map.of("x", 3L)));
    }

    // === For loops ===

    @Test
    void testForLoop() {
        String result = engine.renderString(
                "{% for item in items %}{{ item }} {% endfor %}",
                Map.of("items", List.of("a", "b", "c")));
        assertEquals("a b c ", result);
    }

    @Test
    void testForLoopIndex() {
        String result = engine.renderString(
                "{% for item in items %}{{ loop.index }}:{{ item }} {% endfor %}",
                Map.of("items", List.of("a", "b")));
        assertEquals("1:a 2:b ", result);
    }

    @Test
    void testForLoopEmpty() {
        String result = engine.renderString(
                "{% for item in items %}{{ item }}{% else %}empty{% endfor %}",
                Map.of("items", List.of()));
        assertEquals("empty", result);
    }

    @Test
    void testForLoopFirst() {
        String result = engine.renderString(
                "{% for item in items %}{% if loop.first %}[{% endif %}{{ item }}{% if loop.last %}]{% endif %}{% endfor %}",
                Map.of("items", List.of("a", "b", "c")));
        assertEquals("[abc]", result);
    }

    // === Template inheritance ===

    @Test
    void testExtends() {
        String result = engine.render("child.njk",
                Map.of("pageTitle", "Test Page", "heading", "Hello", "message", "World"));
        assertTrue(result.contains("<title>Test Page</title>"));
        assertTrue(result.contains("<h1>Hello</h1>"));
        assertTrue(result.contains("<p>World</p>"));
    }

    // === Include ===

    @Test
    void testInclude() {
        String result = engine.render("with_include.njk",
                Map.of("content", "Main content", "footer", "Footer text"));
        assertTrue(result.contains("<main>Main content</main>"));
        assertTrue(result.contains("<footer>Footer text</footer>"));
    }

    @Test
    void testIncludeIgnoreMissing() {
        String result = engine.renderString(
                "before{% include \"nonexistent.njk\" ignore missing %}after", Map.of());
        assertEquals("beforeafter", result);
    }

    // === Macros ===

    @Test
    void testMacro() {
        String tmpl = "{% macro greet(name) %}Hello, {{ name }}!{% endmacro %}{{ greet(\"World\") }}";
        String result = engine.renderString(tmpl, Map.of());
        assertEquals("Hello, World!", result);
    }

    @Test
    void testMacroDefaultArgs() {
        String tmpl = "{% macro greet(name=\"World\") %}Hello, {{ name }}!{% endmacro %}{{ greet() }}";
        String result = engine.renderString(tmpl, Map.of());
        assertEquals("Hello, World!", result);
    }

    // === Import ===

    @Test
    void testImport() {
        String result = engine.render("with_import.njk", Map.of());
        assertTrue(result.contains("<input"));
        assertTrue(result.contains("name=\"username\""));
    }

    // === Filters ===

    @Test
    void testUpperFilter() {
        assertEquals("HELLO", engine.renderString("{{ name | upper }}", Map.of("name", "hello")));
    }

    @Test
    void testLowerFilter() {
        assertEquals("hello", engine.renderString("{{ name | lower }}", Map.of("name", "HELLO")));
    }

    @Test
    void testCapitalizeFilter() {
        assertEquals("Hello world", engine.renderString("{{ s | capitalize }}", Map.of("s", "hello WORLD")));
    }

    @Test
    void testTrimFilter() {
        assertEquals("hello", engine.renderString("{{ s | trim }}", Map.of("s", "  hello  ")));
    }

    @Test
    void testReplaceFilter() {
        assertEquals("hello world", engine.renderString("{{ s | replace(\"foo\", \"world\") }}", Map.of("s", "hello foo")));
    }

    @Test
    void testJoinFilter() {
        assertEquals("a, b, c", engine.renderString("{{ items | join(\", \") }}", Map.of("items", List.of("a", "b", "c"))));
    }

    @Test
    void testLengthFilter() {
        assertEquals("3", engine.renderString("{{ items | length }}", Map.of("items", List.of(1, 2, 3))));
    }

    @Test
    void testFirstLastFilter() {
        assertEquals("a", engine.renderString("{{ items | first }}", Map.of("items", List.of("a", "b", "c"))));
        assertEquals("c", engine.renderString("{{ items | last }}", Map.of("items", List.of("a", "b", "c"))));
    }

    @Test
    void testDefaultFilter() {
        assertEquals("fallback", engine.renderString("{{ missing | default(\"fallback\") }}", Map.of()));
    }

    @Test
    void testChainedFilters() {
        assertEquals("HELLO", engine.renderString("{{ s | trim | upper }}", Map.of("s", "  hello  ")));
    }

    @Test
    void testSortFilter() {
        assertEquals("1, 2, 3", engine.renderString("{{ items | sort | join(\", \") }}", Map.of("items", List.of("3", "1", "2"))));
    }

    @Test
    void testReverseFilter() {
        assertEquals("c, b, a", engine.renderString("{{ items | reverse | join(\", \") }}", Map.of("items", List.of("a", "b", "c"))));
    }

    // === Autoescape ===

    @Test
    void testAutoescapeOn() {
        NunjucksEngine escaped = NunjucksEngine.builder()
                .templateLoader(new ClasspathTemplateLoader("/templates/"))
                .autoescape(true)
                .build();
        String result = escaped.renderString("{{ html }}", Map.of("html", "<b>bold</b>"));
        assertEquals("&lt;b&gt;bold&lt;/b&gt;", result);
    }

    @Test
    void testSafeFilter() {
        NunjucksEngine escaped = NunjucksEngine.builder()
                .templateLoader(new ClasspathTemplateLoader("/templates/"))
                .autoescape(true)
                .build();
        String result = escaped.renderString("{{ html | safe }}", Map.of("html", "<b>bold</b>"));
        assertEquals("<b>bold</b>", result);
    }

    // === Expressions ===

    @Test
    void testArithmetic() {
        assertEquals("5", engine.renderString("{{ 2 + 3 }}", Map.of()));
        assertEquals("6", engine.renderString("{{ 2 * 3 }}", Map.of()));
    }

    @Test
    void testComparisons() {
        assertEquals("yes", engine.renderString("{% if 1 < 2 %}yes{% endif %}", Map.of()));
        assertEquals("yes", engine.renderString("{% if 2 == 2 %}yes{% endif %}", Map.of()));
    }

    @Test
    void testStringConcat() {
        assertEquals("hello world", engine.renderString("{{ \"hello\" ~ \" \" ~ \"world\" }}", Map.of()));
    }

    @Test
    void testTernary() {
        assertEquals("yes", engine.renderString("{{ \"yes\" if true else \"no\" }}", Map.of()));
        assertEquals("no", engine.renderString("{{ \"yes\" if false else \"no\" }}", Map.of()));
    }

    @Test
    void testInOperator() {
        assertEquals("yes", engine.renderString("{% if \"a\" in items %}yes{% endif %}", Map.of("items", List.of("a", "b"))));
    }

    @Test
    void testMemberAccess() {
        assertEquals("bar", engine.renderString("{{ obj.foo }}", Map.of("obj", Map.of("foo", "bar"))));
    }

    @Test
    void testComputedMemberAccess() {
        assertEquals("bar", engine.renderString("{{ obj[\"foo\"] }}", Map.of("obj", Map.of("foo", "bar"))));
    }

    // === Set ===

    @Test
    void testSet() {
        assertEquals("42", engine.renderString("{% set x = 42 %}{{ x }}", Map.of()));
    }

    @Test
    void testBlockSet() {
        assertEquals("hello world", engine.renderString("{% set x %}hello world{% endset %}{{ x }}", Map.of()));
    }

    // === Raw ===

    @Test
    void testRaw() {
        String result = engine.renderString("{% raw %}{{ not_rendered }}{% endraw %}", Map.of());
        assertTrue(result.contains("{{ not_rendered }}") || result.contains("not_rendered"));
    }

    // === Range ===

    @Test
    void testRange() {
        assertEquals("0 1 2 ", engine.renderString("{% for i in range(3) %}{{ i }} {% endfor %}", Map.of()));
    }

    // === Error handling ===

    @Test
    void testTemplateNotFound() {
        assertThrows(TemplateNotFoundException.class, () -> engine.render("nonexistent.njk", Map.of()));
    }

    @Test
    void testSyntaxError() {
        assertThrows(TemplateSyntaxException.class, () -> engine.renderString("{{ }}", Map.of()));
    }

    // === Custom filter ===

    @Test
    void testCustomFilter() {
        engine.addFilter("double", (value, args) -> {
            String s = String.valueOf(value);
            return s + s;
        });
        assertEquals("hellohello", engine.renderString("{{ name | double }}", Map.of("name", "hello")));
    }

    // === Custom global ===

    @Test
    void testCustomGlobal() {
        engine.addGlobal("siteName", "My Site");
        assertEquals("My Site", engine.renderString("{{ siteName }}", Map.of()));
    }

    // === Caching ===

    @Test
    void testCaching() {
        engine.render("hello.njk", Map.of("name", "World"));
        // Second render should use cache
        String result = engine.render("hello.njk", Map.of("name", "Cached"));
        assertEquals("Hello, Cached!\n", result);
    }

    @Test
    void testClearCache() {
        engine.render("hello.njk", Map.of("name", "World"));
        engine.clearCache();
        String result = engine.render("hello.njk", Map.of("name", "Fresh"));
        assertEquals("Hello, Fresh!\n", result);
    }
}
