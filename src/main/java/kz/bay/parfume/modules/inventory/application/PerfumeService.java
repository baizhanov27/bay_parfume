package kz.bay.parfume.modules.inventory.application;

import kz.bay.parfume.modules.audit.application.AuditLogService;
import kz.bay.parfume.shared.notification.NotificationGateway;

import kz.bay.parfume.modules.inventory.dto.PerfumeRequest;
import kz.bay.parfume.modules.inventory.dto.PerfumeUpdateRequest;
import kz.bay.parfume.modules.inventory.dto.PerfumeResponse;
import kz.bay.parfume.modules.inventory.dto.StockAdjustmentRequest;
import kz.bay.parfume.modules.inventory.dto.StockMovementResponse;
import kz.bay.parfume.modules.inventory.domain.Perfume;
import kz.bay.parfume.modules.inventory.domain.PerfumeStatus;
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.modules.inventory.persistence.PerfumeRepository;
import kz.bay.parfume.shared.security.SecurityUtils;
import kz.bay.parfume.shared.util.MoneyUtils;
import kz.bay.parfume.shared.util.ImageDataUrlValidator;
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
    private final NotificationGateway notifications;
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
        perfume.setStockQuantity(request.stockQuantity());
        Perfume saved = perfumeRepository.save(perfume);

        Long actorId = SecurityUtils.currentUserIdOr(null);
        auditLogService.log(actorId, "PERFUME_CREATED", "PERFUME", saved.getId(), saved.getBrand() + " " + saved.getName());
        if (saved.getStockQuantity().signum() > 0) {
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
        perfumeRepository.flush();
        return toResponse(saved);
    }

    @Transactional
    public PerfumeResponse update(Long id, PerfumeUpdateRequest metadata) {
        PerfumeRequest request = metadata.toMetadataRequest();
        validateRequest(request);
        Perfume perfume = perfumeRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Парфюм не найден"));
        perfumeRepository.findBySkuIgnoreCase(request.sku())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ApiException(HttpStatus.CONFLICT, "Парфюм с таким SKU уже существует");
                });

        applyRequest(perfume, request);
        Perfume saved = perfumeRepository.save(perfume);

        Long actorId = SecurityUtils.currentUserIdOr(null);
        auditLogService.log(actorId, "PERFUME_UPDATED", "PERFUME", saved.getId(), saved.getBrand() + " " + saved.getName());
        notifyIfLowStock(saved);
        perfumeRepository.flush();
        return toResponse(saved);
    }


    @Transactional
    public PerfumeResponse updateImage(Long id, String imageDataUrl) {
        String image = ImageDataUrlValidator.validateAndNormalize(imageDataUrl);
        Perfume product = perfumeRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Товар не найден"));
        product.setImageDataUrl(image);
        perfumeRepository.save(product);
        auditLogService.log(SecurityUtils.currentUserIdOr(null), "PERFUME_IMAGE_UPDATED", "PERFUME", id, "Фото обновлено");
        return toResponse(product);
    }

    @Transactional
    public PerfumeResponse archive(Long id) {
        Perfume perfume = perfumeRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Парфюм не найден"));
        if (perfume.getStatus() == PerfumeStatus.ARCHIVED) {
            return toResponse(perfume);
        }
        perfume.setStatus(PerfumeStatus.ARCHIVED);
        Perfume saved = perfumeRepository.save(perfume);

        Long actorId = SecurityUtils.currentUserIdOr(null);
        auditLogService.log(actorId, "PERFUME_ARCHIVED", "PERFUME", saved.getId(), saved.getBrand() + " " + saved.getName());
        perfumeRepository.flush();
        return toResponse(saved);
    }

    @Transactional
    public PerfumeResponse restore(Long id) {
        Perfume perfume = perfumeRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Парфюм не найден"));
        if (perfume.getStatus() == PerfumeStatus.ACTIVE) {
            return toResponse(perfume);
        }
        perfume.setStatus(PerfumeStatus.ACTIVE);
        Perfume saved = perfumeRepository.save(perfume);

        Long actorId = SecurityUtils.currentUserIdOr(null);
        auditLogService.log(actorId, "PERFUME_RESTORED", "PERFUME", saved.getId(), saved.getBrand() + " " + saved.getName());
        notifyIfLowStock(saved);
        perfumeRepository.flush();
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
        BigDecimal nextStock = StockAdjustment.next(perfume.getStockQuantity(), perfume.getVersion(), request.quantity(), request.operation(), request.expectedVersion());
        BigDecimal delta = nextStock.subtract(perfume.getStockQuantity());
        perfume.setStockQuantity(nextStock);
        Perfume saved = perfumeRepository.save(perfume);

        Long actorId = SecurityUtils.currentUserIdOr(null);
        if (delta.signum() != 0) stockMovementService.record(saved.getId(), delta, request.reason(), "MANUAL_ADJUSTMENT", saved.getId(), actorId);
        auditLogService.log(actorId, "PERFUME_STOCK_ADJUSTED", "PERFUME", saved.getId(), "delta=" + delta + "; reason=" + request.reason());
        notifyIfLowStock(saved);
        perfumeRepository.flush();
        return toResponse(saved);
    }

    private void applyRequest(Perfume perfume, PerfumeRequest request) {
        perfume.setBrand(request.brand().trim());
        perfume.setName(request.name().trim());
        perfume.setVolumeMl(request.volumeMl());
        perfume.setSku(request.sku().trim().toUpperCase());
        perfume.setPurchasePrice(MoneyUtils.tenge(request.purchasePrice()));
        perfume.setSalePrice(MoneyUtils.tenge(request.salePrice()));
        perfume.setMinStockQuantity(request.minStockQuantity());
        perfume.setMaxSaleVolumeMl(request.maxSaleVolumeMl());
        if (request.imageDataUrl() != null) perfume.setImageDataUrl(ImageDataUrlValidator.validateAndNormalize(request.imageDataUrl()));
    }

    private void validateRequest(PerfumeRequest request) {
        if (request.purchasePrice().compareTo(BigDecimal.ONE) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Закупочная цена за 1 мл должна быть не меньше 1 сом");
        }
        if (request.salePrice().compareTo(BigDecimal.ONE) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Цена продажи за 1 мл должна быть не меньше 1 сом");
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
        ImageDataUrlValidator.validateAndNormalize(request.imageDataUrl());
    }

    private void notifyIfLowStock(Perfume perfume) {
        if (perfume.getStockQuantity().compareTo(BigDecimal.valueOf(perfume.getMinStockQuantity())) <= 0) {
            notifications.notifyAdmins("Низкий остаток: " + perfume.getBrand() + " " + perfume.getName() + " — " + perfume.getStockQuantity() + " мл.");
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
                perfume.getImageDataUrl(),
                perfume.getVersion()
        );
    }
}
