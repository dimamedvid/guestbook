package sumdu.edu.ua.web.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Аспект вимірювання часу всіх методів сервісного шару (+20%, лаб. 10).
 * Поінткат execution(* sumdu.edu.ua.core.service..*(..)) – будь-який метод будь-якого класу
 * з пакета core.service. Звичайні виклики – DEBUG, повільні (довше за поріг) – WARN.
 * @Order(HIGHEST_PRECEDENCE): цей аспект зовнішній, тому міряє і роботу аспекту логування.
 */
@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ServiceTimingAspect {
  private static final Logger log = LoggerFactory.getLogger(ServiceTimingAspect.class);

  private final long slowMs;

  public ServiceTimingAspect(@Value("${app.aop.slow-service-ms:200}") long slowMs) {
    this.slowMs = slowMs;
  }

  @Around("execution(* sumdu.edu.ua.core.service..*(..))")
  public Object measure(ProceedingJoinPoint pjp) throws Throwable {
    long start = System.nanoTime();
    String method = pjp.getSignature().getDeclaringType().getSimpleName() + "." + pjp.getSignature().getName();
    boolean ok = false;
    try {
      Object result = pjp.proceed();
      ok = true;
      return result;
    } finally {
      long ms = (System.nanoTime() - start) / 1_000_000;
      if (ms >= slowMs) {
        log.warn("SLOW {} took {} ms{}", method, ms, ok ? "" : " (exception)");
      } else {
        log.debug("{} took {} ms{}", method, ms, ok ? "" : " (exception)");
      }
    }
  }
}
