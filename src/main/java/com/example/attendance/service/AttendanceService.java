package com.example.attendance.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.attendance.domain.Attendance;
import com.example.attendance.domain.User;
import com.example.attendance.repository.AttendanceRepository;
import com.example.attendance.web.AttendanceEditForm;

@Service
public class AttendanceService {
    private final AttendanceRepository repo;
    public AttendanceService(AttendanceRepository repo) { this.repo = repo; }

    public void recordClockIn(User user) {
        var today = LocalDate.now(ZoneId.of("Asia/Tokyo"));
        var att = repo.findByUserIdAndAttendanceDate(user.getId(), today).orElseGet(() ->
                Attendance.builder().user(user).attendanceDate(today).build());
        if (att.getClockInTime() == null) {
            att.setClockInTime(LocalDateTime.now(ZoneId.of("Asia/Tokyo")));
            repo.save(att);
        }
    }

    public void recordClockOut(User user) {
        var today = LocalDate.now(ZoneId.of("Asia/Tokyo"));
        var att = repo.findByUserIdAndAttendanceDate(user.getId(), today)
                .orElseThrow(() -> new IllegalStateException("出勤打刻がありません"));
        if (att.getClockOutTime() == null) {
            att.setClockOutTime(LocalDateTime.now(ZoneId.of("Asia/Tokyo")));
            repo.save(att);
        }
    }

    public List<Attendance> findByUserAndMonth(Long userId, YearMonth month) {
        var start = month.atDay(1);
        var end = month.atEndOfMonth();
        return repo.findByAttendanceDateBetweenOrderByAttendanceDateAsc(start, end)
                .stream().filter(a -> a.getUser().getId().equals(userId)).toList();
    }

    public List<Attendance> findByMonth(YearMonth month) {
        var start = month.atDay(1);
        var end = month.atEndOfMonth();
        return repo.findByAttendanceDateBetweenOrderByAttendanceDateAsc(start, end);
    }
    public List<Attendance> searchByMonthAndName(YearMonth month, String keyword) {
        var start = month.atDay(1);
        var end = month.atEndOfMonth();
        return repo.searchByMonthAndName(start, end, keyword);
    }

    /** 休憩：8時間以上は一律1時間 */
    public Duration calculateBreak(Duration worked) {
        return worked.compareTo(Duration.ofHours(8)) >= 0 ? Duration.ofHours(1) : Duration.ZERO;
    }

    public Duration calculateWorkingHours(Attendance a) {
        if (a.getClockInTime() == null || a.getClockOutTime() == null) return Duration.ZERO;
        var d = Duration.between(a.getClockInTime(), a.getClockOutTime());
        var breakD = calculateBreak(d);
        var result = d.minus(breakD);
        return result.isNegative() ? Duration.ZERO : result;
    }
    @Transactional
    public void updateAttendance(AttendanceEditForm form) {
        var a = repo.findById(form.getId()).orElseThrow();
        a.setClockInTime(form.getClockInTime());
        a.setClockOutTime(form.getClockOutTime());
        repo.save(a);
    }
    public Attendance findById(Long id) { return repo.findById(id).orElseThrow(); }

	public Optional<Attendance> findToday(Long userId, ZoneId zone) {
	    var today = LocalDate.now(zone);
	    return repo.findByUserIdAndAttendanceDate(userId, today);
}
}
