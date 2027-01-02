package org.eventrelay.api;

import jakarta.validation.Valid;
import org.eventrelay.domain.EventPayload;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
public class EventController {
    private final EventPayloadMapper mapper;
    private final EventService service;
    private static final String SOURCE = "unauthenticated";

    public EventController(EventPayloadMapper mapper, EventService service) {
        this.mapper = mapper;
        this.service = service;
    }

    @PostMapping("/events")
    ResponseEntity<SubmitEventResponse> create(@Valid @RequestBody SubmitEventRequest request) {
        EventPayload payload = mapper.map(request.type(), request.payload());
        UUID id = service.storeEvent(SOURCE, request.idempotencyKey(), payload);
        return new ResponseEntity<>(new SubmitEventResponse(id), HttpStatus.ACCEPTED);
    }

    @GetMapping("/events/{id}")
    ResponseEntity<EventStatusResponse> get(@PathVariable UUID id) {
        EventStatusResponse event = service.findEvent(id).map(e -> new EventStatusResponse(
                e.id(),
                e.status(),
                e.receivedAt(),
                e.type(),
                e.partiallyEnriched()
        )).orElseThrow(() -> new EventNotFoundException(id));
        return new ResponseEntity<>(event, HttpStatus.OK);
    }
}
