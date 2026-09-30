package kz.bay.parfume.modules.reports.application;
import kz.bay.parfume.modules.reports.dto.*;
import kz.bay.parfume.modules.inventory.dto.PerfumeResponse;
import kz.bay.parfume.modules.cash.persistence.CashShiftRepository;
import kz.bay.parfume.shared.exception.ApiException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import java.math.*;
import java.time.*;
import java.util.*;
@Service
@lombok.RequiredArgsConstructor
@Transactional(readOnly=true, isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
public class ReportService {
    private final JdbcTemplate jdbc;
    private final CashShiftRepository cashShiftRepository;
    @Value("${app.business-time-zone:Asia/Bishkek}") private String businessTimeZone;
    private record Totals(long count,BigDecimal revenue,BigDecimal discounts,BigDecimal cash,BigDecimal cost,int perfume,int bottles,BigDecimal expenses) {
        BigDecimal gross(){return revenue.subtract(cost);}
        BigDecimal profit(){return gross().subtract(expenses);}
    }
    private Totals totals(String salesWhere,String expenseWhere,Object... args) {
        var s=jdbc.queryForMap("select count(*) n,coalesce(sum(total_amount),0) revenue,coalesce(sum(discount_amount),0) discounts,coalesce(sum(cash_amount),0) cash from sales s where "+salesWhere,args);
        var i=jdbc.queryForMap("select coalesce(sum(i.purchase_price_at_sale*i.quantity),0) cost,coalesce(sum(i.quantity) filter(where i.item_type='PERFUME'),0) perfume,coalesce(sum(i.quantity) filter(where i.item_type='BOTTLE'),0) bottles from sale_items i join sales s on s.id=i.sale_id where "+salesWhere,args);
        BigDecimal e=jdbc.queryForObject("select coalesce(sum(amount),0) from expenses s where "+expenseWhere,BigDecimal.class,args);
        return new Totals(((Number)s.get("n")).longValue(),(BigDecimal)s.get("revenue"),(BigDecimal)s.get("discounts"),(BigDecimal)s.get("cash"),(BigDecimal)i.get("cost"),Math.toIntExact(((Number)i.get("perfume")).longValue()),Math.toIntExact(((Number)i.get("bottles")).longValue()),e);
    }
    private Object[] bounds(LocalDate from,LocalDate to) {
        if(from==null||to==null||to.isBefore(from)||from.plusYears(1).isBefore(to)) throw new ApiException(HttpStatus.BAD_REQUEST,"Недопустимый период отчёта: максимум один год");
        ZoneId zone=ZoneId.of(businessTimeZone);
        return new Object[]{from.atStartOfDay(zone).toOffsetDateTime(),to.plusDays(1).atStartOfDay(zone).toOffsetDateTime()};
    }
    private static final String PERIOD="s.created_at>=? and s.created_at<?";
    public DailyReportResponse getDailyReport(LocalDate date) {
        Totals t=totals(PERIOD,PERIOD,bounds(date,date));
        return new DailyReportResponse(date,t.count,t.revenue,t.cost,t.expenses,t.gross(),t.profit(),t.perfume);
    }
    public PeriodReportResponse getPeriodReport(LocalDate from,LocalDate to) {
        Object[] args=bounds(from,to);Totals t=totals(PERIOD,PERIOD,args);
        var payments=jdbc.query("select payment_method,count(*) n,sum(total_amount) amount from sales s where "+PERIOD+" group by payment_method order by payment_method",(rs,n)->new PaymentBreakdownResponse(rs.getString(1),paymentTitle(rs.getString(1)),rs.getBigDecimal(3),rs.getLong(2)),args);
        var top=jdbc.query("select p.id,p.brand,p.name,p.sku,sum(i.quantity) qty,sum(i.unit_price*i.quantity) revenue from sale_items i join sales s on s.id=i.sale_id join perfumes p on p.id=i.perfume_id where "+PERIOD+" and i.item_type='PERFUME' group by p.id,p.brand,p.name,p.sku order by revenue desc,p.id limit 100",(rs,n)->new TopPerfumeResponse(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getInt(5),rs.getBigDecimal(6)),args);
        // Group in PostgreSQL: memory usage depends on days, never on receipt count.
        Object[] dailyArgs={businessTimeZone,args[0],args[1]};
        var sales=jdbc.queryForList("select (s.created_at at time zone ?)::date as report_day,count(*) n,sum(total_amount) revenue from sales s where "+PERIOD+" group by report_day",dailyArgs);
        var items=jdbc.queryForList("select (s.created_at at time zone ?)::date as report_day,sum(i.purchase_price_at_sale*i.quantity) cost,coalesce(sum(i.quantity) filter(where item_type='PERFUME'),0) qty from sale_items i join sales s on s.id=i.sale_id where "+PERIOD+" group by report_day",dailyArgs);
        var expenses=jdbc.queryForList("select (s.created_at at time zone ?)::date as report_day,sum(amount) amount from expenses s where "+PERIOD+" group by report_day",dailyArgs);
        Map<LocalDate,Map<String,Object>> sm=byDate(sales),im=byDate(items),em=byDate(expenses);
        List<PeriodBreakdownResponse> days=new ArrayList<>();
        for(LocalDate date=from;!date.isAfter(to);date=date.plusDays(1)) {
            var sd=sm.getOrDefault(date,Map.of());var id=im.getOrDefault(date,Map.of());var ed=em.getOrDefault(date,Map.of());
            BigDecimal revenue=decimal(sd,"revenue"),expense=decimal(ed,"amount");
            days.add(new PeriodBreakdownResponse(date,((Number)sd.getOrDefault("n",0L)).longValue(),revenue,expense,revenue.subtract(decimal(id,"cost")).subtract(expense),Math.toIntExact(((Number)id.getOrDefault("qty",0L)).longValue())));
        }
        return new PeriodReportResponse(from,to,t.count,t.perfume,t.revenue,t.discounts,t.cost,t.expenses,t.gross(),t.profit(),t.count==0?BigDecimal.ZERO:t.revenue.divide(BigDecimal.valueOf(t.count),2,RoundingMode.HALF_UP),payments,top,days);
    }
    private Map<LocalDate,Map<String,Object>> byDate(List<Map<String,Object>> rows) {
        Map<LocalDate,Map<String,Object>> result=new HashMap<>();rows.forEach(row->result.put(((java.sql.Date)row.get("report_day")).toLocalDate(),row));return result;
    }
    private BigDecimal decimal(Map<String,Object> row,String key){return (BigDecimal)row.getOrDefault(key,BigDecimal.ZERO);}
    public CashShiftReportResponse getCashShiftReport(Long shiftId) {
        var shift=cashShiftRepository.findById(shiftId).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Кассовая смена не найдена"));
        Totals t=totals("s.shift_id=?","s.cash_shift_id=?",shiftId);
        BigDecimal expected=shift.getOpeningCash().add(t.revenue).subtract(t.expenses);
        return new CashShiftReportResponse(shift.getId(),shift.getStatus(),shift.getOpenedByUserId(),shift.getClosedByUserId(),shift.getOpenedAt(),shift.getClosedAt(),t.count,t.perfume,t.bottles,shift.getOpeningCash(),t.cash,t.revenue,t.cost,t.expenses,t.gross(),t.profit(),expected,shift.getClosingCash(),shift.getClosingCash()==null?null:expected.subtract(shift.getClosingCash()));
    }
    public List<PerfumeResponse> getLowStockReport() {
        throw new ApiException(HttpStatus.BAD_REQUEST,"Используйте /api/workspace/perfumes?status=LOW с page и size");
    }
    private String paymentTitle(String method) {return switch(method){case "CASH"->"Наличные";case "CARD"->"Карта";case "TRANSFER"->"Перевод";case "MIXED"->"Смешанная оплата";default->method;};}
}
