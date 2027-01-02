package org.eventrelay.api;

import com.jayway.jsonpath.JsonPath;
import org.eventrelay.domain.Event;
import org.eventrelay.domain.EventStatus;
import org.eventrelay.domain.EventType;
import org.eventrelay.domain.PaymentReceivedPayload;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class EventControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EventService service;

    @Test
    void blankIdempotencyKeyShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/events")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "type": "ORDER_CREATED",
                            "idempotencyKey": "",
                            "payload": { "customerId": "c-42", "products": ["book"] }
                          }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Request validation failed"))
                .andExpect(jsonPath("$.errors[0].field").value("idempotencyKey"))
                .andExpect(jsonPath("$.errors[0].message").value("must not be blank"));
    }

    @Test
    void invalidJsonShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "type": 
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Request body is missing or malformed"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void unknownTypeShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "type": "FOO",
                            "idempotencyKey": "order-123-created",
                            "payload": { "customerId": "c-42", "products": ["book"] }
                          }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Unknown event type: FOO"))
                .andExpect(jsonPath("$.errors[0].field").value("type"))
                .andExpect(jsonPath("$.errors[0].message").value("must be a supported event type"));
    }

    @Test
    void largeAmountShouldBeStoredExactly() throws Exception {
        String response = mockMvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "type": "PAYMENT_RECEIVED",
                            "idempotencyKey": "payment-1",
                            "payload": { "amount": 12345678901234567.89, "currency": "USD" }
                          }
                        """))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();

        String responseId = JsonPath.read(response, "$.id");
        UUID id = UUID.fromString(responseId);
        Optional<Event> event = service.findEvent(id);
        PaymentReceivedPayload payload = (PaymentReceivedPayload) event.get().payload();
        assertEquals(new BigDecimal("12345678901234567.89"),payload.amount());
    }

    @Test
    void existingEventShouldReturnItsStatus() throws Exception {
        UUID expectedId = service.storeEvent("source", "idempotencyKey1", new PaymentReceivedPayload(new BigDecimal("123"), Currency.getInstance("USD")));
        mockMvc.perform(get("/events/{id}", expectedId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(expectedId.toString()))
                .andExpect(jsonPath("$.type").value(EventType.PAYMENT_RECEIVED.toString()))
                .andExpect(jsonPath("$.status").value(EventStatus.RECEIVED.toString()))
                .andExpect(jsonPath("$.partiallyEnriched").value(false))
                .andExpect(jsonPath("$.receivedAt").exists())
                .andExpect(jsonPath("$.payload").doesNotExist())
                .andExpect(jsonPath("$.source").doesNotExist())
                .andExpect(jsonPath("$.idempotencyKey").doesNotExist());
    }

    @Test
    void eventNotFoundShouldReturnNotFound() throws Exception {
        UUID id = UUID.fromString("0f14d0ab-9605-4a62-a9e4-5ed26688389b");
        mockMvc.perform(get("/events/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Event id %s cannot be found".formatted(id)));
    }

    @Test
    void invalidRequestParameterShouldReturnBadRequest() throws Exception {
        mockMvc.perform(get("/events/{id}", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid request parameter"))
                .andExpect(jsonPath("$.errors[0].field").value("id"))
                .andExpect(jsonPath("$.errors[0].message").value("must be a valid UUID"));
    }
}
