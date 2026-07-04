package kz.bay.parfume.controller;

import jakarta.validation.Valid;
import kz.bay.parfume.dto.common.ApiResponse;
import kz.bay.parfume.dto.expense.ExpenseRequest;
import kz.bay.parfume.dto.expense.ExpenseResponse;
import kz.bay.parfume.service.ExpenseService;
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
        return ApiResponse.ok(expenseService.findAll());
    }

    @PostMapping
    public ApiResponse<ExpenseResponse> create(@Valid @RequestBody ExpenseRequest request) {
        return ApiResponse.ok("Расход добавлен", expenseService.create(request));
    }
}
