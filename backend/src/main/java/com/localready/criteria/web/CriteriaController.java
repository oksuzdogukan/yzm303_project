package com.localready.criteria.web;

import com.localready.criteria.CriteriaService;
import com.localready.criteria.CriteriaQueryService;
import com.localready.criteria.web.CriteriaRequests.CreateSet;
import com.localready.criteria.web.CriteriaRequests.SaveRequirement;
import com.localready.criteria.web.CriteriaResponses.Created;
import com.localready.criteria.web.CriteriaResponses.SetSummary;
import com.localready.criteria.web.CriteriaResponses.VersionSummary;
import com.localready.criteria.web.CriteriaResponses.VersionDetail;
import com.localready.shared.security.CurrentUserProvider;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/criteria-sets")
public class CriteriaController {
    private final CriteriaService service;
    private final CriteriaQueryService queries;
    private final CurrentUserProvider users;

    public CriteriaController(CriteriaService service, CriteriaQueryService queries, CurrentUserProvider users) {
        this.service = service;
        this.queries = queries;
        this.users = users;
    }

    @GetMapping
    public List<?> list(@RequestParam(defaultValue="false") boolean open) {
        var user = users.current();
        return open ? queries.open(user) : queries.list(user);
    }

    @PostMapping
    public ResponseEntity<Created> create(@Valid @RequestBody CreateSet body) {
        long id = service.createSet(users.current(), body.name(), body.description());
        return created("/api/criteria-sets/"+id, id);
    }

    @GetMapping("/{setId}")
    public SetSummary get(@PathVariable long setId) {
        return queries.get(users.current(), setId);
    }

    @GetMapping("/{setId}/versions")
    public List<VersionSummary> versions(@PathVariable long setId) {
        return queries.versions(users.current(), setId);
    }

    @GetMapping("/{setId}/versions/{versionId}")
    public VersionDetail version(@PathVariable long setId,@PathVariable long versionId) {
        return queries.version(users.current(), setId, versionId);
    }

    @PostMapping("/{setId}/versions")
    public ResponseEntity<Created> draft(@PathVariable long setId) {
        long id = service.createDraft(users.current(), setId);
        return created("/api/criteria-sets/"+setId+"/versions/"+id, id);
    }

    @PostMapping("/{setId}/versions/{versionId}/requirements")
    public ResponseEntity<Created> add(@PathVariable long setId,@PathVariable long versionId,@Valid @RequestBody SaveRequirement body) {
        long id = service.addRequirement(users.current(), setId, versionId, body.toInput());
        return ResponseEntity.status(201).body(new Created(id));
    }

    @PutMapping("/{setId}/versions/{versionId}/requirements/{requirementId}")
    public ResponseEntity<Void> replace(@PathVariable long setId,@PathVariable long versionId,@PathVariable long requirementId,@Valid @RequestBody SaveRequirement body) {
        service.replaceRequirement(users.current(), setId, versionId, requirementId, body.toInput());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{setId}/versions/{versionId}/requirements/{requirementId}")
    public ResponseEntity<Void> remove(@PathVariable long setId,@PathVariable long versionId,@PathVariable long requirementId) {
        service.removeRequirement(users.current(), setId, versionId, requirementId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{setId}/versions/{versionId}/publish")
    public ResponseEntity<Void> publish(@PathVariable long setId,@PathVariable long versionId) {
        service.publish(users.current(), setId, versionId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{setId}/archive")
    public ResponseEntity<Void> archive(@PathVariable long setId) {
        service.archive(users.current(), setId);
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<Created> created(String path, long id) {
        return ResponseEntity.created(URI.create(path)).body(new Created(id));
    }
}
