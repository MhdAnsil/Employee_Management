-- ============================================================================
-- V3 - Seed data. ALL VALUES ARE HYPOTHETICAL (invented names/emails/phones for
-- a fictional company). Nothing here refers to a real person or organisation.
--
-- Login accounts (admin/manager/employee) are created at startup by
-- DataInitializer so their passwords are properly BCrypt-hashed; the emails
-- below for adrian.halim / bella.nguyen / james.smith must match that class.
--
-- Leave-balance rows are created automatically by TRG_INIT_LEAVE_BALANCE when
-- each employee is inserted, so we do NOT insert them here.
-- ============================================================================

-- ------------------------------------------------------------- Departments
INSERT INTO DEPARTMENT (NAME, LOCATION) VALUES ('Engineering', 'Infopark Kochi');
INSERT INTO DEPARTMENT (NAME, LOCATION) VALUES ('Development', 'Infopark Kochi');
INSERT INTO DEPARTMENT (NAME, LOCATION) VALUES ('Marketing', 'Infopark Kochi');
INSERT INTO DEPARTMENT (NAME, LOCATION) VALUES ('Design', 'Infopark Kochi');
INSERT INTO DEPARTMENT (NAME, LOCATION) VALUES ('Product', 'Infopark Kochi');
INSERT INTO DEPARTMENT (NAME, LOCATION) VALUES ('Analytics', 'Infopark Kochi');
INSERT INTO DEPARTMENT (NAME, LOCATION) VALUES ('Human Resources', 'Infopark Kochi');

-- --------------------------------------------------------------- Employees
-- Accounts are linked to the first three by email (see DataInitializer).
INSERT INTO EMPLOYEE (FIRST_NAME, LAST_NAME, EMAIL, PHONE, DESIGNATION, DATE_OF_JOINING, STATUS, DEPT_ID)
VALUES ('Adrian', 'Halim', 'adrian.halim@worksphere.local', '+91 90000 00001', 'HR Administrator',
        DATE '2021-01-15', 'ACTIVE', (SELECT DEPT_ID FROM DEPARTMENT WHERE NAME = 'Human Resources'));

INSERT INTO EMPLOYEE (FIRST_NAME, LAST_NAME, EMAIL, PHONE, DESIGNATION, DATE_OF_JOINING, STATUS, DEPT_ID)
VALUES ('Bella', 'Nguyen', 'bella.nguyen@worksphere.local', '+91 90000 00002', 'Project Manager',
        DATE '2021-03-15', 'ACTIVE', (SELECT DEPT_ID FROM DEPARTMENT WHERE NAME = 'Marketing'));

INSERT INTO EMPLOYEE (FIRST_NAME, LAST_NAME, EMAIL, PHONE, DESIGNATION, DATE_OF_JOINING, STATUS, DEPT_ID)
VALUES ('James', 'Smith', 'james.smith@worksphere.local', '+91 90000 00003', 'Frontend Developer',
        DATE '2023-09-15', 'ACTIVE', (SELECT DEPT_ID FROM DEPARTMENT WHERE NAME = 'Development'));

INSERT INTO EMPLOYEE (FIRST_NAME, LAST_NAME, EMAIL, PHONE, DESIGNATION, DATE_OF_JOINING, STATUS, DEPT_ID)
VALUES ('Kylie', 'Jenkins', 'kylie.jenkins@worksphere.local', '+91 90000 00004', 'Senior Engineer',
        DATE '2022-02-01', 'ACTIVE', (SELECT DEPT_ID FROM DEPARTMENT WHERE NAME = 'Engineering'));

INSERT INTO EMPLOYEE (FIRST_NAME, LAST_NAME, EMAIL, PHONE, DESIGNATION, DATE_OF_JOINING, STATUS, DEPT_ID)
VALUES ('Carlos', 'Rivera', 'carlos.rivera@worksphere.local', '+91 90000 00005', 'UI/UX Designer',
        DATE '2023-09-10', 'INACTIVE', (SELECT DEPT_ID FROM DEPARTMENT WHERE NAME = 'Design'));

INSERT INTO EMPLOYEE (FIRST_NAME, LAST_NAME, EMAIL, PHONE, DESIGNATION, DATE_OF_JOINING, STATUS, DEPT_ID)
VALUES ('Maria', 'Gomez', 'maria.gomez@worksphere.local', '+91 90000 00006', 'Product Manager',
        DATE '2026-10-12', 'ACTIVE', (SELECT DEPT_ID FROM DEPARTMENT WHERE NAME = 'Product'));

INSERT INTO EMPLOYEE (FIRST_NAME, LAST_NAME, EMAIL, PHONE, DESIGNATION, DATE_OF_JOINING, STATUS, DEPT_ID)
VALUES ('Linda', 'Johnson', 'linda.johnson@worksphere.local', '+91 90000 00007', 'Backend Developer',
        DATE '2026-11-14', 'ACTIVE', (SELECT DEPT_ID FROM DEPARTMENT WHERE NAME = 'Development'));

INSERT INTO EMPLOYEE (FIRST_NAME, LAST_NAME, EMAIL, PHONE, DESIGNATION, DATE_OF_JOINING, STATUS, DEPT_ID)
VALUES ('Robert', 'Brown', 'robert.brown@worksphere.local', '+91 90000 00008', 'Data Analyst',
        DATE '2026-11-11', 'ACTIVE', (SELECT DEPT_ID FROM DEPARTMENT WHERE NAME = 'Analytics'));

INSERT INTO EMPLOYEE (FIRST_NAME, LAST_NAME, EMAIL, PHONE, DESIGNATION, DATE_OF_JOINING, STATUS, DEPT_ID)
VALUES ('Emily', 'Davis', 'emily.davis@worksphere.local', '+91 90000 00009', 'Marketing Specialist',
        DATE '2026-10-13', 'ACTIVE', (SELECT DEPT_ID FROM DEPARTMENT WHERE NAME = 'Marketing'));

INSERT INTO EMPLOYEE (FIRST_NAME, LAST_NAME, EMAIL, PHONE, DESIGNATION, DATE_OF_JOINING, STATUS, DEPT_ID)
VALUES ('Michael', 'Wilson', 'michael.wilson@worksphere.local', '+91 90000 00010', 'Software Engineer',
        DATE '2026-09-16', 'INACTIVE', (SELECT DEPT_ID FROM DEPARTMENT WHERE NAME = 'Development'));

INSERT INTO EMPLOYEE (FIRST_NAME, LAST_NAME, EMAIL, PHONE, DESIGNATION, DATE_OF_JOINING, STATUS, DEPT_ID)
VALUES ('Sarah', 'Taylor', 'sarah.taylor@worksphere.local', '+91 90000 00011', 'Content Writer',
        DATE '2026-09-17', 'ACTIVE', (SELECT DEPT_ID FROM DEPARTMENT WHERE NAME = 'Marketing'));

INSERT INTO EMPLOYEE (FIRST_NAME, LAST_NAME, EMAIL, PHONE, DESIGNATION, DATE_OF_JOINING, STATUS, DEPT_ID)
VALUES ('Aisha', 'Rahman', 'aisha.rahman@worksphere.local', '+91 90000 00012', 'QA Engineer',
        DATE '2022-07-05', 'ACTIVE', (SELECT DEPT_ID FROM DEPARTMENT WHERE NAME = 'Engineering'));

-- ----------------------------------------------- Attendance for today (demo)
-- CHECK_IN/CHECK_OUT left NULL to keep the seed simple.
INSERT INTO ATTENDANCE (EMP_ID, ATT_DATE, STATUS, CHECK_IN, CHECK_OUT)
VALUES ((SELECT EMP_ID FROM EMPLOYEE WHERE EMAIL = 'james.smith@worksphere.local'),
        TRUNC(SYSDATE), 'PRESENT', NULL, NULL);
INSERT INTO ATTENDANCE (EMP_ID, ATT_DATE, STATUS, CHECK_IN, CHECK_OUT)
VALUES ((SELECT EMP_ID FROM EMPLOYEE WHERE EMAIL = 'kylie.jenkins@worksphere.local'),
        TRUNC(SYSDATE), 'PRESENT', NULL, NULL);
INSERT INTO ATTENDANCE (EMP_ID, ATT_DATE, STATUS, CHECK_IN, CHECK_OUT)
VALUES ((SELECT EMP_ID FROM EMPLOYEE WHERE EMAIL = 'emily.davis@worksphere.local'),
        TRUNC(SYSDATE), 'PRESENT', NULL, NULL);
INSERT INTO ATTENDANCE (EMP_ID, ATT_DATE, STATUS, CHECK_IN, CHECK_OUT)
VALUES ((SELECT EMP_ID FROM EMPLOYEE WHERE EMAIL = 'linda.johnson@worksphere.local'),
        TRUNC(SYSDATE), 'ABSENT', NULL, NULL);

-- ------------------------------------------- Pending leave requests (demo)
INSERT INTO LEAVE_REQUEST (EMP_ID, LEAVE_TYPE, START_DATE, END_DATE, DAYS, REASON, STATUS, APPLIED_ON, APPROVED_BY, DECIDED_ON)
VALUES ((SELECT EMP_ID FROM EMPLOYEE WHERE EMAIL = 'emily.davis@worksphere.local'),
        'CASUAL', DATE '2026-12-22', DATE '2026-12-23', 2, 'Family function',
        'PENDING', SYSTIMESTAMP, NULL, NULL);

INSERT INTO LEAVE_REQUEST (EMP_ID, LEAVE_TYPE, START_DATE, END_DATE, DAYS, REASON, STATUS, APPLIED_ON, APPROVED_BY, DECIDED_ON)
VALUES ((SELECT EMP_ID FROM EMPLOYEE WHERE EMAIL = 'james.smith@worksphere.local'),
        'SICK', DATE '2026-12-18', DATE '2026-12-18', 1, 'Medical appointment',
        'PENDING', SYSTIMESTAMP, NULL, NULL);
