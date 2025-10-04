/*
 * Movie search controller; adds maintenance gate + external OMDb call.
 * Could add caching / pagination later; kept minimal for clarity.
 */
package com.acme.movies.web;

import com.acme.movies.flags.FlagRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class MovieController {
    private final FlagRegistry flags;
    @Value("${omdb.api-key}")
    String apiKey;
    @Value("${omdb.base-url:https://www.omdbapi.com}")
    String baseUrl;

    private RestClient omdb() {
        return RestClient.builder().baseUrl(baseUrl).build(); // Could reuse a singleton builder if desired
    }


    @GetMapping("/search")
    public ResponseEntity<?> search(@RequestParam String title) {
        if (flags.isEnabled("maintenance_mode")) { // Fast short-circuit before remote call
            return ResponseEntity.status(503).body(Map.of("error", "MAINTENANCE", "message", "Service under maintenance"));
        }
        var res = omdb().get().uri("?apikey={k}&s={t}", apiKey, title).retrieve().toEntity(Map.class); // Pass-through OMDb JSON
        return ResponseEntity.status(res.getStatusCode()).body(res.getBody()); // Preserve upstream status code
    }
}