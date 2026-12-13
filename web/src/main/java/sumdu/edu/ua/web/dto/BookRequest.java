package sumdu.edu.ua.web.dto;

/** Тіло POST /api/books і PUT /api/books/{id}: {"title": "...", "author": "...", "pubYear": 2008} */
public record BookRequest(String title, String author, Integer pubYear) {}
