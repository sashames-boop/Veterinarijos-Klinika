package web.controller;
import jakarta.validation.Valid;
import models.User;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import web.dto.CommentDTOs.*;
import web.service.CommentService;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/comments")
public class CommentController {
    private final CommentService service;
    public CommentController(CommentService service){this.service=service;}
    @GetMapping public List<CommentResponse> list(@RequestAttribute("currentUser") User user,
            @RequestParam(required=false) Integer companyId,@RequestParam(required=false) Integer employeeId) {
        return service.list(user,companyId,employeeId);
    }
    @PostMapping public ResponseEntity<CommentResponse> create(@RequestAttribute("currentUser") User user,
            @Valid @RequestBody CommentRequest request) {
        CommentResponse r=service.create(user,request);return ResponseEntity.created(URI.create("/api/comments/"+r.id())).body(r);
    }
    @GetMapping("/{id}") public CommentResponse get(@RequestAttribute("currentUser") User user,@PathVariable Integer id){return service.get(user,id);}
    @PutMapping("/{id}") public CommentResponse edit(@RequestAttribute("currentUser") User user,@PathVariable Integer id,
            @Valid @RequestBody EditCommentRequest request){return service.edit(user,id,request);}
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestAttribute("currentUser") User user,@PathVariable Integer id){service.delete(user,id);}
}
