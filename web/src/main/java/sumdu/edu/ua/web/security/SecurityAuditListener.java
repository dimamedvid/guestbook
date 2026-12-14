package sumdu.edu.ua.web.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.InteractiveAuthenticationSuccessEvent;
import org.springframework.security.authentication.event.LogoutSuccessEvent;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Component;

/**
 * Аудит подій безпеки. Spring Security публікує події, а цей бін записує їх в окремий лог "security.audit":
 *   LOGIN OK / LOGIN FAILED (з причиною) / LOGOUT.
 */
@Component
public class SecurityAuditListener {
  private static final Logger audit = LoggerFactory.getLogger("security.audit");

  /** Успішний вхід через форму /login (запити API з Basic сюди не потрапляють, щоб не засмічувати лог). */
  @EventListener
  public void onLogin(InteractiveAuthenticationSuccessEvent event) {
    var auth = event.getAuthentication();
    audit.info("LOGIN OK user={} roles={} ip={}", auth.getName(), auth.getAuthorities(), ip(auth.getDetails()));
  }

  @EventListener
  public void onFailure(AbstractAuthenticationFailureEvent event) {
    var auth = event.getAuthentication();
    audit.warn("LOGIN FAILED user={} reason={} ip={}", auth.getName(),
        event.getException().getClass().getSimpleName(), ip(auth.getDetails()));
  }

  @EventListener
  public void onLogout(LogoutSuccessEvent event) {
    audit.info("LOGOUT user={}", event.getAuthentication().getName());
  }

  private static String ip(Object details) {
    return details instanceof WebAuthenticationDetails d ? d.getRemoteAddress() : "-";
  }
}
