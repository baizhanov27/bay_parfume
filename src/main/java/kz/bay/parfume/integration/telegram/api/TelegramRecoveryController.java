package kz.bay.parfume.integration.telegram.api;
import org.springframework.web.bind.annotation.*;
import kz.bay.parfume.integration.telegram.application.TelegramRecoveryService;
import kz.bay.parfume.shared.api.ApiResponse;
@RestController @RequestMapping("/api/admin/telegram") @lombok.RequiredArgsConstructor
public class TelegramRecoveryController {
    private final TelegramRecoveryService service;
    @GetMapping("/failures") public ApiResponse<java.util.Map<String,Object>> failures(){return ApiResponse.ok(service.failures());}
    @PostMapping("/notifications/{id}/retry") public ApiResponse<Void> retry(@PathVariable long id){service.retryNotification(id);return ApiResponse.ok("Повтор запланирован",null);}
    @PostMapping("/updates/{id}/replay") public ApiResponse<Void> replay(@PathVariable long id){service.replayUpdate(id);return ApiResponse.ok("Update обработан",null);}
}
