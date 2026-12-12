package org.delcom.ifs25046springbootbimbingan.adapter.ai;

import org.delcom.ifs25046springbootbimbingan.domain.exception.DomainException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Menguji helper respons AI dan parser JSON tanpa memanggil jaringan. */
class OpenAiResponseParsingTests {

    private static String content(String raw) {
        return OpenAiThesisService.extractContent(Map.of("choices",
                List.of(Map.of("message", Map.of("content", raw)))));
    }

    @Test
    void successfulStatusCoversBothBoundaries() {
        assertTrue(OpenAiThesisService.isSuccessfulStatus(200));
        assertTrue(OpenAiThesisService.isSuccessfulStatus(299));
        assertFalse(OpenAiThesisService.isSuccessfulStatus(199));
        assertFalse(OpenAiThesisService.isSuccessfulStatus(300));
    }

    @Test
    void extractContentRejectsEveryMalformedShape() {
        assertThrows(DomainException.class, () -> OpenAiThesisService.extractContent(null));
        assertThrows(DomainException.class, () -> OpenAiThesisService.extractContent("bukan-map"));
        assertThrows(DomainException.class, () -> OpenAiThesisService.extractContent(Map.of()));
        assertThrows(DomainException.class,
                () -> OpenAiThesisService.extractContent(Map.of("choices", "bukan-list")));
        assertThrows(DomainException.class,
                () -> OpenAiThesisService.extractContent(Map.of("choices", List.of())));
        assertThrows(DomainException.class,
                () -> OpenAiThesisService.extractContent(Map.of("choices", List.of("bukan-map"))));
        assertThrows(DomainException.class,
                () -> OpenAiThesisService.extractContent(Map.of("choices",
                        List.of(Map.of("message", "bukan-map")))));
        assertThrows(DomainException.class,
                () -> OpenAiThesisService.extractContent(Map.of("choices",
                        List.of(Map.of("message", Map.of("content", 5))))));
    }

    @Test
    void extractContentStripsPlainAndMarkdownFences() {
        assertEquals("[1]", content("```json\n[1]\n```"));
        assertEquals("[1]", content("```\n[1]```"));
        assertEquals("plain", content("  plain  "));
    }

    @Test
    void parseSuggestionsRejectsInvalidItemShapes() {
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseSuggestions("{}"));
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseSuggestions("[1]"));
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseSuggestions(
                "[{\"title\":1,\"category\":\"c\",\"suggestedDays\":2}]"));
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseSuggestions(
                "[{\"title\":\"t\",\"category\":1,\"suggestedDays\":2}]"));
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseSuggestions(
                "[{\"title\":\"t\",\"category\":\"c\",\"suggestedDays\":\"dua\"}]"));
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseSuggestions(
                "[{\"title\":\"t\",\"category\":\"c\",\"suggestedDays\":1.5}]"));
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseSuggestions(
                "[{\"title\":\"t\",\"category\":\"c\",\"suggestedDays\":99999999999}]"));
    }

    @Test
    void nonStringReasonFallsBackToEmptyString() {
        var result = OpenAiThesisService.parseSuggestions(
                "[{\"title\":\"t\",\"category\":\"c\",\"suggestedDays\":2,\"reason\":5}]");
        assertEquals("", result.get(0).reason());
    }

    @Test
    void parseJsonRejectsTrailingGarbageAndEmptyText() {
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseJson("[1] sisa"));
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseJson("1e2x"));
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseJson(""));
    }

    @Test
    void stringifyHandlesEveryValueTypeAndEscape() {
        assertEquals("\"a\\\"b\\\\c\\b\\f\\n\\r\\t\\u0001\"",
                OpenAiThesisService.Json.stringify("a\"b\\c\b\f\n\r\t" + (char) 1));
        assertEquals("7", OpenAiThesisService.Json.stringify(7));
        assertEquals("true", OpenAiThesisService.Json.stringify(true));
        assertEquals("false", OpenAiThesisService.Json.stringify(false));
        assertEquals("null", OpenAiThesisService.Json.stringify(null));
        assertEquals("{\"1\":\"x\"}", OpenAiThesisService.Json.stringify(Map.of(1, "x")));
        assertEquals("[\"a\",1,true,null]",
                OpenAiThesisService.Json.stringify(Arrays.asList("a", 1, true, null)));
        Map<String, Object> nested = new LinkedHashMap<>();
        nested.put("list", List.of(Map.of("k", "v")));
        assertEquals("{\"list\":[{\"k\":\"v\"}]}", OpenAiThesisService.Json.stringify(nested));
    }

    @Test
    void parserReadsObjectsArraysAndNestedValues() {
        assertEquals(Map.of(), OpenAiThesisService.Json.parse("{}"));
        assertEquals(List.of(), OpenAiThesisService.Json.parse(" [ ] "));
        Map<?, ?> parsed = (Map<?, ?>) OpenAiThesisService.Json.parse(
                "{\"a\":1,\"b\":[true,false,null],\"c\":{\"d\":\"x\"}}");
        assertEquals(new BigDecimal("1"), parsed.get("a"));
        assertEquals(Arrays.asList(true, false, null), parsed.get("b"));
        assertEquals(Map.of("d", "x"), parsed.get("c"));
    }

    @Test
    void parserReadsAllNumberFormsAndLiterals() {
        assertEquals(new BigDecimal("12"), OpenAiThesisService.Json.parse("12"));
        assertEquals(new BigDecimal("-1.5"), OpenAiThesisService.Json.parse("-1.5"));
        assertEquals(new BigDecimal("1.5e+2"), OpenAiThesisService.Json.parse("1.5e+2"));
        assertEquals(new BigDecimal("1E2"), OpenAiThesisService.Json.parse("1E2"));
        assertEquals(new BigDecimal("1e-2"), OpenAiThesisService.Json.parse("1e-2"));
        assertEquals(Boolean.TRUE, OpenAiThesisService.Json.parse("true"));
        assertEquals(Boolean.FALSE, OpenAiThesisService.Json.parse("false"));
        assertNull(OpenAiThesisService.Json.parse("null"));
        assertEquals("x", OpenAiThesisService.Json.parse(" \t\n\r \"x\"  "));
    }

    @Test
    void parserDecodesEveryEscapeSequence() {
        assertEquals("\"\\/\b\f\n\r\tA",
                OpenAiThesisService.Json.parse("\"\\\"\\\\\\/\\b\\f\\n\\r\\t\\u0041\""));
    }

    @Test
    void parserRejectsMalformedJson() {
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseJson("tru"));
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseJson("fals"));
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseJson("nul"));
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseJson("x"));
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseJson("{"));
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseJson("{\"a\" 1}"));
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseJson("{\"a\":1"));
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseJson("[1"));
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseJson("\"abc"));
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseJson("\"a\\"));
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseJson("\"\\q\""));
        assertThrows(DomainException.class, () -> OpenAiThesisService.parseJson("\"\\u12\""));
    }
}
