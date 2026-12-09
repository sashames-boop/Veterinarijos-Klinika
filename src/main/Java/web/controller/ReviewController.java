package web.controller;
import jakarta.validation.Valid;
import models.User;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import web.dto.ReviewDTOs.*;
import web.service.ReviewService;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ReviewController {
    private final ReviewService service;
    public ReviewController(ReviewService service){this.service=service;}
    @PostMapping("/registrations/{id}/reviews")
    public ResponseEntity<ReviewResponse> create(@RequestAttribute("currentUser") User user,@PathVariable Integer id,
            @Valid @RequestBody ReviewRequest request) {
        ReviewResponse r=service.create(user,id,request);
        return ResponseEntity.created(URI.create("/api/reviews/"+r.id())).body(r);
    }
    @GetMapping("/registrations/{id}/reviews")
    public List<ReviewResponse> booking(@RequestAttribute("currentUser") User user,@PathVariable Integer id){return service.booking(user,id);}
    @GetMapping("/registrations/{id}/ratings")
    public BookingRatings ratings(@RequestAttribute("currentUser") User user,@PathVariable Integer id){return service.bookingRatings(user,id);}
    @GetMapping("/companies/{id}/reviews")
    public List<ReviewResponse> company(@RequestAttribute("currentUser") User user,@PathVariable Integer id){return service.providerReviews(user,id,true);}
    @GetMapping("/employees/{id}/reviews")
    public List<ReviewResponse> employee(@RequestAttribute("currentUser") User user,@PathVariable Integer id){return service.providerReviews(user,id,false);}
    @GetMapping("/companies/{id}/rating")
    public RatingSummary companyRating(@RequestAttribute("currentUser") User user,@PathVariable Integer id){return service.providerRating(user,id,true);}
    @GetMapping("/employees/{id}/rating")
    public RatingSummary employeeRating(@RequestAttribute("currentUser") User user,@PathVariable Integer id){return service.providerRating(user,id,false);}
    @GetMapping("/reviews/{id}")
    public ReviewResponse get(@RequestAttribute("currentUser") User user,@PathVariable Integer id){return service.get(user,id);}
    @PutMapping("/reviews/{id}")
    public ReviewResponse edit(@RequestAttribute("currentUser") User user,@PathVariable Integer id,
            @Valid @RequestBody ReviewRequest request){return service.edit(user,id,request);}
    @DeleteMapping("/reviews/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestAttribute("currentUser") User user,@PathVariable Integer id){service.delete(user,id);}
    @PatchMapping("/reviews/{id}/active")
    public ReviewResponse moderate(@RequestAttribute("currentUser") User user,@PathVariable Integer id,
            @Valid @RequestBody ModerationRequest request){return service.moderate(user,id,request.active());}
}
