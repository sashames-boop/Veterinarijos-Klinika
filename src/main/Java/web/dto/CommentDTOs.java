package web.dto;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public class CommentDTOs {
    private CommentDTOs() {}
    public record CommentRequest(@Positive Integer companyId,@Positive Integer employeeId,@Positive Integer parentId,
            @NotBlank @Size(max = 4000) String text) {}
    public record EditCommentRequest(@NotBlank @Size(max = 4000) String text) {}
    public record CommentResponse(Integer id,Integer companyId,Integer employeeId,Integer parentId,Integer authorId,
            String authorName,String text,LocalDateTime createdAt,LocalDateTime editedAt,boolean deleted) {}
}
