package com.localready.document;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.jayway.jsonpath.JsonPath;
import com.localready.TestcontainersConfiguration;
import com.localready.assessment.Assessment;
import com.localready.assessment.AssessmentRepository;
import com.localready.assessment.DocumentSnapshot;

/**
 * Document API on a real server with a real database and disk. A real server (not MockMvc)
 * because the multipart size limit is enforced by the server itself.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
@Import(TestcontainersConfiguration.class)
class DocumentFlowTest {

    private static final String SUPPLIER_A = "SUPPLIER:1:10";
    private static final String SUPPLIER_B = "SUPPLIER:2:11";
    private static final String REVIEWER = "REVIEWER:5:30";
    private static final String BUYER = "BUYER:4:30";
    private static final String OTHER_REVIEWER = "REVIEWER:8:31";
    private static final String ADMIN = "ADMIN:9:";
    private static final byte[] PDF = "%PDF-1.7 test".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] EXE = {'M', 'Z', (byte) 0x90, 0};

    @TempDir static Path uploads;

    @DynamicPropertySource
    static void storage(DynamicPropertyRegistry registry) {
        registry.add("app.storage.root", uploads::toString);
    }

    @Value("${local.server.port}") int port;
    @Autowired AssessmentRepository assessments;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void uploadListAndDownload() throws Exception {
        HttpResponse<String> created = upload(SUPPLIER_A, "belge ğ.pdf", PDF, "ISO_9001", "2026-01-01", "2099-01-01");

        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(JsonPath.<String>read(created.body(), "$.status")).isEqualTo("VALID");
        assertThat(JsonPath.<String>read(created.body(), "$.contentType")).isEqualTo("application/pdf");
        assertThat(JsonPath.<String>read(created.body(), "$.filename")).isEqualTo("belge ğ.pdf");

        String location = created.headers().firstValue("Location").orElseThrow();
        assertThat(get(SUPPLIER_A, location).statusCode()).isEqualTo(200);
        assertThat(get(SUPPLIER_A, "/api/documents").body()).contains("belge ğ.pdf");
        assertThat(get(SUPPLIER_B, "/api/documents").body()).doesNotContain("belge ğ.pdf");

        HttpResponse<String> file = get(SUPPLIER_A, location + "/file");
        assertThat(file.body()).isEqualTo("%PDF-1.7 test");
        assertThat(file.headers().firstValue("Content-Disposition").orElseThrow()).startsWith("attachment");
    }

    @Test
    void emptyExpiryMeansNoExpiry() throws Exception {
        HttpResponse<String> created = upload(SUPPLIER_A, "tax.pdf", PDF, "TAX_CERTIFICATE", "2026-01-01", "");

        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(JsonPath.<String>read(created.body(), "$.expiryDate")).isNull();
    }

    @Test
    @DisplayName("TC-15 (error): a 30 MB file and an .exe renamed to .pdf are rejected with 400")
    void tooLargeOrWrongTypeIsRejected() throws Exception {
        long before = storedFiles();
        byte[] large = Arrays.copyOf(PDF, 30 * 1024 * 1024);

        HttpResponse<String> tooLarge = upload(SUPPLIER_A, "big.pdf", large, "ISO_9001", "2026-01-01", "2099-01-01");
        assertThat(tooLarge.statusCode()).isEqualTo(400);
        assertThat(JsonPath.<String>read(tooLarge.body(), "$.detail")).contains("10 MB");

        HttpResponse<String> exe = upload(SUPPLIER_A, "iso.pdf", EXE, "ISO_9001", "2026-01-01", "2099-01-01");
        assertThat(exe.statusCode()).isEqualTo(400);
        assertThat(JsonPath.<String>read(exe.body(), "$.detail")).contains("PDF, JPG or PNG");

        assertThat(storedFiles()).isEqualTo(before);
    }

    @Test
    void fileOfExactlyTenMegabytesIsAccepted() throws Exception {
        byte[] content = Arrays.copyOf(PDF, 10 * 1024 * 1024);

        assertThat(upload(SUPPLIER_A, "max.pdf", content, "ISO_9001", "2026-01-01", "2099-01-01").statusCode())
                .isEqualTo(201);
    }

    @Test
    void unknownTypeAndBadDatesAreRejected() throws Exception {
        assertThat(upload(SUPPLIER_A, "a.pdf", PDF, "NOPE", "2026-01-01", "2099-01-01").statusCode()).isEqualTo(400);
        assertThat(upload(SUPPLIER_A, "a.pdf", PDF, "ISO_9001", "2026-01-01", "2025-01-01").statusCode())
                .isEqualTo(400);
        assertThat(upload(SUPPLIER_A, "a.pdf", PDF, "ISO_9001", "not-a-date", "").statusCode()).isEqualTo(400);
    }

    @Test
    @DisplayName("TC-16: supplier A cannot download supplier B's document (403)")
    void otherSuppliersDocumentIsForbidden() throws Exception {
        String location = upload(SUPPLIER_B, "b.pdf", PDF, "ISO_9001", "2026-01-01", "2099-01-01")
                .headers().firstValue("Location").orElseThrow();

        assertThat(get(SUPPLIER_A, location + "/file").statusCode()).isEqualTo(403);
        assertThat(get(SUPPLIER_A, location).statusCode()).isEqualTo(403);
        assertThat(get(SUPPLIER_B, location + "/file").statusCode()).isEqualTo(200);
        assertThat(get(ADMIN, location + "/file").statusCode()).isEqualTo(200);
    }

    @Test
    @DisplayName("The buyer side opens a document only after its own evaluation used it")
    void buyerSideOpensOnlyEvaluatedDocuments() throws Exception {
        String evaluated = uploadAndLocate(SUPPLIER_A, "used.pdf");
        String notEvaluated = uploadAndLocate(SUPPLIER_A, "unused.pdf");
        String otherSuppliers = uploadAndLocate(SUPPLIER_B, "b.pdf");
        assertThat(get(REVIEWER, evaluated + "/file").statusCode()).isEqualTo(403);

        // Supplier 10's assessment at buyer 30. The last id is supplier 11's: it must not open through it.
        Assessment assessment = Assessment.draft(10L, 30L, 20L);
        assessment.submit();
        assessment.startReview();
        assessment.recordEvaluation(List.of(), List.of(snapshot(evaluated), snapshot(otherSuppliers)), Instant.now());
        assessments.save(assessment);

        assertThat(get(REVIEWER, evaluated).statusCode()).isEqualTo(200);
        assertThat(get(REVIEWER, evaluated + "/file").body()).isEqualTo("%PDF-1.7 test");
        assertThat(get(BUYER, evaluated + "/file").statusCode()).isEqualTo(200);
        assertThat(get(OTHER_REVIEWER, evaluated + "/file").statusCode()).isEqualTo(403);
        assertThat(get(REVIEWER, notEvaluated + "/file").statusCode()).isEqualTo(403);
        assertThat(get(REVIEWER, otherSuppliers + "/file").statusCode()).isEqualTo(403);
        assertThat(get(REVIEWER, "/api/documents").statusCode()).isEqualTo(403);   // no list of a supplier's files
    }

    @Test
    void onlySuppliersUploadAndLoginIsRequired() throws Exception {
        assertThat(upload(REVIEWER, "a.pdf", PDF, "ISO_9001", "2026-01-01", "").statusCode()).isEqualTo(403);
        assertThat(get("", "/api/documents").statusCode()).isEqualTo(401);
        assertThat(get(SUPPLIER_A, "/api/documents/999999").statusCode()).isEqualTo(404);
    }

    @Test
    void catalogListsTheSharedCodes() throws Exception {
        assertThat(JsonPath.<List<String>>read(get(REVIEWER, "/api/documents/types").body(), "$[*].code"))
                .containsExactlyInAnyOrder("ISO_9001", "ISO_14001", "ISO_45001", "OHSAS_18001",
                        "TAX_CERTIFICATE", "TRADE_REGISTRATION");
    }

    // ---- helpers ---------------------------------------------------------------------------

    private String uploadAndLocate(String supplier, String filename) throws Exception {
        return upload(supplier, filename, PDF, "ISO_9001", "2026-01-01", "2099-01-01")
                .headers().firstValue("Location").orElseThrow();
    }

    private static DocumentSnapshot snapshot(String location) {
        long id = Long.parseLong(location.substring(location.lastIndexOf('/') + 1));
        return new DocumentSnapshot(id, "ISO_9001", LocalDate.parse("2026-01-01"), LocalDate.parse("2099-01-01"), null);
    }

    private static long storedFiles() throws IOException {
        try (var files = Files.list(uploads)) {
            return files.count();
        }
    }

    private HttpRequest.Builder request(String user, String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).header("X-Dev-User", user);
    }

    private HttpResponse<String> get(String user, String path) throws Exception {
        return http.send(request(user, path).build(), BodyHandlers.ofString());
    }

    private HttpResponse<String> upload(String user, String filename, byte[] content, String type,
                                        String issued, String expires) throws Exception {
        String boundary = "test-boundary";
        var body = new ByteArrayOutputStream();
        for (var field : Map.of("typeCode", type, "issueDate", issued, "expiryDate", expires).entrySet()) {
            body.writeBytes(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + field.getKey()
                    + "\"\r\n\r\n" + field.getValue() + "\r\n").getBytes(StandardCharsets.UTF_8));
        }
        body.writeBytes(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + filename
                + "\"\r\nContent-Type: application/pdf\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.writeBytes(content);
        body.writeBytes(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return http.send(request(user, "/api/documents")
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(BodyPublishers.ofByteArray(body.toByteArray())).build(), BodyHandlers.ofString());
    }
}
