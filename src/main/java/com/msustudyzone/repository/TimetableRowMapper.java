package com.msustudyzone.repository;

import com.msustudyzone.model.DayOfWeek;
import com.msustudyzone.model.TimetableEntry;
import org.springframework.jdbc.core.RowMapper;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;

/**
 * Maps relational query result sets to TimetableEntry domain entities.
 */
public class TimetableRowMapper implements RowMapper<TimetableEntry> {

    @Override
    public TimetableEntry mapRow(ResultSet rs, int rowNum) throws SQLException {
        TimetableEntry entry = new TimetableEntry();
        entry.setId(rs.getLong("id"));
        entry.setBranchId(rs.getLong("branch_id"));
        entry.setSemesterId(rs.getLong("semester_id"));
        entry.setSubjectId(rs.getLong("subject_id"));
        entry.setDayOfWeek(DayOfWeek.valueOf(rs.getString("day_of_week")));

        Date lectureDate = rs.getDate("lecture_date");
        if (lectureDate != null) {
            entry.setLectureDate(lectureDate.toLocalDate());
        }

        Time startTime = rs.getTime("start_time");
        if (startTime != null) {
            entry.setStartTime(startTime.toLocalTime());
        }

        Time endTime = rs.getTime("end_time");
        if (endTime != null) {
            entry.setEndTime(endTime.toLocalTime());
        }

        entry.setClassroom(rs.getString("classroom"));
        entry.setFacultyName(rs.getString("faculty_name"));

        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            entry.setCreatedAt(ts.toLocalDateTime());
        }

        if (hasColumn(rs, "branch_name")) {
            entry.setBranchName(rs.getString("branch_name"));
        }
        if (hasColumn(rs, "semester_number")) {
            entry.setSemesterNumber(rs.getInt("semester_number"));
        }
        if (hasColumn(rs, "subject_name")) {
            entry.setSubjectName(rs.getString("subject_name"));
        }
        if (hasColumn(rs, "subject_code")) {
            entry.setSubjectCode(rs.getString("subject_code"));
        }

        return entry;
    }

    private boolean hasColumn(ResultSet rs, String columnName) {
        try {
            rs.findColumn(columnName);
            return true;
        } catch (SQLException ignored) {
            return false;
        }
    }
}
