package kz.bay.parfume.modules.inventory.api;

import jakarta.validation.Valid;
import kz.bay.parfume.shared.api.ApiResponse;
import kz.bay.parfume.modules.inventory.dto.PerfumeRequest;
import kz.bay.parfume.modules.inventory.dto.PerfumeResponse;
import kz.bay.parfume.modules.inventory.dto.StockAdjustmentRequest;
import kz.bay.parfume.modules.inventory.dto.StockMovementResponse;
import kz.bay.parfume.modules.inventory.application.PerfumeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/perfumes")
public class PerfumeController {

    private final PerfumeService perfumeService;

    @GetMapping
    public ApiResponse<List<PerfumeResponse>> findAll() {
        return ApiResponse.ok(perfumeService.findAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<PerfumeResponse> findById(@PathVariable Long id) {
        return ApiResponse.ok(perfumeService.findById(id));
    }

    @PostMapping
    public ApiResponse<PerfumeResponse> create(@Valid @RequestBody PerfumeRequest request) {
        return ApiResponse.ok("Парфюм добавлен", perfumeService.create(request));
    }

    @PatchMapping("/{id}")
    public ApiResponse<PerfumeResponse> update(@PathVariable Long id, @Valid @RequestBody PerfumeRequest request) {
        return ApiResponse.ok("Парфюм обновлён", perfumeService.update(id, request));
    }

    @PatchMapping("/{id}/archive")
    public ApiResponse<PerfumeResponse> archive(@PathVariable Long id) {
        return ApiResponse.ok("Парфюм отправлен в архив", perfumeService.archive(id));
    }

    @PatchMapping("/{id}/restore")
    public ApiResponse<PerfumeResponse> restore(@PathVariable Long id) {
        return ApiResponse.ok("Парфюм восстановлен из архива", perfumeService.restore(id));
    }

    @GetMapping("/{id}/stock-movements")
    public ApiResponse<List<StockMovementResponse>> stockMovements(@PathVariable Long id) {
        return ApiResponse.ok(perfumeService.findStockMovements(id));
    }

    @PostMapping("/{id}/stock-adjustments")
    public ApiResponse<PerfumeResponse> adjustStock(@PathVariable Long id, @Valid @RequestBody StockAdjustmentRequest request) {
        return ApiResponse.ok("Остаток обновлён", perfumeService.adjustStock(id, request));
    }
}
