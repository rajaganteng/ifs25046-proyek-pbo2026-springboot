package org.delcom.ifs25046springbootbimbingan;

import org.delcom.ifs25046springbootbimbingan.adapter.ai.OpenAiThesisService;
import org.delcom.ifs25046springbootbimbingan.adapter.repository.InMemoryBimbinganRepository;
import org.delcom.ifs25046springbootbimbingan.adapter.repository.InMemoryRevisionTaskRepository;
import org.delcom.ifs25046springbootbimbingan.adapter.repository.InMemoryThesisRepository;
import org.delcom.ifs25046springbootbimbingan.domain.entity.BimbinganType;
import org.delcom.ifs25046springbootbimbingan.domain.entity.Role;
import org.delcom.ifs25046springbootbimbingan.domain.entity.TaskSource;
import org.delcom.ifs25046springbootbimbingan.domain.entity.User;
import org.delcom.ifs25046springbootbimbingan.domain.exception.DomainException;
import org.delcom.ifs25046springbootbimbingan.usecase.BimbinganUseCase;
import org.delcom.ifs25046springbootbimbingan.usecase.RevisionTaskUseCase;
import org.delcom.ifs25046springbootbimbingan.usecase.ThesisAiUseCase;
import org.delcom.ifs25046springbootbimbingan.usecase.ThesisUseCase;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integrasi end-to-end: usecase -> adapter OpenAI (HTTP sungguhan ke server lokal) -> preview -> simpan.
 * Tidak memanggil API AI eksternal, sehingga aman dijalankan di CI.
 */
class AiIntegrationTests {
    private HttpServer server;
    private final AtomicReference<String> lastRequestBody = new AtomicReference<>();
    private String aiReply;
    private int aiStatus;

    private ThesisUseCase thesisUseCase;
    private BimbinganUseCase bimbinganUseCase;
    private RevisionTaskUseCase taskUseCase;
    private InMemoryRevisionTaskRepository taskRepo;
    private InMemoryBimbinganRepository bimbinganRepo;
    private User student;

    @BeforeEach
    void setUp() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            lastRequestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = aiReply.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(aiStatus, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        aiStatus = 200;
        aiReply = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"[{\\\"title\\\":\\\"Tambah 5 jurnal\\\","
                + "\\\"category\\\":\\\"Bab 2\\\",\\\"suggestedDays\\\":7,\\\"reason\\\":\\\"referensi kurang\\\"}]\"}}]}";

        var theses = new InMemoryThesisRepository();
        var bimbingan = new InMemoryBimbinganRepository();
        bimbinganRepo = bimbingan;
        taskRepo = new InMemoryRevisionTaskRepository();
        thesisUseCase = new ThesisUseCase(theses, bimbingan);
        bimbinganUseCase = new BimbinganUseCase(bimbingan, thesisUseCase);
        taskUseCase = new RevisionTaskUseCase(taskRepo, thesisUseCase);
        student = TestFixtures.user(1, Role.USER);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private ThesisAiUseCase aiUseCase() {
        String endpoint = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1";
        return new ThesisAiUseCase(new OpenAiThesisService(endpoint, "sk-test", "model"), taskRepo,
                bimbinganRepo, thesisUseCase);
    }

    @Test
    void promptCarriesThesisContextAndRecentNotes() {
        var thesis = thesisUseCase.create(student, "Sistem Bimbingan AI", "Kecerdasan Buatan",
                "Dr. Dosen", 40, 60, LocalDate.of(2027, 3, 1), null);
        bimbinganUseCase.record(student, thesis.id(), BimbinganType.TATAP_MUKA, 45,
                "Revisi rumusan masalah", null);

        var suggestions = aiUseCase().generateSuggestions(student, thesis.id(), "Rekomendasi revisi bulan ini");

        assertEquals(1, suggestions.size());
        String sent = lastRequestBody.get();
        assertTrue(sent.contains("Sistem Bimbingan AI"), "judul TA harus ikut terkirim");
        assertTrue(sent.contains("Revisi rumusan masalah"), "catatan bimbingan harus ikut terkirim");
        assertTrue(sent.contains("Rekomendasi revisi bulan ini"), "permintaan pengguna harus ikut terkirim");
    }

    @Test
    void previewThenApplySavesSelectedSuggestionsAsAiTasks() {
        var thesis = thesisUseCase.create(student, "Judul", "Bidang", "Dosen", 0, 0, null, null);
        var ai = aiUseCase();

        var preview = ai.generateSuggestions(student, thesis.id(), "revisi");
        assertTrue(taskUseCase.listForThesis(student, thesis.id()).isEmpty(), "preview belum boleh menyimpan");

        var saved = ai.apply(student, thesis.id(), preview);
        assertEquals(1, saved.size());
        assertEquals(TaskSource.AI, saved.get(0).source());
        assertEquals("Bab 2: Tambah 5 jurnal", taskUseCase.listForThesis(student, thesis.id()).get(0).title());
    }

    @Test
    void aiServiceFailureSurfacesAsDomainExceptionForTheUi() {
        var thesis = thesisUseCase.create(student, "Judul", "Bidang", "Dosen", 0, 0, null, null);
        aiStatus = 503;
        aiReply = "{}";
        var ai = aiUseCase();
        assertThrows(DomainException.class, () -> ai.generateSuggestions(student, thesis.id(), "revisi"));
    }

    @Test
    void otherStudentCannotUseAiOnThesis() {
        var thesis = thesisUseCase.create(student, "Judul", "Bidang", "Dosen", 0, 0, null, null);
        User intruder = TestFixtures.user(2, Role.USER);
        assertThrows(Exception.class, () -> aiUseCase().generateSuggestions(intruder, thesis.id(), "revisi"));
        assertNotNull(thesis);
    }
}
