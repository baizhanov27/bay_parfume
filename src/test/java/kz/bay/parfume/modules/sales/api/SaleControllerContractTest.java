package kz.bay.parfume.modules.sales.api;

import kz.bay.parfume.modules.sales.application.SaleService;
import kz.bay.parfume.platform.web.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.*;

class SaleControllerContractTest {
    @Test
    void missingOrBlankKeyAndMissingConfirmationAreBadRequestsWithoutServiceCall() throws Exception {
        SaleService service = mock(SaleService.class);
        var mvc = MockMvcBuilders.standaloneSetup(new SaleController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        String body = """
                {"shiftId":1,"paymentMethod":"CASH","expectedTotal":100,
                 "items":[{"itemType":"PERFUME","perfumeId":1,"quantity":1}]}
                """;
        mvc.perform(post("/api/sales").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/sales").header("Idempotency-Key", " ").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/sales").header("Idempotency-Key", "sale_request_1234567890")
                        .contentType(MediaType.APPLICATION_JSON).content(body.replace("\"expectedTotal\":100,", "")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}
