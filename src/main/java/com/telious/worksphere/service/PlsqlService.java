package com.telious.worksphere.service;

import com.telious.worksphere.exception.BusinessException;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.SqlOutParameter;
import org.springframework.jdbc.core.SqlParameter;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Types;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Thin Java wrapper around the Oracle PL/SQL package {@code PKG_WORKSPHERE}.
 *
 * <p>Why call PL/SQL at all? Some rules (leave approval + balance accounting)
 * are enforced in the database so they hold no matter which client performs them,
 * and run close to the data. This class shows how Spring JDBC invokes stored
 * procedures/functions with <b>bind variables only</b> (SQL-injection safe).
 */
@Service
public class PlsqlService {

    private static final String PACKAGE = "PKG_WORKSPHERE";

    private final JdbcTemplate jdbcTemplate;
    private final DataSource dataSource;

    public PlsqlService(JdbcTemplate jdbcTemplate, DataSource dataSource) {
        this.jdbcTemplate = jdbcTemplate;
        this.dataSource = dataSource;
    }

    /**
     * Approve a leave request via {@code PKG_WORKSPHERE.PRC_APPROVE_LEAVE}. The
     * procedure validates the remaining balance and raises ORA-20001 if there is
     * not enough; we translate that into a clean {@link BusinessException}. A DB
     * trigger then decrements the leave balance.
     */
    public void approveLeave(Long leaveId, Long approverEmployeeId) {
        SimpleJdbcCall call = new SimpleJdbcCall(dataSource)
                .withCatalogName(PACKAGE)
                .withProcedureName("PRC_APPROVE_LEAVE")
                .withoutProcedureColumnMetaDataAccess()
                .declareParameters(
                        new SqlParameter("p_leave_id", Types.NUMERIC),
                        new SqlParameter("p_approver_id", Types.NUMERIC));

        Map<String, Object> in = new HashMap<>();
        in.put("p_leave_id", leaveId);
        in.put("p_approver_id", approverEmployeeId);

        try {
            call.execute(in);
        } catch (DataAccessException ex) {
            throw translate(ex);
        }
    }

    /**
     * Monthly attendance tallies via
     * {@code PKG_WORKSPHERE.PRC_CALCULATE_MONTHLY_ATTENDANCE} (three OUT params).
     */
    public MonthlyAttendance monthlyAttendance(Long employeeId, int month, int year) {
        SimpleJdbcCall call = new SimpleJdbcCall(dataSource)
                .withCatalogName(PACKAGE)
                .withProcedureName("PRC_CALCULATE_MONTHLY_ATTENDANCE")
                .withoutProcedureColumnMetaDataAccess()
                .declareParameters(
                        new SqlParameter("p_emp_id", Types.NUMERIC),
                        new SqlParameter("p_month", Types.NUMERIC),
                        new SqlParameter("p_year", Types.NUMERIC),
                        new SqlOutParameter("p_present", Types.NUMERIC),
                        new SqlOutParameter("p_absent", Types.NUMERIC),
                        new SqlOutParameter("p_half", Types.NUMERIC));

        Map<String, Object> in = new HashMap<>();
        in.put("p_emp_id", employeeId);
        in.put("p_month", month);
        in.put("p_year", year);

        try {
            Map<String, Object> out = caseInsensitive(call.execute(in));
            return new MonthlyAttendance(
                    intValue(out.get("p_present")),
                    intValue(out.get("p_absent")),
                    intValue(out.get("p_half")));
        } catch (DataAccessException ex) {
            throw translate(ex);
        }
    }

    /**
     * Remaining leave balance via {@code PKG_WORKSPHERE.FN_GET_LEAVE_BALANCE}.
     * Called with a plain {@code SELECT ... FROM dual} - the simplest, most robust
     * way to invoke a packaged function. Parameters are still bind variables.
     */
    public int remainingLeaveBalance(Long employeeId, int year) {
        Integer result = jdbcTemplate.queryForObject(
                "SELECT " + PACKAGE + ".FN_GET_LEAVE_BALANCE(?, ?) FROM dual",
                Integer.class, employeeId, year);
        return result != null ? result : 0;
    }

    // ---------------------------------------------------------------- helpers

    private BusinessException translate(DataAccessException ex) {
        String msg = ex.getMostSpecificCause().getMessage();
        if (msg != null && msg.contains("ORA-20001")) {
            // Keep only the human part after the ORA code, if present.
            int idx = msg.indexOf("ORA-20001:");
            String friendly = idx >= 0 ? msg.substring(idx + "ORA-20001:".length()).trim() : msg;
            // Cut at the next ORA- line if the stack appended more.
            int nl = friendly.indexOf("ORA-");
            if (nl > 0) {
                friendly = friendly.substring(0, nl).trim();
            }
            return new BusinessException(friendly.isBlank() ? "Insufficient leave balance." : friendly);
        }
        return new BusinessException("Operation could not be completed.");
    }

    private Map<String, Object> caseInsensitive(Map<String, Object> source) {
        Map<String, Object> result = new LinkedHashMap<>();
        source.forEach((k, v) -> result.put(k.toLowerCase(), v));
        return result;
    }

    private int intValue(Object o) {
        return o instanceof Number n ? n.intValue() : 0;
    }

    /** Result of the monthly-attendance procedure. */
    public record MonthlyAttendance(int present, int absent, int halfDay) {
    }
}
