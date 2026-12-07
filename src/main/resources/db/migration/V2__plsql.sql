-- ============================================================================
-- V2 - PL/SQL: package (function + procedures), triggers, exception handling.
--
-- This is the JD's headline requirement. Each PL/SQL object is terminated by a
-- line containing only "/", which Flyway's Oracle parser understands as the end
-- of a PL/SQL block (ordinary ";" inside the block does NOT end the statement).
--
-- Design:
--   * PKG_WORKSPHERE groups the callable logic (a function + two procedures).
--   * Triggers keep the leave balance correct and write a DB-level audit trail.
--   * User-defined errors (ORA-20001..) signal business-rule violations to Java,
--     where they are translated into clean messages (see PlsqlService).
-- ============================================================================

-- ------------------------------------------------- Package specification
CREATE OR REPLACE PACKAGE PKG_WORKSPHERE AS

    -- Remaining leave days for an employee in a year (0 if none on record).
    FUNCTION FN_GET_LEAVE_BALANCE(p_emp_id IN NUMBER, p_year IN NUMBER) RETURN NUMBER;

    -- Monthly attendance tallies (OUT parameters).
    PROCEDURE PRC_CALCULATE_MONTHLY_ATTENDANCE(
        p_emp_id  IN  NUMBER,
        p_month   IN  NUMBER,
        p_year    IN  NUMBER,
        p_present OUT NUMBER,
        p_absent  OUT NUMBER,
        p_half    OUT NUMBER);

    -- Approve a pending leave request (validates balance; raises ORA-20001 if short).
    PROCEDURE PRC_APPROVE_LEAVE(p_leave_id IN NUMBER, p_approver_id IN NUMBER);

END PKG_WORKSPHERE;
/

-- ------------------------------------------------- Package body
CREATE OR REPLACE PACKAGE BODY PKG_WORKSPHERE AS

    FUNCTION FN_GET_LEAVE_BALANCE(p_emp_id IN NUMBER, p_year IN NUMBER) RETURN NUMBER IS
        v_remaining NUMBER;
    BEGIN
        SELECT REMAINING_DAYS
          INTO v_remaining
          FROM LEAVE_BALANCE
         WHERE EMP_ID = p_emp_id
           AND BAL_YEAR = p_year;
        RETURN v_remaining;
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            RETURN 0;   -- no balance row yet -> treat as zero remaining
    END FN_GET_LEAVE_BALANCE;

    PROCEDURE PRC_CALCULATE_MONTHLY_ATTENDANCE(
        p_emp_id  IN  NUMBER,
        p_month   IN  NUMBER,
        p_year    IN  NUMBER,
        p_present OUT NUMBER,
        p_absent  OUT NUMBER,
        p_half    OUT NUMBER) IS
    BEGIN
        SELECT COUNT(*) INTO p_present
          FROM ATTENDANCE
         WHERE EMP_ID = p_emp_id AND STATUS = 'PRESENT'
           AND EXTRACT(MONTH FROM ATT_DATE) = p_month
           AND EXTRACT(YEAR  FROM ATT_DATE) = p_year;

        SELECT COUNT(*) INTO p_absent
          FROM ATTENDANCE
         WHERE EMP_ID = p_emp_id AND STATUS = 'ABSENT'
           AND EXTRACT(MONTH FROM ATT_DATE) = p_month
           AND EXTRACT(YEAR  FROM ATT_DATE) = p_year;

        SELECT COUNT(*) INTO p_half
          FROM ATTENDANCE
         WHERE EMP_ID = p_emp_id AND STATUS = 'HALF_DAY'
           AND EXTRACT(MONTH FROM ATT_DATE) = p_month
           AND EXTRACT(YEAR  FROM ATT_DATE) = p_year;
    END PRC_CALCULATE_MONTHLY_ATTENDANCE;

    PROCEDURE PRC_APPROVE_LEAVE(p_leave_id IN NUMBER, p_approver_id IN NUMBER) IS
        v_emp_id    LEAVE_REQUEST.EMP_ID%TYPE;
        v_days      LEAVE_REQUEST.DAYS%TYPE;
        v_type      LEAVE_REQUEST.LEAVE_TYPE%TYPE;
        v_status    LEAVE_REQUEST.STATUS%TYPE;
        v_year      NUMBER;
        v_remaining NUMBER;
    BEGIN
        -- Lock the row so two approvers cannot race on the same request.
        SELECT EMP_ID, DAYS, LEAVE_TYPE, STATUS, EXTRACT(YEAR FROM START_DATE)
          INTO v_emp_id, v_days, v_type, v_status, v_year
          FROM LEAVE_REQUEST
         WHERE LEAVE_ID = p_leave_id
           FOR UPDATE;

        IF v_status <> 'PENDING' THEN
            RAISE_APPLICATION_ERROR(-20002, 'Leave request is not pending.');
        END IF;

        -- Unpaid leave does not draw down the paid balance.
        IF v_type <> 'UNPAID' THEN
            BEGIN
                SELECT REMAINING_DAYS INTO v_remaining
                  FROM LEAVE_BALANCE
                 WHERE EMP_ID = v_emp_id AND BAL_YEAR = v_year;
            EXCEPTION
                WHEN NO_DATA_FOUND THEN
                    v_remaining := 0;
            END;

            IF v_remaining < v_days THEN
                RAISE_APPLICATION_ERROR(-20001,
                    'Insufficient leave balance: ' || v_remaining
                    || ' day(s) remaining but ' || v_days || ' requested.');
            END IF;
        END IF;

        UPDATE LEAVE_REQUEST
           SET STATUS = 'APPROVED',
               APPROVED_BY = p_approver_id,
               DECIDED_ON = SYSTIMESTAMP
         WHERE LEAVE_ID = p_leave_id;
        -- Trigger TRG_UPDATE_LEAVE_BALANCE now decrements the balance.
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            RAISE_APPLICATION_ERROR(-20003, 'Leave request not found: ' || p_leave_id);
    END PRC_APPROVE_LEAVE;

END PKG_WORKSPHERE;
/

-- ------------------------------------------------- Trigger: maintain balance
-- When a request flips to APPROVED (and is not unpaid), draw down the balance.
CREATE OR REPLACE TRIGGER TRG_UPDATE_LEAVE_BALANCE
    AFTER UPDATE OF STATUS ON LEAVE_REQUEST
    FOR EACH ROW
    WHEN (NEW.STATUS = 'APPROVED' AND OLD.STATUS <> 'APPROVED' AND NEW.LEAVE_TYPE <> 'UNPAID')
BEGIN
    UPDATE LEAVE_BALANCE
       SET USED_DAYS      = USED_DAYS + :NEW.DAYS,
           REMAINING_DAYS = REMAINING_DAYS - :NEW.DAYS
     WHERE EMP_ID = :NEW.EMP_ID
       AND BAL_YEAR = EXTRACT(YEAR FROM :NEW.START_DATE);
END;
/

-- ------------------------------------------------- Trigger: seed balance
-- Give every new employee a fresh current-year leave allowance.
CREATE OR REPLACE TRIGGER TRG_INIT_LEAVE_BALANCE
    AFTER INSERT ON EMPLOYEE
    FOR EACH ROW
BEGIN
    INSERT INTO LEAVE_BALANCE (EMP_ID, BAL_YEAR, TOTAL_DAYS, USED_DAYS, REMAINING_DAYS)
    VALUES (:NEW.EMP_ID, EXTRACT(YEAR FROM SYSDATE), 24, 0, 24);
END;
/

-- ------------------------------------------------- Trigger: audit EMPLOYEE
-- Database-level audit trail for inserts/updates/deletes on sensitive HR data.
CREATE OR REPLACE TRIGGER TRG_AUDIT_EMPLOYEE
    AFTER INSERT OR UPDATE OR DELETE ON EMPLOYEE
    FOR EACH ROW
DECLARE
    v_action  VARCHAR2(20);
    v_id      VARCHAR2(60);
    v_details VARCHAR2(500);
BEGIN
    IF INSERTING THEN
        v_action := 'DB_INSERT';
        v_id := TO_CHAR(:NEW.EMP_ID);
        v_details := 'Employee created: ' || :NEW.EMAIL;
    ELSIF UPDATING THEN
        v_action := 'DB_UPDATE';
        v_id := TO_CHAR(:NEW.EMP_ID);
        v_details := 'Status ' || :OLD.STATUS || ' -> ' || :NEW.STATUS;
    ELSE
        v_action := 'DB_DELETE';
        v_id := TO_CHAR(:OLD.EMP_ID);
        v_details := 'Employee deleted: ' || :OLD.EMAIL;
    END IF;

    INSERT INTO AUDIT_LOG (USERNAME, ACTION, ENTITY, ENTITY_ID, DETAILS, IP_ADDRESS, CREATED_AT)
    VALUES ('DB-TRIGGER', v_action, 'EMPLOYEE', v_id, v_details, NULL, SYSTIMESTAMP);
END;
/

-- ------------------------------------------------- Trigger: audit LEAVE status
CREATE OR REPLACE TRIGGER TRG_AUDIT_LEAVE
    AFTER UPDATE ON LEAVE_REQUEST
    FOR EACH ROW
    WHEN (OLD.STATUS <> NEW.STATUS)
BEGIN
    INSERT INTO AUDIT_LOG (USERNAME, ACTION, ENTITY, ENTITY_ID, DETAILS, IP_ADDRESS, CREATED_AT)
    VALUES ('DB-TRIGGER', 'DB_LEAVE_' || :NEW.STATUS, 'LEAVE_REQUEST',
            TO_CHAR(:NEW.LEAVE_ID),
            'Status ' || :OLD.STATUS || ' -> ' || :NEW.STATUS, NULL, SYSTIMESTAMP);
END;
/
