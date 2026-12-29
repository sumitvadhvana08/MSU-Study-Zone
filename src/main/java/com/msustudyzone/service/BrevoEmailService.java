package com.msustudyzone.service;

import com.msustudyzone.exception.MailDeliveryException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sends transactional emails (such as registration OTPs) via Brevo's HTTPS API.
 * Used in production hosts like Render Free Tier where outbound SMTP ports are blocked.
 * Never logs the API key, response body, or email body/OTP.
 */
@Service
public class BrevoEmailService {

    private static final Logger log = LoggerFactory.getLogger(BrevoEmailService.class);
    private static final String DEFAULT_SENDER_NAME = "MSU Study Zone";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final String apiKey;
    private final String apiUrl;
    private final String fromAddress;
    private final RestClient restClient;

    @Autowired
    public BrevoEmailService(
            @Value("${app.mail.brevo.api-key:}") String apiKey,
            @Value("${app.mail.brevo.api-url:https://api.brevo.com/v3/smtp/email}") String apiUrl,
            @Value("${app.mail.from:}") String fromAddress) {
        this(apiKey, apiUrl, fromAddress, buildDefaultRestClient());
    }

    BrevoEmailService(String apiKey, String apiUrl, String fromAddress, RestClient restClient) {
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.apiUrl = (apiUrl != null && !apiUrl.isBlank())
                ? apiUrl.trim()
                : "https://api.brevo.com/v3/smtp/email";
        this.fromAddress = fromAddress != null ? fromAddress.trim() : "";
        this.restClient = restClient;
    }

    private static RestClient buildDefaultRestClient() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout((int) TIMEOUT.toMillis());
        requestFactory.setReadTimeout((int) TIMEOUT.toMillis());
        return RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    public void sendTextEmail(String toEmail, String subject, String textContent) {
        if (!isConfigured()) {
            log.error("Brevo email service is not configured (missing BREVO_API_KEY)");
            throw new MailDeliveryException(
                    "Email service is not configured. Please ask the administrator to set BREVO_API_KEY and MAIL_FROM."
            );
        }

        if (fromAddress.isEmpty()) {
            log.error("Brevo email service is not configured (missing MAIL_FROM)");
            throw new MailDeliveryException(
                    "Email service is not configured. Please ask the administrator to set MAIL_FROM."
            );
        }

        Sender sender = parseSender(fromAddress);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sender", Map.of("name", sender.name(), "email", sender.email()));
        payload.put("to", List.of(Map.of("email", toEmail)));
        payload.put("subject", subject);
        payload.put("textContent", textContent);

        try {
            restClient.post()
                    .uri(apiUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .header("api-key", apiKey)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();

            log.info("Sent verification email via Brevo HTTPS API to {}", toEmail);
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            log.error("Brevo email API failed for {} with HTTP status {}", toEmail, status);
            throw new MailDeliveryException(
                    "Could not send verification email right now. Please check your email address or try again later.",
                    ex
            );
        } catch (Exception ex) {
            log.error("Brevo email delivery error for {}: {}", toEmail, ex.getClass().getSimpleName());
            throw new MailDeliveryException(
                    "Could not send verification email right now. Please check your email address or try again later.",
                    ex
            );
        }
    }

    private static Sender parseSender(String rawFrom) {
        int lt = rawFrom.indexOf('<');
        int gt = rawFrom.indexOf('>');
        if (lt >= 0 && gt > lt) {
            String name = rawFrom.substring(0, lt).replace("\"", "").trim();
            String email = rawFrom.substring(lt + 1, gt).trim();
            if (!email.isEmpty()) {
                return new Sender(name.isEmpty() ? DEFAULT_SENDER_NAME : name, email);
            }
        }
        return new Sender(DEFAULT_SENDER_NAME, rawFrom);
    }

    private record Sender(String name, String email) {}
}
