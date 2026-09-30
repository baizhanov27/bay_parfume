package kz.bay.parfume.modules.workspace.application;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import kz.bay.parfume.shared.security.*;
import kz.bay.parfume.shared.exception.ApiException;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.time.*;
@Service
@lombok.RequiredArgsConstructor
public class WorkspaceReadService {
    private final JdbcTemplate jdbc;
    @Value("${app.business-time-zone:Asia/Bishkek}") private String zone="Asia/Bishkek";
    public record Page(List<Map<String,Object>> items,long total,int page,int size,Map<String,Object> totals) {}
    @Transactional(readOnly=true, isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Page read(String resource,int page,int size,String q,String status,LocalDate from,LocalDate to,boolean mine,Long shiftId) {
        var actor=SecurityUtils.requireCurrentUser();
        if(page<0 || page>100000 || size<1 || size>100 || q.length()>160) throw new ApiException(HttpStatus.BAD_REQUEST,"Недопустимые параметры страницы");
        if(!Set.of("sales","perfumes","bottles","expenses","audit","workers","registrations").contains(resource)) throw new ApiException(HttpStatus.NOT_FOUND,"Раздел не найден");
        if(!Set.of("sales","perfumes","bottles").contains(resource) && actor.role()!=Role.ADMIN) throw new ApiException(HttpStatus.FORBIDDEN,"Доступно только ADMIN");
        Set<String> allowedStatuses=switch(resource) {
            case "sales" -> Set.of("","ALL","CASH","CARD","TRANSFER","MIXED");
            case "perfumes","bottles" -> Set.of("","ALL","ACTIVE","ARCHIVED","LOW");
            case "registrations" -> Set.of("","ALL","PENDING","APPROVED","REJECTED");
            default -> Set.of("");
        };
        if(!allowedStatuses.contains(status)) throw new ApiException(HttpStatus.BAD_REQUEST,"Недопустимый фильтр статуса");
        List<Object> args=new ArrayList<>();String where=" where 1=1";String table=resource;String select;String sort="t.id desc";
        if(resource.equals("sales")) {
            table="sales t join users u on u.id=t.trader_id join cash_shifts c on c.id=t.shift_id";
            if(actor.role()!=Role.ADMIN || mine) {where+=" and t.trader_id=?";args.add(actor.id());}
            if(shiftId!=null) {where+=" and t.shift_id=?";args.add(shiftId);}
            select="t.id,t.shift_id as \"shiftId\",c.daily_shift_number as \"shiftDailyNumber\",t.trader_id as \"traderId\",u.full_name as \"traderFullName\",t.payment_method as \"paymentMethod\",t.total_amount as \"totalAmount\",t.gross_amount as \"grossAmount\",t.discount_amount as \"discountAmount\",t.discount_percent as \"discountPercent\",t.cash_amount as \"cashAmount\",t.non_cash_amount as \"nonCashAmount\",t.created_at as \"createdAt\"";
            if(!status.isBlank() && !status.equals("ALL")) {where+=" and t.payment_method=?";args.add(status);}
        } else if(resource.equals("perfumes") || resource.equals("bottles")) {
            table=resource+" t";
            select="t.id,t.name,t.sku,t.volume_ml as \"volumeMl\",t.purchase_price as \"purchasePrice\",t.sale_price as \"salePrice\",t.stock_quantity as \"stockQuantity\",t.min_stock_quantity as \"minStockQuantity\",t.status,t.version,(t.image_data_url is not null) as \"hasImage\"";
            if(resource.equals("perfumes")) select+=",t.brand,t.max_sale_volume_ml as \"maxSaleVolumeMl\"";
            if(!status.isBlank() && !status.equals("ALL")) {if(status.equals("LOW")) where+=" and t.status='ACTIVE' and t.stock_quantity<=t.min_stock_quantity";else {where+=" and t.status=?";args.add(status);}}
            sort="t.id";
        } else if(resource.equals("expenses")) {
            table="expenses t";select="t.id,t.title,t.category,t.amount,t.comment,t.created_by_user_id as \"createdByUserId\",t.cash_shift_id as \"cashShiftId\",t.created_at as \"createdAt\"";
        } else if(resource.equals("audit")) {
            table="audit_log t left join users u on u.id=t.actor_user_id";select="t.id,t.actor_user_id as \"actorUserId\",u.full_name as \"actorFullName\",u.role as \"actorRole\",t.action,t.entity_type as \"entityType\",t.entity_id as \"entityId\",t.details,t.ip_address as \"ipAddress\",t.user_agent as \"userAgent\",t.created_at as \"createdAt\"";
        } else if(resource.equals("workers")) {
            table="users t";select="t.id,t.full_name as \"fullName\",t.phone,t.email,t.role,t.status";
        } else {
            table="registration_requests t";select="t.id,t.full_name as \"fullName\",t.phone,t.email,t.requested_role as \"requestedRole\",t.status,t.admin_comment as \"adminComment\",t.created_at as \"createdAt\",t.processed_at as \"processedAt\"";
            if(!status.isBlank() && !status.equals("ALL")) {where+=" and t.status=?";args.add(status);}
        }
        String searchDocument = switch(resource) {
            case "sales" -> "concat_ws(' ',u.full_name,cast(t.id as text))";
            case "perfumes" -> "concat_ws(' ',t.brand,t.name,t.sku)";
            case "bottles" -> "concat_ws(' ',t.name,t.sku)";
            case "expenses" -> "concat_ws(' ',t.title,t.category,t.comment)";
            case "audit" -> "concat_ws(' ',u.full_name,t.action,t.entity_type,t.details)";
            default -> "concat_ws(' ',t.full_name,t.phone,t.email)";
        };
        if (!q.isBlank()) {
            where += " and bay_search_score("+searchDocument+",?)>0";
            args.add(q);
            sort = "bay_search_score("+searchDocument+",?) desc,"+sort;
        }
        if(from!=null || to!=null) {
            if(!Set.of("sales","expenses","audit","registrations").contains(resource) || from==null || to==null || from.isAfter(to) || from.plusYears(1).isBefore(to)) throw new ApiException(HttpStatus.BAD_REQUEST,"Недопустимый период");
            where+=" and t.created_at>=? and t.created_at<?";args.add(from.atStartOfDay(ZoneId.of(zone)).toOffsetDateTime());args.add(to.plusDays(1).atStartOfDay(ZoneId.of(zone)).toOffsetDateTime());
        }
        Long total=jdbc.queryForObject("select count(*) from "+table+where,Long.class,args.toArray());
        Map<String,Object> totals=Map.of();
        if(resource.equals("sales")) totals=jdbc.queryForMap("select coalesce(sum(t.total_amount),0) as revenue,count(*) as \"salesCount\",coalesce(sum((select coalesce(sum(i.quantity),0) from sale_items i where i.sale_id=t.id and i.item_type='PERFUME')),0) as \"soldItems\",coalesce(sum((select coalesce(sum(i.quantity),0) from sale_items i where i.sale_id=t.id and i.item_type='BOTTLE')),0) as \"soldBottles\" from "+table+where,args.toArray());
        List<Object> paged=new ArrayList<>(args);if(!q.isBlank()) paged.add(q);paged.add(size);paged.add((long)page*size);
        List<Map<String,Object>> rows=jdbc.queryForList("select "+select+" from "+table+where+" order by "+sort+" limit ? offset ?",paged.toArray());
        for(var row:rows) for(var entry:new ArrayList<>(row.entrySet())) if(entry.getValue() instanceof java.sql.Timestamp timestamp) row.put(entry.getKey(),timestamp.toInstant().toString());
        if(resource.equals("sales") && !rows.isEmpty()) {
            String placeholders=String.join(",",Collections.nCopies(rows.size(),"?"));
            var items=jdbc.queryForList("select i.id,i.sale_id as \"saleId\",i.perfume_id as \"perfumeId\",i.bottle_id as \"bottleId\",i.item_type as \"itemType\",i.quantity,i.oil_ml as \"oilMl\",i.water_ml as \"waterMl\",i.unit_price as \"unitPrice\",i.purchase_price_at_sale as \"purchasePriceAtSale\",i.unit_price*i.quantity as \"lineTotal\",coalesce(p.name,b.name) as name,p.brand,coalesce(p.sku,b.sku) as sku,case when i.item_type='BOTTLE' then 'шт' else 'мл' end as \"unitLabel\" from sale_items i left join perfumes p on p.id=i.perfume_id left join bottles b on b.id=i.bottle_id where i.sale_id in ("+placeholders+") order by i.id",rows.stream().map(row->row.get("id")).toArray());
            var grouped=items.stream().collect(java.util.stream.Collectors.groupingBy(item->((Number)item.get("saleId")).longValue()));
            rows.forEach(row->row.put("items",grouped.getOrDefault(((Number)row.get("id")).longValue(),List.of())));
        }
        return new Page(rows,total,page,size,totals);
    }
    @Transactional(readOnly=true)
    public String image(String resource,long id) {
        SecurityUtils.requireCurrentUser();
        if(!Set.of("perfumes","bottles").contains(resource)) throw new ApiException(HttpStatus.NOT_FOUND,"Фото не найдено");
        var rows=jdbc.queryForList("select image_data_url from "+resource+" where id=?",id);
        if(rows.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND,"Фото не найдено");
        return (String)rows.getFirst().get("image_data_url");
    }
}
