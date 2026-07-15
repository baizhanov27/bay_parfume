package kz.bay.parfume.controller;

import jakarta.validation.Valid;
import kz.bay.parfume.dto.common.ApiResponse;
import kz.bay.parfume.dto.sale.SaleRequest;
import kz.bay.parfume.dto.sale.SaleResponse;
import kz.bay.parfume.service.SaleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/sales")
public class SaleController {

    private final SaleService saleService;

    @GetMapping
    public ApiResponse<List<SaleResponse>> findAll() {
        return ApiResponse.ok(saleService.findAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<SaleResponse> findById(@PathVariable Long id) {
        return ApiResponse.ok(saleService.findById(id));
    }

    @PostMapping
    public ApiResponse<SaleResponse> create(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody SaleRequest request
    ) {
        return ApiResponse.ok("Продажа проведена", saleService.create(request, idempotencyKey));
    }
}
