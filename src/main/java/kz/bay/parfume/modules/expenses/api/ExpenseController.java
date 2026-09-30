package kz.bay.parfume.modules.expenses.api;

import jakarta.validation.Valid;
import kz.bay.parfume.shared.api.ApiResponse;
import kz.bay.parfume.modules.expenses.dto.ExpenseRequest;
import kz.bay.parfume.modules.expenses.dto.ExpenseResponse;
import kz.bay.parfume.modules.expenses.application.ExpenseService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/expenses")
public class ExpenseController {

    private final ExpenseService expenseService;

    @GetMapping
    public ApiResponse<List<ExpenseResponse>> findAll() {
        throw new kz.bay.parfume.shared.exception.ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, "Используйте /api/workspace/expenses с page и size");
    }

    @PostMapping
    public ApiResponse<ExpenseResponse> create(@Valid @RequestBody ExpenseRequest request) {
        return ApiResponse.ok("Расход добавлен", expenseService.create(request));
    }
}
