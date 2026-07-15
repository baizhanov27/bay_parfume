package kz.bay.parfume.controller;

import kz.bay.parfume.dto.common.ApiResponse;
import kz.bay.parfume.dto.perfume.PerfumeResponse;
import kz.bay.parfume.dto.report.CashShiftReportResponse;
import kz.bay.parfume.dto.report.DailyReportResponse;
import kz.bay.parfume.dto.report.PeriodReportResponse;
import kz.bay.parfume.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;


    @GetMapping("/cash-shifts/{id}")
    public ApiResponse<CashShiftReportResponse> cashShift(@PathVariable Long id) {
        return ApiResponse.ok(reportService.getCashShiftReport(id));
    }

    @GetMapping("/daily")
    public ApiResponse<DailyReportResponse> daily(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return ApiResponse.ok(reportService.getDailyReport(date));
    }

    @GetMapping("/period")
    public ApiResponse<PeriodReportResponse> period(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ApiResponse.ok(reportService.getPeriodReport(from, to));
    }

    @GetMapping("/low-stock")
    public ApiResponse<List<PerfumeResponse>> lowStock() {
        return ApiResponse.ok(reportService.getLowStockReport());
    }
}
