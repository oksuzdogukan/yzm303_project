package com.localready.document.web;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.localready.document.Document;
import com.localready.document.DocumentService;
import com.localready.document.validation.Upload;
import com.localready.document.web.DocumentResponses.Detail;
import com.localready.document.web.DocumentResponses.Type;
import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.CurrentUserProvider;

/** REST API for supplier documents. The supplier is always taken from the login, never from the form. */
@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService service;
    private final DocumentAccess access;
    private final CurrentUserProvider users;
    private final Clock clock;

    public DocumentController(DocumentService service, DocumentAccess access, CurrentUserProvider users, Clock clock) {
        this.service = service;
        this.access = access;
        this.users = users;
        this.clock = clock;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Detail> upload(@RequestParam MultipartFile file,
                                         @RequestParam String typeCode,
                                         @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate issueDate,
                                         @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE)
                                         LocalDate expiryDate) throws IOException {
        CurrentUser user = users.current();
        access.requireSupplier(user);
        var upload = new Upload(typeCode, issueDate, expiryDate, file.getOriginalFilename(), file.getBytes());
        Document created = service.upload(user.organizationId(), upload, user.userId());
        return ResponseEntity.created(URI.create("/api/documents/" + created.id())).body(detail(created));
    }

    /** The supplier's own documents, newest first. */
    @GetMapping
    public List<Detail> list() {
        CurrentUser user = users.current();
        access.requireSupplier(user);
        return service.ofSupplier(user.organizationId()).stream().map(this::detail).toList();
    }

    /** The catalog, for the upload form and the criteria editor. */
    @GetMapping("/types")
    public List<Type> types() {
        users.current();   // any logged-in user
        return service.types().stream().map(Type::of).toList();
    }

    @GetMapping("/{id}")
    public Detail get(@PathVariable long id) {
        return detail(visible(id));
    }

    @GetMapping("/{id}/file")
    public ResponseEntity<byte[]> download(@PathVariable long id) {
        Document document = visible(id);
        var disposition = ContentDisposition.attachment()
                .filename(document.originalFilename(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(document.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(service.contentOf(document));
    }

    private Document visible(long id) {
        CurrentUser user = users.current();
        Document document = service.get(id);
        access.requireCanView(user, document);
        return document;
    }

    private Detail detail(Document document) {
        return Detail.of(document, LocalDate.now(clock));
    }
}
