package com.telious.worksphere.web;

import com.telious.worksphere.repository.AuditLogRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Admin-only view of the security audit trail (URL is locked to ADMIN in SecurityConfig). */
@Controller
public class AuditController {

    private final AuditLogRepository auditLogRepository;

    public AuditController(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @GetMapping("/audit")
    public String audit(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("active", "audit");
        model.addAttribute("logs",
                auditLogRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, 25)));
        return "audit/list";
    }
}
