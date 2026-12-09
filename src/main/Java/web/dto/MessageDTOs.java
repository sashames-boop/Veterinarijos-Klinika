package web.dto;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.Map;

public class MessageDTOs {
    private MessageDTOs() {}
    public record MessageRequest(@NotBlank @Size(max = 4000) String text) {}
    public record MessageResponse(Integer id, Integer registrationId, Integer senderId, String senderName,
            String text, LocalDateTime sentAt, LocalDateTime editedAt, LocalDateTime readAt,
            boolean unread, boolean deleted, Map<Integer,LocalDateTime> readAtByUser) {}
}
