/*
 * SSE + snapshot endpoints for movie service flags.
 * Separate from MovieController to keep responsibilities clear.
 */
package com.acme.movies.web;

import com.acme.movies.flags.FlagRegistry;
import com.acme.movies.flags.RedisFlagSubscriber;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@Slf4j
public class FlagsController {
    private final FlagRegistry registry;
    private final RedisFlagSubscriber subscriber;

    @GetMapping("/flags")
    public Map<String, Boolean> flags() {
        return registry.snapshot();
    }

    @GetMapping(value = "/flags/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        var em = subscriber.getBroadcaster().register(); // Register client; emitter lifetime bound to connection

        // Send initial state with proper error handling
        try {
            em.send(SseEmitter.event().name("flags").data(registry.snapshot())); // Immediate snapshot -> zero waiting for UI
            log.debug("Initial flags state sent to SSE client");
        } catch (Exception e) {
            log.error("Failed to send initial flags state to SSE client", e);
            em.completeWithError(e);
        }

        return em;
    }
}