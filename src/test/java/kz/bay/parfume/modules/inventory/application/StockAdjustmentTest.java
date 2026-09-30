package kz.bay.parfume.modules.inventory.application;
import org.junit.jupiter.api.Test;
import kz.bay.parfume.shared.exception.ApiException;
import static org.assertj.core.api.Assertions.*;
class StockAdjustmentTest {
    @Test void inventoryAcceptsZeroAndUnchangedFact() {
        assertThat(StockAdjustment.next(80, 2, 0, "INVENTORY", 2L)).isZero();
        assertThat(StockAdjustment.next(80, 2, 80, "INVENTORY", 2L)).isEqualTo(80);
        assertThat(StockAdjustment.next(80, 2, 90, "INVENTORY", 2L)).isEqualTo(90);
    }
    @Test void rejectsStaleInventoryEvenWhenStockHasReturnedToSameQuantity() {
        assertThatThrownBy(() -> StockAdjustment.next(100, 3, 90, "INVENTORY", 1L)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> StockAdjustment.next(80, 2, 90, "INVENTORY", null)).isInstanceOf(ApiException.class);
    }
    @Test void rejectsOverflowUnderflowAndZeroReceipt() {
        assertThatThrownBy(() -> StockAdjustment.next(Integer.MAX_VALUE, 0, 1, "RECEIPT", null)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> StockAdjustment.next(0, 0, 1, "WRITE_OFF", null)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> StockAdjustment.next(10, 0, 0, "INCOME", null)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> StockAdjustment.next(10, 0, -1, "WRITE_OFF", null)).isInstanceOf(ApiException.class);
    }
}
