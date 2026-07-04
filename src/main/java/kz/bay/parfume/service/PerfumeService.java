package kz.bay.parfume.service;

import kz.bay.parfume.dto.perfume.PerfumeRequest;
import kz.bay.parfume.dto.perfume.PerfumeResponse;
import kz.bay.parfume.dto.perfume.StockAdjustmentRequest;
import kz.bay.parfume.entity.perfume.Perfume;
import kz.bay.parfume.enums.PerfumeStatus;
import kz.bay.parfume.exception.ApiException;
import kz.bay.parfume.repository.PerfumeRepository;
import kz.bay.parfume.security.SecurityUtils;
import kz.bay.parfume.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PerfumeService {

    private final PerfumeRepository perfumeRepository;
    private final AuditLogService auditLogService;
    private final TelegramBotService telegramBotService;

    @Transactional(readOnly = true)
    public List<PerfumeResponse> findAll() {
        return perfumeRepository.findAllByOrderByBrandAscNameAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PerfumeResponse findById(Long id) {
        return perfumeRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Парфюм не найден"));
    }

    @Transactional
    public PerfumeResponse create(PerfumeRequest request) {
        validatePrices(request.purchasePrice(), request.salePrice());
        if (perfumeRepository.existsBySkuIgnoreCase(request.sku())) {
            throw new ApiException(HttpStatus.CONFLICT, "Парфюм с таким SKU уже существует");
        }

        Perfume perfume = new Perfume();
        applyRequest(perfume, request);
        perfume.setStatus(PerfumeStatus.ACTIVE);
        Perfume saved = perfumeRepository.save(perfume);

        auditLogService.log(SecurityUtils.currentUserIdOr(null), "PERFUME_CREATED", "PERFUME", saved.getId(), saved.getBrand() + " " + saved.getName());
        notifyIfLowStock(saved);
        return toResponse(saved);
    }

    @Transactional
    public PerfumeResponse update(Long id, PerfumeRequest request) {
        validatePrices(request.purchasePrice(), request.salePrice());
        Perfume perfume = perfumeRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Парфюм не найден"));
        perfumeRepository.findBySku(request.sku())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ApiException(HttpStatus.CONFLICT, "Парфюм с таким SKU уже существует");
                });

        applyRequest(perfume, request);
        Perfume saved = perfumeRepository.save(perfume);

        auditLogService.log(SecurityUtils.currentUserIdOr(null), "PERFUME_UPDATED", "PERFUME", saved.getId(), saved.getBrand() + " " + saved.getName());
        notifyIfLowStock(saved);
        return toResponse(saved);
    }

    @Transactional
    public PerfumeResponse adjustStock(Long id, StockAdjustmentRequest request) {
        Perfume perfume = perfumeRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Парфюм не найден"));
        int nextStock = perfume.getStockQuantity() + request.delta();
        if (nextStock < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Остаток не может быть отрицательным");
        }
        perfume.setStockQuantity(nextStock);
        Perfume saved = perfumeRepository.save(perfume);

        auditLogService.log(SecurityUtils.currentUserIdOr(null), "PERFUME_STOCK_ADJUSTED", "PERFUME", saved.getId(), "delta=" + request.delta() + "; reason=" + request.reason());
        notifyIfLowStock(saved);
        return toResponse(saved);
    }

    private void applyRequest(Perfume perfume, PerfumeRequest request) {
        perfume.setBrand(request.brand().trim());
        perfume.setName(request.name().trim());
        perfume.setVolumeMl(request.volumeMl());
        perfume.setSku(request.sku().trim().toUpperCase());
        perfume.setPurchasePrice(MoneyUtils.tenge(request.purchasePrice()));
        perfume.setSalePrice(MoneyUtils.tenge(request.salePrice()));
        perfume.setStockQuantity(request.stockQuantity());
        perfume.setMinStockQuantity(request.minStockQuantity());
    }

    private void validatePrices(BigDecimal purchasePrice, BigDecimal salePrice) {
        if (purchasePrice.compareTo(BigDecimal.ZERO) < 0 || salePrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Цена не может быть отрицательной");
        }
    }

    private void notifyIfLowStock(Perfume perfume) {
        if (perfume.getStockQuantity() <= perfume.getMinStockQuantity()) {
            telegramBotService.notifyAdmins("Низкий остаток: " + perfume.getBrand() + " " + perfume.getName() + " — " + perfume.getStockQuantity() + " шт.");
        }
    }

    private PerfumeResponse toResponse(Perfume perfume) {
        return new PerfumeResponse(
                perfume.getId(),
                perfume.getBrand(),
                perfume.getName(),
                perfume.getVolumeMl(),
                perfume.getSku(),
                perfume.getPurchasePrice(),
                perfume.getSalePrice(),
                perfume.getStockQuantity(),
                perfume.getMinStockQuantity(),
                perfume.getStatus()
        );
    }
}
