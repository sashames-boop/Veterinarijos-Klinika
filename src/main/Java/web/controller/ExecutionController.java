package web.controller;
import jakarta.validation.Valid;
import models.User;
import org.springframework.http.*;
import org.springframework.core.io.Resource;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import web.dto.ExecutionDTOs.*;
import web.service.ExecutionService;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ExecutionController {
    private final ExecutionService service;
    public ExecutionController(ExecutionService service){this.service=service;}
    @GetMapping("/registrations/{id}/execution")
    public ExecutionResponse get(@RequestAttribute("currentUser") User user,@PathVariable Integer id){return service.get(user,id);}
    @PostMapping("/registrations/{id}/start")
    public ExecutionResponse start(@RequestAttribute("currentUser") User user,@PathVariable Integer id){return service.start(user,id);}
    @PostMapping("/registrations/{id}/complete")
    public ExecutionResponse complete(@RequestAttribute("currentUser") User user,@PathVariable Integer id){return service.complete(user,id);}
    @PutMapping("/registrations/{id}/execution")
    public ExecutionResponse update(@RequestAttribute("currentUser") User user,@PathVariable Integer id,
            @Valid @RequestBody ExecutionRequest request){return service.update(user,id,request);}
    @GetMapping("/registrations/{id}/incidents")
    public List<IncidentEntry> incidents(@RequestAttribute("currentUser") User user,@PathVariable Integer id){return service.incidents(user,id);}
    @PostMapping("/registrations/{id}/incidents") @ResponseStatus(HttpStatus.CREATED)
    public IncidentEntry incident(@RequestAttribute("currentUser") User user,@PathVariable Integer id,
            @Valid @RequestBody IncidentRequest request){return service.addIncident(user,id,request);}
    @GetMapping("/registrations/{id}/photos")
    public List<PhotoResponse> photos(@RequestAttribute("currentUser") User user,@PathVariable Integer id){return service.photos(user,id);}
    @PostMapping(value="/registrations/{id}/photos",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @ResponseStatus(HttpStatus.CREATED)
    public PhotoResponse upload(@RequestAttribute("currentUser") User user,@PathVariable Integer id,
            @RequestPart("file") MultipartFile file){return service.upload(user,id,file);}
    @GetMapping("/photos/{id}")
    public ResponseEntity<Resource> file(@RequestAttribute("currentUser") User user,@PathVariable Integer id) {
        var file=service.file(user,id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(file.contentType()))
                .header("X-Content-Type-Options","nosniff").body(file.resource());
    }
    @DeleteMapping("/photos/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestAttribute("currentUser") User user,@PathVariable Integer id){service.deletePhoto(user,id);}
}
