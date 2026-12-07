package com.telious.worksphere.web;

import com.telious.worksphere.domain.LeaveType;
import com.telious.worksphere.dto.LeaveApplyForm;
import com.telious.worksphere.service.LeaveService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class LeaveController {

    private final LeaveService leaveService;

    public LeaveController(LeaveService leaveService) {
        this.leaveService = leaveService;
    }

    /** Employee view: my balance, my requests, and the apply form. */
    @GetMapping("/leave")
    public String myLeave(Model model) {
        model.addAttribute("active", "leave");
        model.addAttribute("balance", leaveService.currentUserBalance());
        model.addAttribute("requests", leaveService.myRequests());
        model.addAttribute("leaveTypes", LeaveType.values());
        if (!model.containsAttribute("leaveApplyForm")) {
            model.addAttribute("leaveApplyForm", new LeaveApplyForm());
        }
        return "leave/list";
    }

    @PostMapping("/leave/apply")
    public String apply(@Valid @ModelAttribute("leaveApplyForm") LeaveApplyForm form,
                        BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute("active", "leave");
            model.addAttribute("balance", leaveService.currentUserBalance());
            model.addAttribute("requests", leaveService.myRequests());
            model.addAttribute("leaveTypes", LeaveType.values());
            return "leave/list";
        }
        leaveService.applyForCurrentUser(form);
        return "redirect:/leave";
    }

    /** Manager/Admin view: pending requests to approve or reject. */
    @GetMapping("/leave/approvals")
    public String approvals(Model model) {
        model.addAttribute("active", "leave");
        model.addAttribute("pending", leaveService.pendingForApprover());
        return "leave/approvals";
    }

    @PostMapping("/leave/{id}/approve")
    public String approve(@PathVariable Long id) {
        leaveService.approve(id);
        return "redirect:/leave/approvals";
    }

    @PostMapping("/leave/{id}/reject")
    public String reject(@PathVariable Long id) {
        leaveService.reject(id);
        return "redirect:/leave/approvals";
    }
}
