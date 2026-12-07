package com.telious.worksphere.web;

import com.telious.worksphere.domain.AttendanceStatus;
import com.telious.worksphere.security.SecurityUser;
import com.telious.worksphere.service.AttendanceService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.LocalTime;

@Controller
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping("/attendance")
    public String myAttendance(@AuthenticationPrincipal SecurityUser user, Model model) {
        model.addAttribute("active", "attendance");
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("statuses", AttendanceStatus.values());
        if (user.getEmployeeId() != null) {
            model.addAttribute("history", attendanceService.historyFor(user.getEmployeeId()));
        }
        return "attendance/list";
    }

    @PostMapping("/attendance/mark")
    public String mark(@AuthenticationPrincipal SecurityUser user,
                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       @RequestParam AttendanceStatus status,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime checkIn,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime checkOut,
                       Model model) {
        // Service enforces that this is the user's own employee id (ownership check).
        attendanceService.mark(user.getEmployeeId(), date, status, checkIn, checkOut);
        return "redirect:/attendance";
    }
}
