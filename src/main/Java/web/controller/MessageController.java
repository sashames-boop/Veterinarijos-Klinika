package web.controller;
import jakarta.validation.Valid;
import models.User;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import web.dto.MessageDTOs.*;
import web.service.MessageService;
import java.net.URI;
import java.util.*;

@RestController
@RequestMapping("/api")
public class MessageController {
    private final MessageService service;
    public MessageController(MessageService service) { this.service = service; }
    @GetMapping("/registrations/{id}/messages")
    public List<MessageResponse> list(@RequestAttribute("currentUser") User user, @PathVariable Integer id) { return service.list(user,id); }
    @GetMapping("/registrations/{id}/messages/unread-count")
    public Map<String,Long> unread(@RequestAttribute("currentUser") User user, @PathVariable Integer id) {
        return Map.of("count",service.unread(user,id));
    }
    @PostMapping("/registrations/{id}/messages")
    public ResponseEntity<MessageResponse> send(@RequestAttribute("currentUser") User user, @PathVariable Integer id,
            @Valid @RequestBody MessageRequest request) {
        MessageResponse result=service.send(user,id,request);
        return ResponseEntity.created(URI.create("/api/messages/"+result.id())).body(result);
    }
    @PostMapping("/registrations/{id}/messages/read")
    public Map<String,Long> read(@RequestAttribute("currentUser") User user, @PathVariable Integer id) {
        return Map.of("count",service.markRead(user,id));
    }
    @GetMapping("/messages/{id}")
    public MessageResponse get(@RequestAttribute("currentUser") User user,@PathVariable Integer id){return service.get(user,id);}
    @PutMapping("/messages/{id}")
    public MessageResponse edit(@RequestAttribute("currentUser") User user, @PathVariable Integer id,
            @Valid @RequestBody MessageRequest request) { return service.edit(user,id,request); }
    @DeleteMapping("/messages/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestAttribute("currentUser") User user, @PathVariable Integer id) { service.delete(user,id); }
}
