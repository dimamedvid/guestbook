package sumdu.edu.ua.web.dto;

/** Тіло POST /api/comments: {"bookId": 1, "author": "...", "text": "..."} */
public record CommentRequest(Long bookId, String author, String text) {}
