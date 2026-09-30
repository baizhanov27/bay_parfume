package kz.bay.parfume.modules.sales.application;

import kz.bay.parfume.modules.sales.dto.SaleRequest;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.stream.Collectors;

final class SaleRequestFingerprint {
    private SaleRequestFingerprint() { }

    static String of(SaleRequest request) {
        String canonical = request.shiftId() + "|" + request.paymentMethod() + "|"
                + decimal(request.discountAmount()) + "|" + decimal(request.discountPercent()) + "|"
                + decimal(request.cashAmount()) + "|" + decimal(request.nonCashAmount()) + "|"
                + decimal(request.expectedTotal()) + "|" + request.items().stream()
                .map(item -> item.itemType() + ":" + item.perfumeId() + ":" + item.bottleId() + ":" + item.quantity())
                .sorted().collect(Collectors.joining(";"));
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    private static String decimal(BigDecimal value) {
        return value == null ? "null" : value.stripTrailingZeros().toPlainString();
    }
}
