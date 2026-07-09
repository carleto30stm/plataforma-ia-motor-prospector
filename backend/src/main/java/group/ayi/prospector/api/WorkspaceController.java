package group.ayi.prospector.api;

import group.ayi.prospector.domain.workspace.Workspace;
import group.ayi.prospector.domain.workspace.WorkspaceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

/** Workspaces: the root container that isolates a user's knowledge and results. */
@RestController
@RequestMapping("/api/workspaces")
public class WorkspaceController {

    private final WorkspaceRepository workspaces;

    public WorkspaceController(WorkspaceRepository workspaces) {
        this.workspaces = workspaces;
    }

    @PostMapping
    public Workspace create(@RequestBody CreateWorkspaceRequest request) {
        if (request.owner() == null || request.owner().isBlank()
                || request.name() == null || request.name().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "owner and name are required");
        }
        return workspaces.save(new Workspace(UUID.randomUUID().toString(), request.owner(), request.name()));
    }

    @GetMapping
    public List<Workspace> list() {
        return workspaces.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Workspace> get(@PathVariable String id) {
        return ResponseEntity.of(workspaces.findById(id));
    }

    public record CreateWorkspaceRequest(String owner, String name) {
    }
}
