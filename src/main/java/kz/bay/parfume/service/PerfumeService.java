package kz.bay.parfume.service;

import kz.bay.parfume.dto.perfume.PerfumeRequest;
import kz.bay.parfume.dto.perfume.PerfumeResponse;
import kz.bay.parfume.dto.perfume.StockAdjustmentRequest;
import kz.bay.parfume.dto.perfume.StockMovementResponse;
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
    private final StockMovementService stockMovementService;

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
        validateRequest(request);
        if (perfumeRepository.existsBySkuIgnoreCase(request.sku())) {
            throw new ApiException(HttpStatus.CONFLICT, "Парфюм с таким SKU уже существует");
        }

        Perfume perfume = new Perfume();
        applyRequest(perfume, request);
        perfume.setStatus(PerfumeStatus.ACTIVE);
        Perfume saved = perfumeRepository.save(perfume);

        Long actorId = SecurityUtils.currentUserIdOr(null);
        auditLogService.log(actorId, "PERFUME_CREATED", "PERFUME", saved.getId(), saved.getBrand() + " " + saved.getName());
        if (saved.getStockQuantity() > 0) {
            stockMovementService.record(
                    saved.getId(),
                    saved.getStockQuantity(),
                    "Начальный остаток",
                    "PERFUME",
                    saved.getId(),
                    actorId
            );
        }
        notifyIfLowStock(saved);
        return toResponse(saved);
    }

    @Transactional
    public PerfumeResponse update(Long id, PerfumeRequest request) {
        validateRequest(request);
        Perfume perfume = perfumeRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Парфюм не найден"));
        perfumeRepository.findBySkuIgnoreCase(request.sku())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ApiException(HttpStatus.CONFLICT, "Парфюм с таким SKU уже существует");
                });

        int oldStock = perfume.getStockQuantity();
        applyRequest(perfume, request);
        Perfume saved = perfumeRepository.save(perfume);

        Long actorId = SecurityUtils.currentUserIdOr(null);
        int stockDelta = saved.getStockQuantity() - oldStock;
        if (stockDelta != 0) {
            stockMovementService.record(saved.getId(), stockDelta, "Изменение карточки парфюма", "PERFUME", saved.getId(), actorId);
        }
        auditLogService.log(actorId, "PERFUME_UPDATED", "PERFUME", saved.getId(), saved.getBrand() + " " + saved.getName());
        notifyIfLowStock(saved);
        return toResponse(saved);
    }


    @Transactional
    public PerfumeResponse archive(Long id) {
        Perfume perfume = perfumeRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Парфюм не найден"));
        if (perfume.getStatus() == PerfumeStatus.ARCHIVED) {
            return toResponse(perfume);
        }
        perfume.setStatus(PerfumeStatus.ARCHIVED);
        Perfume saved = perfumeRepository.save(perfume);

        Long actorId = SecurityUtils.currentUserIdOr(null);
        auditLogService.log(actorId, "PERFUME_ARCHIVED", "PERFUME", saved.getId(), saved.getBrand() + " " + saved.getName());
        return toResponse(saved);
    }

    @Transactional
    public PerfumeResponse restore(Long id) {
        Perfume perfume = perfumeRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Парфюм не найден"));
        if (perfume.getStatus() == PerfumeStatus.ACTIVE) {
            return toResponse(perfume);
        }
        perfume.setStatus(PerfumeStatus.ACTIVE);
        Perfume saved = perfumeRepository.save(perfume);

        Long actorId = SecurityUtils.currentUserIdOr(null);
        auditLogService.log(actorId, "PERFUME_RESTORED", "PERFUME", saved.getId(), saved.getBrand() + " " + saved.getName());
        notifyIfLowStock(saved);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<StockMovementResponse> findStockMovements(Long id) {
        if (!perfumeRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Парфюм не найден");
        }
        return stockMovementService.findByPerfumeId(id);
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

        Long actorId = SecurityUtils.currentUserIdOr(null);
        stockMovementService.record(saved.getId(), request.delta(), request.reason(), "MANUAL_ADJUSTMENT", saved.getId(), actorId);
        auditLogService.log(actorId, "PERFUME_STOCK_ADJUSTED", "PERFUME", saved.getId(), "delta=" + request.delta() + "; reason=" + request.reason());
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
        perfume.setMaxSaleVolumeMl(request.maxSaleVolumeMl());
        perfume.setImageDataUrl(normalizeImageDataUrl(request.imageDataUrl()));
    }

    private void validateRequest(PerfumeRequest request) {
        if (request.purchasePrice().compareTo(BigDecimal.ONE) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Закупочная цена за 1 мл должна быть не меньше 1 ⃀");
        }
        if (request.salePrice().compareTo(BigDecimal.ONE) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Цена продажи за 1 мл должна быть не меньше 1 ⃀");
        }
        if (request.volumeMl() < 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Объём флакона должен быть больше нуля");
        }
        if (request.stockQuantity() < 0 || request.minStockQuantity() < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Остаток в мл не может быть отрицательным");
        }
        if (request.maxSaleVolumeMl() < 1 || request.maxSaleVolumeMl() > 5000) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Максимальный объём продажи должен быть от 1 до 5000 мл");
        }
        validateImageDataUrl(request.imageDataUrl());
    }

    private void validateImageDataUrl(String imageDataUrl) {
        if (imageDataUrl == null || imageDataUrl.isBlank()) {
            return;
        }
        if (!imageDataUrl.startsWith("data:image/")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Фото должно быть изображением");
        }
        if (imageDataUrl.length() > 7_200_000) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Фото слишком большое. Загрузите изображение до 5 МБ");
        }
    }

    private String normalizeImageDataUrl(String imageDataUrl) {
        return imageDataUrl == null || imageDataUrl.isBlank() ? null : imageDataUrl.trim();
    }

    private void notifyIfLowStock(Perfume perfume) {
        if (perfume.getStockQuantity() <= perfume.getMinStockQuantity()) {
            telegramBotService.notifyAdmins("Низкий остаток: " + perfume.getBrand() + " " + perfume.getName() + " — " + perfume.getStockQuantity() + " мл.");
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
                perfume.getMaxSaleVolumeMl(),
                perfume.getStatus(),
                perfume.getImageDataUrl()
        );
    }
}
