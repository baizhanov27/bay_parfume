package kz.bay.parfume.platform.web;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import kz.bay.parfume.modules.sales.api.SaleController;
import kz.bay.parfume.modules.sales.application.SaleService;
import kz.bay.parfume.modules.reports.api.ReportController;
import kz.bay.parfume.modules.reports.application.ReportService;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
class ApiContractTest {
    @Test void malformedJsonEnumNullItemAndMissingDatesReturn400WithoutServiceCalls() throws Exception {
        var sales=mock(SaleService.class);var reports=mock(ReportService.class);
        var mvc=MockMvcBuilders.standaloneSetup(new SaleController(sales),new ReportController(reports))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        for(String body:java.util.List.of("{", "{\"shiftId\":1,\"paymentMethod\":\"INVALID\",\"expectedTotal\":1,\"items\":[null]}",
                "{\"shiftId\":1,\"paymentMethod\":\"CASH\",\"expectedTotal\":1,\"items\":[null]}")) {
            mvc.perform(post("/api/sales").header("Idempotency-Key","valid_request_12345").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
        }
        mvc.perform(get("/api/reports/period").param("from","2026-09-25")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/reports/daily").param("date","2026-02-30")).andExpect(status().isBadRequest());
        verifyNoInteractions(sales,reports);
    }
    @Test void wrongMethodReturns405WithAllowAndWrongContentType415() throws Exception {
        var service=mock(SaleService.class);
        var mvc=MockMvcBuilders.standaloneSetup(new SaleController(service)).setControllerAdvice(new GlobalExceptionHandler()).build();
        mvc.perform(put("/api/sales")).andExpect(status().isMethodNotAllowed()).andExpect(header().exists("Allow"));
        mvc.perform(post("/api/sales").header("Idempotency-Key","valid_request_12345").contentType(MediaType.TEXT_PLAIN).content("text"))
                .andExpect(status().isUnsupportedMediaType());
        verifyNoInteractions(service);
    }
}
