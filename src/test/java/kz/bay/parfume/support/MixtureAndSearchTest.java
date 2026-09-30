package kz.bay.parfume.support;

import kz.bay.parfume.modules.workspace.application.WorkspaceReadService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import java.math.BigDecimal;
import static org.assertj.core.api.Assertions.*;

@Import({WorkspaceReadService.class,
        kz.bay.parfume.modules.sales.application.SaleService.class,
        kz.bay.parfume.modules.inventory.application.StockMovementService.class,
        kz.bay.parfume.modules.settings.application.SettingsService.class})
class MixtureAndSearchTest extends PostgresIntegrationTest {
    @Autowired WorkspaceReadService reads;
    @Autowired kz.bay.parfume.modules.sales.application.SaleService sales;
    @org.springframework.boot.test.mock.mockito.MockBean kz.bay.parfume.modules.audit.application.AuditLogService audit;
    @org.springframework.boot.test.mock.mockito.MockBean kz.bay.parfume.shared.notification.NotificationGateway notifications;

    @org.junit.jupiter.api.BeforeEach void clean() {
        jdbc.execute("truncate users,perfumes,bottles cascade");
    }

    @Test void saleStoresRecipeAndOnlyConsumesOilOnce() {
        Long uid=user("ADMIN");actor(uid);
        Long product=jdbc.queryForObject("insert into perfumes(brand,name,volume_ml,sku,purchase_price,sale_price,stock_quantity,min_stock_quantity,max_sale_volume_ml,status,created_at,updated_at,version) values ('B','N',50,'MIX',1.01,10,50,1,5000,'ACTIVE',now(),now(),0) returning id",Long.class);
        Long shift=jdbc.queryForObject("insert into cash_shifts(opened_by_user_id,status,opening_cash,opened_at,business_date,daily_shift_number) values (?,'OPEN',0,now(),current_date,1) returning id",Long.class,uid);
        var request=new kz.bay.parfume.modules.sales.dto.SaleRequest(shift,
                kz.bay.parfume.modules.sales.domain.PaymentMethod.CARD,null,null,null,null,
                java.util.List.of(new kz.bay.parfume.modules.sales.dto.SaleItemRequest(product,10)),new BigDecimal("100"));
        var sale=sales.create(request,"mixture-test-key-0001");
        assertThat(sales.create(request,"mixture-test-key-0001").id()).isEqualTo(sale.id());
        var item=sales.findById(sale.id()).items().getFirst();
        assertThat(item.oilMl()).isEqualByComparingTo("6");
        assertThat(item.waterMl()).isEqualByComparingTo("4");
        assertThat(item.purchasePriceAtSale()).isEqualByComparingTo("0.606");
        assertThat(jdbc.queryForObject("select stock_quantity from perfumes where id=?",BigDecimal.class,product)).isEqualByComparingTo("44");
        assertThat(jdbc.queryForObject("select delta from stock_movements where perfume_id=?",BigDecimal.class,product)).isEqualByComparingTo("-6");
        var page=reads.read("sales",0,20,"","",null,null,false,shift);
        assertThat(page.total()).isEqualTo(1);
        assertThat(page.items().getFirst().get("items").toString()).contains("oilMl=6.00","waterMl=4.00");
    }

    @Test void searchHandlesCyrillicTyposTranspositionsAndPartialNames() {
        assertThat(score("Габа", "габа")).isEqualTo(2);
        assertThat(score("Габа", "габ")).isEqualTo(2);
        assertThat(score("Габа", "гапа")).isGreaterThan(0);
        assertThat(score("Chanel", "Chnael")).isGreaterThan(0);
        assertThat(score("Chanel Gabrielle", "gabrielle chanel")).isGreaterThan(0);
        assertThat(score("Ёлка", "елка")).isEqualTo(2);
        assertThat(score("Chanel", "Dior")).isZero();
        assertThat(score("Габа", "%")).isZero();
        assertThat(score("Габа", "_")).isZero();
    }

    @Test void searchRanksBeforePaginationAndRetainsFilters() {
        actor(user("ADMIN"));
        jdbc.update("insert into perfumes(brand,name,volume_ml,sku,purchase_price,sale_price,stock_quantity,min_stock_quantity,max_sale_volume_ml,status,created_at,updated_at,version) values ('Brand','Гапа',50,'TYPO',2,10,50,1,5000,'ACTIVE',now(),now(),0),('Brand','Габа',50,'EXACT',2,10,50,1,5000,'ACTIVE',now(),now(),0),('Brand','Габа',50,'ARCHIVED',2,10,50,1,5000,'ARCHIVED',now(),now(),0)");
        var first=reads.read("perfumes",0,1,"габа","ACTIVE",null,null,false,null);
        var second=reads.read("perfumes",1,1,"габа","ACTIVE",null,null,false,null);
        assertThat(first.total()).isEqualTo(2);
        assertThat(first.items().getFirst().get("sku")).isEqualTo("EXACT");
        assertThat(second.items().getFirst().get("sku")).isEqualTo("TYPO");
    }

    @Test void decimalStockPersistsWithoutRounding() {
        Long id=jdbc.queryForObject("insert into perfumes(brand,name,volume_ml,sku,purchase_price,sale_price,stock_quantity,min_stock_quantity,max_sale_volume_ml,status,created_at,updated_at,version) values ('B','N',50,'DECIMAL',2,10,50,1,5000,'ACTIVE',now(),now(),0) returning id",Long.class);
        jdbc.update("update perfumes set stock_quantity=stock_quantity-0.6 where id=?",id);
        assertThat(jdbc.queryForObject("select stock_quantity from perfumes where id=?",BigDecimal.class,id)).isEqualByComparingTo("49.4");
    }

    private double score(String document,String query) {
        return jdbc.queryForObject("select bay_search_score(?,?)",Double.class,document,query);
    }
}
