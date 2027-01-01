package org.eventrelay.api;

import com.jayway.jsonpath.JsonPath;
import org.eventrelay.domain.Event;
import org.eventrelay.domain.PaymentReceivedPayload;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
}
