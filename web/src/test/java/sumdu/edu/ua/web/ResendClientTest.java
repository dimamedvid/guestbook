package sumdu.edu.ua.web;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import sumdu.edu.ua.web.mail.ResendClient;

/**
 * Надсилання листа через Resend HTTP API без справжнього мережевого запиту:
 * MockRestServiceServer підміняє сервер Resend і перевіряє, що саме надіслав клієнт.
 */
class ResendClientTest {

  @Test
  void sendsJsonWithBearerKey() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    ResendClient client = new ResendClient(builder);

    server.expect(requestTo(ResendClient.API_URL))
        .andExpect(method(HttpMethod.POST))
        .andExpect(header("Authorization", "Bearer re_test_key"))
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.from").value("Book App <onboarding@resend.dev>"))
        .andExpect(jsonPath("$.to[0]").value("dima@example.com"))
        .andExpect(jsonPath("$.subject").value("Нова книга в каталозі"))
        .andExpect(jsonPath("$.html").value("<h1>Кобзар</h1>"))
        .andRespond(withSuccess("{\"id\":\"abc-123\"}", MediaType.APPLICATION_JSON));

    client.send("re_test_key", "Book App <onboarding@resend.dev>", "dima@example.com",
        "Нова книга в каталозі", "<h1>Кобзар</h1>");
    server.verify();
  }

  @Test
  void errorFromResendIsThrown() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    ResendClient client = new ResendClient(builder);

    // безкоштовний тариф Resend дозволяє листи лише на свою пошту – інші адреси отримують 403
    server.expect(requestTo(ResendClient.API_URL))
        .andRespond(withStatus(HttpStatus.FORBIDDEN).body("{\"message\":\"You can only send testing emails to your own email address\"}"));

    assertThatThrownBy(() -> client.send("re_test_key", "a@b.c", "other@example.com", "s", "h"))
        .isInstanceOf(HttpClientErrorException.Forbidden.class);
  }
}
