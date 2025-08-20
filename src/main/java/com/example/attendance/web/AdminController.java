package com.example.attendance.web;

import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.attendance.service.AttendanceService;

@Controller
@RequestMapping("/admin/attendances")
public class AdminController {

    private final AttendanceService attendanceService;

    public AdminController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping
    public String list(@RequestParam(required=false) String ym,
                       @RequestParam(required=false, name="q") String keyword,
                       Model model) {
        var month = (ym != null) ? YearMonth.parse(ym) : YearMonth.now();
        var list = attendanceService.searchByMonthAndName(month, keyword);

        model.addAttribute("month", month);
        model.addAttribute("q", keyword == null ? "" : keyword);
        model.addAttribute("attendances", list);

        // ★ 追加：テンプレで使う月を事前計算
        model.addAttribute("prevMonth", month.minusMonths(1));
        model.addAttribute("nextMonth", month.plusMonths(1));
        model.addAttribute("nowMonth", YearMonth.now());
        return "admin/attendances";
    }


    @GetMapping("/export")
    public void exportCsv(@RequestParam String ym,
                          @RequestParam(required=false, name="q") String keyword,
                          HttpServletResponse resp) throws Exception {
        var month = YearMonth.parse(ym);
        var list = attendanceService.searchByMonthAndName(month, keyword);

        // UTF-8 with BOM（Excel対策）
        resp.setCharacterEncoding(StandardCharsets.UTF_8.name());
        resp.setContentType("text/csv; charset=UTF-8");
        var filename = "attendance_" + ym + (keyword!=null && !keyword.isBlank() ? "_q-" + keyword : "") + ".csv";
        resp.setHeader("Content-Disposition","attachment; filename=\"" + filename + "\"");

        var dt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

        try (var os = resp.getOutputStream()) {
            // BOM
            os.write(new byte[]{(byte)0xEF,(byte)0xBB,(byte)0xBF});
            var pw = new PrintWriter(os, true, StandardCharsets.UTF_8);
            pw.println("従業員名,日付,出勤,退勤,休憩(分),実働(分)");
            for (var a : list) {
                var worked = attendanceService.calculateWorkingHours(a);
                var br = attendanceService.calculateBreak(worked);
                String cin = a.getClockInTime()==null?"":dt.format(a.getClockInTime());
                String cout = a.getClockOutTime()==null?"":dt.format(a.getClockOutTime());
                pw.printf("%s,%s,%s,%s,%d,%d%n",
                        a.getUser().getFullName(),
                        a.getAttendanceDate(),
                        cin, cout,
                        br.toMinutes(),
                        worked.toMinutes());
            }
            pw.flush();
        }
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        var a = attendanceService.findById(id); // サービスに小メソッド用意
        var f = new AttendanceEditForm();
        f.setId(a.getId());
        f.setAttendanceDate(a.getAttendanceDate());
        f.setClockInTime(a.getClockInTime());
        f.setClockOutTime(a.getClockOutTime());
        model.addAttribute("form", f);
        model.addAttribute("userName", a.getUser().getFullName());
        return "admin/edit";
    }

    @PostMapping("/update")
    public String update(@Valid @ModelAttribute("form") AttendanceEditForm form,
                         BindingResult br, RedirectAttributes ra, Model model) {
        if (br.hasErrors() || form.getClockOutTime().isBefore(form.getClockInTime())) {
            if (form.getClockOutTime()!=null && form.getClockInTime()!=null &&
                form.getClockOutTime().isBefore(form.getClockInTime())) {
                br.reject("time.order", "退勤は出勤より後である必要があります");
            }
            // 失敗時に従業員名を再セット
            var a = attendanceService.findById(form.getId());
            model.addAttribute("userName", a.getUser().getFullName());
            return "admin/edit";
        }
        attendanceService.updateAttendance(form);
        ra.addFlashAttribute("msg", "更新しました");
        return "redirect:/admin/attendances";
    }

}
