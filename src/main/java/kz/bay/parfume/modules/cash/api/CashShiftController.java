package kz.bay.parfume.modules.cash.api;

import jakarta.validation.Valid;
import kz.bay.parfume.modules.cash.dto.CashShiftResponse;
import kz.bay.parfume.modules.cash.dto.CloseShiftRequest;
import kz.bay.parfume.modules.cash.dto.OpenShiftRequest;
import kz.bay.parfume.shared.api.ApiResponse;
import kz.bay.parfume.modules.cash.application.CashShiftService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/cash-shifts")
public class CashShiftController {

    private final CashShiftService cashShiftService;

    @GetMapping("/current")
    public ApiResponse<CashShiftResponse> current() {
        return ApiResponse.ok(cashShiftService.getCurrentShift());
    }

    @PostMapping("/open")
    public ApiResponse<CashShiftResponse> open(@Valid @RequestBody OpenShiftRequest request) {
        return ApiResponse.ok("Касса открыта", cashShiftService.open(request));
    }

    @GetMapping("/{id}/balance")
    public ApiResponse<kz.bay.parfume.modules.cash.dto.ShiftBalanceResponse> balance(@PathVariable Long id) {
        return ApiResponse.ok(cashShiftService.getBalance(id));
    }

    @PostMapping("/{id}/close")
    public ApiResponse<CashShiftResponse> close(@PathVariable Long id, @Valid @RequestBody CloseShiftRequest request) {
        return ApiResponse.ok("Касса закрыта", cashShiftService.close(id, request));
    }
}
