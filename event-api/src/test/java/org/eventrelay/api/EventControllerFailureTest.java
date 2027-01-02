package org.eventrelay.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class EventControllerFailureTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EventRepository eventRepository;

    @Test
    void unexpectedExceptionShouldReturnGenericInternalServerError() throws Exception {
        String message = "connection to db-prod-01 refused";
        doThrow(new IllegalStateException(message)).when(eventRepository).store(any());
        mockMvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "type": "ORDER_CREATED",
                            "idempotencyKey": "order-123-created",
                            "payload": { "customerId": "c-42", "products": ["book"] }
                          }
                        """))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("Internal application error"))
                .andExpect(content().string(not(containsString(message))));
    }
}
