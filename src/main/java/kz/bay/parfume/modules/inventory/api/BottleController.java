package kz.bay.parfume.modules.inventory.api;

import jakarta.validation.Valid;
import kz.bay.parfume.modules.inventory.dto.BottleRequest;
import kz.bay.parfume.modules.inventory.dto.BottleUpdateRequest;
import kz.bay.parfume.modules.inventory.dto.BottleResponse;
import kz.bay.parfume.modules.inventory.dto.BottleStockAdjustmentRequest;
import kz.bay.parfume.shared.api.ApiResponse;
import kz.bay.parfume.modules.inventory.application.BottleService;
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
@RequestMapping("/api/bottles")
public class BottleController {

    private final BottleService bottleService;

    @GetMapping
    public ApiResponse<List<BottleResponse>> findAll() {
        throw new kz.bay.parfume.shared.exception.ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, "Используйте /api/workspace/bottles с page и size");
    }

    @GetMapping("/{id}")
    public ApiResponse<BottleResponse> findById(@PathVariable Long id) {
        return ApiResponse.ok(bottleService.findById(id));
    }

    @PostMapping
    public ApiResponse<BottleResponse> create(@Valid @RequestBody BottleRequest request) {
        return ApiResponse.ok("Флакончик добавлен", bottleService.create(request));
    }

    @PatchMapping("/{id}")
    public ApiResponse<BottleResponse> update(@PathVariable Long id, @Valid @RequestBody BottleUpdateRequest request) {
        return ApiResponse.ok("Флакончик обновлён", bottleService.update(id, request));
    }

    @PatchMapping("/{id}/image")
    public ApiResponse<BottleResponse> updateImage(@PathVariable Long id,
            @Valid @RequestBody kz.bay.parfume.modules.inventory.dto.ProductImageRequest request) {
        return ApiResponse.ok(bottleService.updateImage(id, request.imageDataUrl()));
    }

    @PatchMapping("/{id}/archive")
    public ApiResponse<BottleResponse> archive(@PathVariable Long id) {
        return ApiResponse.ok("Флакончик отправлен в архив", bottleService.archive(id));
    }

    @PatchMapping("/{id}/restore")
    public ApiResponse<BottleResponse> restore(@PathVariable Long id) {
        return ApiResponse.ok("Флакончик восстановлен из архива", bottleService.restore(id));
    }

    @PostMapping("/{id}/stock-adjustments")
    public ApiResponse<BottleResponse> adjustStock(@PathVariable Long id, @Valid @RequestBody BottleStockAdjustmentRequest request) {
        return ApiResponse.ok("Остаток флакончиков обновлён", bottleService.adjustStock(id, request));
    }
}
