package kz.bay.parfume.modules.workspace.api;
import org.springframework.web.bind.annotation.*;
import org.springframework.format.annotation.DateTimeFormat;
import kz.bay.parfume.modules.workspace.application.WorkspaceReadService;
import kz.bay.parfume.shared.api.ApiResponse;
import java.time.LocalDate;
@RestController
@RequestMapping("/api/workspace")
@lombok.RequiredArgsConstructor
public class WorkspaceController {
    private final WorkspaceReadService service;
    @GetMapping("/{resource}")
    public ApiResponse<WorkspaceReadService.Page> read(@PathVariable String resource,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="") String status,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,@RequestParam(defaultValue="false") boolean mine,@RequestParam(required=false) Long shiftId) {
        return ApiResponse.ok(service.read(resource,page,size,q,status,from,to,mine,shiftId));
    }
    @GetMapping("/{resource}/{id}/image") public ApiResponse<String> image(@PathVariable String resource,@PathVariable long id) { return ApiResponse.ok(service.image(resource,id)); }
}
