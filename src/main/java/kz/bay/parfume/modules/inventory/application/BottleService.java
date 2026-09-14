package kz.bay.parfume.modules.inventory.application;

import kz.bay.parfume.modules.audit.application.AuditLogService;
import kz.bay.parfume.shared.notification.NotificationGateway;

import kz.bay.parfume.modules.inventory.dto.BottleRequest;
import kz.bay.parfume.modules.inventory.dto.BottleResponse;
import kz.bay.parfume.modules.inventory.dto.BottleStockAdjustmentRequest;
import kz.bay.parfume.modules.inventory.domain.Bottle;
import kz.bay.parfume.modules.inventory.domain.PerfumeStatus;
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.modules.inventory.persistence.BottleRepository;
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
public class BottleService {

    private final BottleRepository bottleRepository;
    private final AuditLogService auditLogService;
    private final NotificationGateway notifications;

    @Transactional(readOnly = true)
    public List<BottleResponse> findAll() {
        return bottleRepository.findAllByOrderByNameAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BottleResponse findById(Long id) {
        return bottleRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Флакончик не найден"));
    }

    @Transactional
    public BottleResponse create(BottleRequest request) {
        validateRequest(request);
        if (bottleRepository.existsBySkuIgnoreCase(request.sku())) {
            throw new ApiException(HttpStatus.CONFLICT, "Флакончик с таким SKU уже существует");
        }
        Bottle bottle = new Bottle();
        applyRequest(bottle, request);
        bottle.setStatus(PerfumeStatus.ACTIVE);
        Bottle saved = bottleRepository.save(bottle);

        Long actorId = SecurityUtils.currentUserIdOr(null);
        auditLogService.log(actorId, "BOTTLE_CREATED", "BOTTLE", saved.getId(), saved.getName() + " · " + saved.getSku());
        notifyIfLowStock(saved);
        return toResponse(saved);
    }

    @Transactional
    public BottleResponse update(Long id, BottleRequest request) {
        validateRequest(request);
        Bottle bottle = bottleRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Флакончик не найден"));
        bottleRepository.findBySkuIgnoreCase(request.sku())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ApiException(HttpStatus.CONFLICT, "Флакончик с таким SKU уже существует");
                });

        applyRequest(bottle, request);
        Bottle saved = bottleRepository.save(bottle);

        Long actorId = SecurityUtils.currentUserIdOr(null);
        auditLogService.log(actorId, "BOTTLE_UPDATED", "BOTTLE", saved.getId(), saved.getName() + " · " + saved.getSku());
        notifyIfLowStock(saved);
        return toResponse(saved);
    }

    @Transactional
    public BottleResponse archive(Long id) {
        Bottle bottle = bottleRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Флакончик не найден"));
        if (bottle.getStatus() == PerfumeStatus.ARCHIVED) {
            return toResponse(bottle);
        }
        bottle.setStatus(PerfumeStatus.ARCHIVED);
        Bottle saved = bottleRepository.save(bottle);

        Long actorId = SecurityUtils.currentUserIdOr(null);
        auditLogService.log(actorId, "BOTTLE_ARCHIVED", "BOTTLE", saved.getId(), saved.getName() + " · " + saved.getSku());
        return toResponse(saved);
    }

    @Transactional
    public BottleResponse restore(Long id) {
        Bottle bottle = bottleRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Флакончик не найден"));
        if (bottle.getStatus() == PerfumeStatus.ACTIVE) {
            return toResponse(bottle);
        }
        bottle.setStatus(PerfumeStatus.ACTIVE);
        Bottle saved = bottleRepository.save(bottle);

        Long actorId = SecurityUtils.currentUserIdOr(null);
        auditLogService.log(actorId, "BOTTLE_RESTORED", "BOTTLE", saved.getId(), saved.getName() + " · " + saved.getSku());
        notifyIfLowStock(saved);
        return toResponse(saved);
    }

    @Transactional
    public BottleResponse adjustStock(Long id, BottleStockAdjustmentRequest request) {
        Bottle bottle = bottleRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Флакончик не найден"));

        int delta = switch (request.operation()) {
            case "INCOME", "RECEIPT" -> request.quantity();
            case "WRITE_OFF" -> -request.quantity();
            case "INVENTORY" -> request.quantity() - bottle.getStockQuantity();
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Выберите операцию: приход, списание или инвентаризация");
        };

        int nextStock = bottle.getStockQuantity() + delta;
        if (nextStock < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Остаток флакончиков не может быть отрицательным");
        }
        bottle.setStockQuantity(nextStock);
        Bottle saved = bottleRepository.save(bottle);

        Long actorId = SecurityUtils.currentUserIdOr(null);
        auditLogService.log(actorId, "BOTTLE_STOCK_ADJUSTED", "BOTTLE", saved.getId(), "delta=" + delta + "; operation=" + request.operation());
        notifyIfLowStock(saved);
        return toResponse(saved);
    }

    private void applyRequest(Bottle bottle, BottleRequest request) {
        bottle.setName(request.name().trim());
        bottle.setVolumeMl(request.volumeMl());
        bottle.setSku(request.sku().trim().toUpperCase());
        bottle.setPurchasePrice(MoneyUtils.tenge(request.purchasePrice()));
        bottle.setSalePrice(MoneyUtils.tenge(request.salePrice()));
        bottle.setStockQuantity(request.stockQuantity());
        bottle.setMinStockQuantity(request.minStockQuantity());
        bottle.setImageDataUrl(ImageDataUrlValidator.validateAndNormalize(request.imageDataUrl()));
    }

    private void validateRequest(BottleRequest request) {
        if (request.purchasePrice().compareTo(BigDecimal.ONE) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Закупочная цена флакончика должна быть не меньше 1 сом");
        }
        if (request.salePrice().compareTo(BigDecimal.ONE) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Цена продажи флакончика должна быть не меньше 1 сом");
        }
        if (request.volumeMl() < 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Объём флакончика должен быть больше нуля");
        }
        if (request.stockQuantity() < 0 || request.minStockQuantity() < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Остаток флакончиков не может быть отрицательным");
        }
        ImageDataUrlValidator.validateAndNormalize(request.imageDataUrl());
    }

    private void notifyIfLowStock(Bottle bottle) {
        if (bottle.getStockQuantity() <= bottle.getMinStockQuantity()) {
            notifications.notifyAdmins("Низкий остаток флакончиков: " + bottle.getName() + " — " + bottle.getStockQuantity() + " шт.");
        }
    }

    private BottleResponse toResponse(Bottle bottle) {
        return new BottleResponse(
                bottle.getId(),
                bottle.getName(),
                bottle.getVolumeMl(),
                bottle.getSku(),
                bottle.getPurchasePrice(),
                bottle.getSalePrice(),
                bottle.getStockQuantity(),
                bottle.getMinStockQuantity(),
                bottle.getStatus(),
                bottle.getImageDataUrl()
        );
    }
}
