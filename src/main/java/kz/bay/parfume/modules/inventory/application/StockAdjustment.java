package kz.bay.parfume.modules.inventory.application;

import kz.bay.parfume.shared.exception.ApiException;
import org.springframework.http.HttpStatus;

final class StockAdjustment {
    private StockAdjustment() {}

    static java.math.BigDecimal next(java.math.BigDecimal stock, long version, java.math.BigDecimal quantity, String operation, Long expectedVersion) {
        if (quantity == null || operation == null || quantity.signum() < 0 || quantity.scale() > 2
                || (!operation.equals("INVENTORY") && quantity.signum() == 0))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Укажите допустимое количество с точностью до 0,01 мл");
        java.math.BigDecimal next;
        switch (operation) {
            case "INVENTORY" -> {
                if (expectedVersion == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Обновите данные товара перед инвентаризацией");
                if (expectedVersion != version) throw new ApiException(HttpStatus.CONFLICT, "STOCK_VERSION_CONFLICT", "Товар изменился. Обновите данные и повторите инвентаризацию");
                next = quantity;
            }
            case "INCOME", "RECEIPT" -> next = stock.add(quantity);
            case "WRITE_OFF" -> next = stock.subtract(quantity);
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Неизвестная операция склада");
        }
        if (next.signum() < 0 || next.compareTo(java.math.BigDecimal.valueOf(Integer.MAX_VALUE)) > 0)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Остаток не может быть отрицательным или превышать допустимый предел");
        return next;
    }

    static int next(int stock, long version, Integer quantity, String operation, Long expectedVersion) {
        if (quantity == null || operation == null || quantity < 0
                || (!operation.equals("INVENTORY") && quantity == 0)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Укажите допустимое количество");
        }
        long next;
        switch (operation) {
            case "INVENTORY" -> {
                if (expectedVersion == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Обновите данные товара перед инвентаризацией");
                if (expectedVersion != version) throw new ApiException(HttpStatus.CONFLICT, "STOCK_VERSION_CONFLICT", "Товар изменился. Обновите данные и повторите инвентаризацию");
                next = quantity;
            }
            case "INCOME", "RECEIPT" -> next = (long) stock + quantity;
            case "WRITE_OFF" -> next = (long) stock - quantity;
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Неизвестная операция склада");
        }
        if (next < 0 || next > Integer.MAX_VALUE) throw new ApiException(HttpStatus.BAD_REQUEST, "Остаток не может быть отрицательным или превышать допустимый предел");
        return (int) next;
    }
}
