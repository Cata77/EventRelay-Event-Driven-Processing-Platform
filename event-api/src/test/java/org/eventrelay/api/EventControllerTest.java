package org.eventrelay.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class EventControllerTest {

    @Autowired
    private MockMvc mockMvc;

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
}
