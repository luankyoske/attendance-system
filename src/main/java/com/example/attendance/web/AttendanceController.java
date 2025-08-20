package com.example.attendance.web;

import java.time.YearMonth;
import java.time.ZoneId;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.example.attendance.repository.UserRepository;
import com.example.attendance.service.AttendanceService;

@Controller
public class AttendanceController {
    private final AttendanceService attendanceService;
    private final UserRepository users;

    public AttendanceController(AttendanceService attendanceService, UserRepository users) {
        this.attendanceService = attendanceService;
        this.users = users;
    }

    @GetMapping("/")
    public String dashboard(@AuthenticationPrincipal UserDetails ud, Model model,
                            @RequestParam(required = false) String ym) {
        var user = users.findByUsername(ud.getUsername()).orElseThrow();
        var month = (ym != null) ? YearMonth.parse(ym) : YearMonth.now();
        var list = attendanceService.findByUserAndMonth(user.getId(), month);
        var zone = ZoneId.of("Asia/Tokyo");
        var today = attendanceService.findToday(user.getId(), zone);
        boolean canIn  = today.isEmpty() || today.get().getClockInTime() == null;
        boolean canOut = today.isPresent() && today.get().getClockInTime()!=null && today.get().getClockOutTime()==null;
        model.addAttribute("user", user);
        model.addAttribute("month", month);
        model.addAttribute("attendances", list);
        model.addAttribute("canIn", canIn);
        model.addAttribute("canOut", canOut);
        return "dashboard";
    }

    @PostMapping("/clock-in")
    public String clockIn(@AuthenticationPrincipal UserDetails ud) {
        var user = users.findByUsername(ud.getUsername()).orElseThrow();
        attendanceService.recordClockIn(user);
        return "redirect:/";
    }

    @PostMapping("/clock-out")
    public String clockOut(@AuthenticationPrincipal UserDetails ud) {
        var user = users.findByUsername(ud.getUsername()).orElseThrow();
        attendanceService.recordClockOut(user);
        return "redirect:/";
    }
}
