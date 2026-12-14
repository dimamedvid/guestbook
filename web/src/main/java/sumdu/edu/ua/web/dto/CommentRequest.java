package sumdu.edu.ua.web.dto;

/** Тіло POST /api/comments: {"bookId": 1, "text": "..."}. Автор – користувач, який автентифікувався. */
public record CommentRequest(Long bookId, String text) {}
