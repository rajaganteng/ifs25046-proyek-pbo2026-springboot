package org.delcom.ifs25046springbootbimbingan;

import org.delcom.ifs25046springbootbimbingan.adapter.ai.OpenAiThesisService;
import org.delcom.ifs25046springbootbimbingan.domain.exception.DomainException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/** Menguji adapter AI terhadap server HTTP lokal palsu; tidak memanggil API sungguhan. */
class OpenAiThesisServiceTests {
    private HttpServer server;
    private String reply;
    private int status;

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            byte[] body = reply.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        status = 200;
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private String endpoint() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/v1/";
    }

    private static String wrap(String content) {
        return "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":" + quote(content) + "}}]}";
    }

    private static String quote(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }

    @Test
    void parsesSuggestionsFromPlainJson() {
        reply = wrap("[{\"title\":\"Tambah referensi\",\"category\":\"Bab 2\",\"suggestedDays\":7,\"reason\":\"kurang\"}]");
        var result = new OpenAiThesisService(endpoint(), "sk-test", "model").generateSuggestions("prompt");
        assertEquals(1, result.size());
        assertEquals("Tambah referensi", result.get(0).title());
        assertEquals(7, result.get(0).suggestedDays());
    }

    @Test
    void stripsMarkdownFenceAroundJson() {
        reply = wrap("```json\n[{\"title\":\"A\",\"category\":\"B\",\"suggestedDays\":3,\"reason\":\"\"}]\n```");
        assertEquals(1, new OpenAiThesisService(endpoint(), "sk-test", "model").generateSuggestions("p").size());
    }

    @Test
    void missingReasonBecomesEmptyString() {
        reply = wrap("[{\"title\":\"A\",\"category\":\"B\",\"suggestedDays\":3}]");
        assertEquals("", new OpenAiThesisService(endpoint(), "sk-test", "model").generateSuggestions("p")
                .get(0).reason());
    }

    @Test
    void httpErrorAndMalformedReplyBecomeDomainException() {
        status = 500;
        reply = "{}";
        var service = new OpenAiThesisService(endpoint(), "sk-test", "model");
        assertThrows(DomainException.class, () -> service.generateSuggestions("p"));
        status = 200;
        reply = "{\"tanpa\":\"choices\"}";
        assertThrows(DomainException.class, () -> service.generateSuggestions("p"));
        reply = wrap("bukan json array");
        assertThrows(DomainException.class, () -> service.generateSuggestions("p"));
        reply = wrap("{\"bukan\":\"array\"}");
        assertThrows(DomainException.class, () -> service.generateSuggestions("p"));
        reply = wrap("[{\"title\":\"A\"}]");
        assertThrows(DomainException.class, () -> service.generateSuggestions("p"));
    }

    @Test
    void missingConfigurationFailsFast() {
        assertThrows(DomainException.class, () -> new OpenAiThesisService(endpoint(), "key", "m")
                .generateSuggestions("p"));
        assertThrows(DomainException.class, () -> new OpenAiThesisService(endpoint(), "", "m")
                .generateSuggestions("p"));
        assertThrows(DomainException.class, () -> new OpenAiThesisService("  /  ", "sk", "m")
                .generateSuggestions("p"));
    }

    @Test
    void handlesNullAndFullyQualifiedEndpoints() {
        reply = wrap("[{\"title\":\"A\",\"category\":\"B\",\"suggestedDays\":1,\"reason\":\"\"}]");
        assertEquals(1, new OpenAiThesisService(endpoint() + "chat/completions", "sk-test", "m")
                .generateSuggestions("p").size());
        assertThrows(DomainException.class, () -> new OpenAiThesisService(null, "sk-test", "m")
                .generateSuggestions("p"));
        assertThrows(DomainException.class, () -> new OpenAiThesisService(endpoint(), null, "m")
                .generateSuggestions("p"));
    }

    @Test
    void interruptedRequestBecomesDomainException() {
        reply = wrap("[]");
        Thread.currentThread().interrupt();
        try {
            assertThrows(DomainException.class, () -> new OpenAiThesisService(endpoint(), "sk-test", "m")
                    .generateSuggestions("p"));
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void unreachableServerBecomesDomainException() {
        var service = new OpenAiThesisService("http://127.0.0.1:1/v1", "sk-test", "m");
        assertThrows(DomainException.class, () -> service.generateSuggestions("p"));
    }
}
