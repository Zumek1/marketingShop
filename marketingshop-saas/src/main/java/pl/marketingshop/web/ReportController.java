package pl.marketingshop.web;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import pl.marketingshop.report.ReportService;
import pl.marketingshop.user.CurrentUser;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@Controller
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/reports")
    public String reports(@AuthenticationPrincipal CurrentUser me, Model model) {
        model.addAttribute("report", reportService.build(me));
        return "reports";
    }

    @GetMapping("/reports/orders.csv")
    public ResponseEntity<byte[]> csv(@AuthenticationPrincipal CurrentUser me) {
        String filename = "zamowienia-" + LocalDate.now() + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(reportService.ordersCsv(me).getBytes(StandardCharsets.UTF_8));
    }
}
