package demo.tickets;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@RestController
class TicketController {
    private final RestClient python;

    TicketController(@Value("${ticket.service-url}") String serviceUrl) {
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        var requests = new JdkClientHttpRequestFactory(http);
        requests.setReadTimeout(Duration.ofSeconds(15));
        python = RestClient.builder()
                .requestFactory(new BufferingClientHttpRequestFactory(requests))
                .baseUrl(serviceUrl)
                .build();
    }

    @PostMapping("/api/summaries")
    Summary summarize(@RequestBody Ticket ticket) {
        String description = ticket.description();
        if (description == null || description.isBlank()
                || description.codePointCount(0, description.length()) > 2000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Enter a ticket description of 1 to 2,000 characters.");
        }

        Summary result;
        try {
            result = python.post().uri("/summaries")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("description", description.strip()))
                    .retrieve().body(Summary.class);
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "The summarizer is unavailable. Check the Python service and its configuration.");
        }

        if (result == null || result.summary() == null || result.summary().isBlank()
                || result.mode() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "The summarizer returned an incomplete response.");
        }
        return result;
    }

    record Ticket(String description) {}
    record Summary(String summary, String mode) {}
}
