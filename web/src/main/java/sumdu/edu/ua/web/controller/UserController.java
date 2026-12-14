package sumdu.edu.ua.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.core.service.UserService;

/**
 * Сторінки користувачів.
 *   GET /users                   users.html          усі користувачі з кількістю відгуків
 *   GET /users/{id}/comments     user-comments.html  усі відгуки одного користувача
 * Контролер працює лише через сервіси core; ні JDBC, ні сутностей JPA тут немає.
 */
@Controller
public class UserController {

  private final UserService userService;
  private final CommentService commentService;

  public UserController(UserService userService, CommentService commentService) {
    this.userService = userService;
    this.commentService = commentService;
  }

  @GetMapping("/users")
  public String users(Model model) {
    model.addAttribute("users", userService.findAll());
    return "users";
  }

  @GetMapping("/users/{id}/comments")
  public String userComments(@PathVariable Long id, Model model) {
    model.addAttribute("comments", commentService.getCommentsByUser(id));
    model.addAttribute("username", userService.findById(id).getUsername());
    return "user-comments";
  }
}
