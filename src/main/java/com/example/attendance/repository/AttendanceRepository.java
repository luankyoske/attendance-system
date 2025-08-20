package com.example.attendance.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.example.attendance.domain.Attendance;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    Optional<Attendance> findByUserIdAndAttendanceDate(Long userId, LocalDate date);

    @Query("""
      select a from Attendance a
      where a.attendanceDate between :start and :end
      order by a.attendanceDate asc
    """)
    List<Attendance> findByAttendanceDateBetweenOrderByAttendanceDateAsc(LocalDate start, LocalDate end);
    @Query("""
    		  select a from Attendance a
    		  join a.user u
    		  where a.attendanceDate between :start and :end
    		    and (:keyword is null or :keyword = '' or lower(u.fullName) like lower(concat('%', :keyword, '%')))
    		  order by u.fullName asc, a.attendanceDate asc
    		""")
    		List<Attendance> searchByMonthAndName(LocalDate start, LocalDate end, String keyword);

}
