-- 테스트 기준 시각: 2026-11-27(금) 10:00 KST (TestClock)
DELETE FROM admission;
DELETE FROM diagnosis;
DELETE FROM encounter;
DELETE FROM reservation;
DELETE FROM day_off;
DELETE FROM schedule;
DELETE FROM staff;
DELETE FROM patient;
DELETE FROM department;
DELETE FROM disease;
DELETE FROM room;
ALTER TABLE patient ALTER COLUMN patient_id RESTART WITH 100;
ALTER TABLE reservation ALTER COLUMN reservation_id RESTART WITH 100;

INSERT INTO department (department_code, name, location, phone) VALUES
    ('IM', '내과', '본관 2층', '02-555-0121'), ('GS', '외과', '본관 3층', NULL), ('PD', '소아청소년과', NULL, NULL);
-- 비밀번호는 테스트가 BCrypt로 덮어쓴다
INSERT INTO patient (patient_id, name, birth_date, gender, phone, address, blood_type, login_id, password_hash) VALUES
    (1, '김서연', '1994-03-12', '여', '010-5550-4821', '서울 성북구 보문로', 'A형 (Rh+)', 'seoyeon01', 'x'),
    (2, '한지우', '1999-02-14', '남', '010-5550-0163', NULL, NULL, 'jiwoo99', 'x');
INSERT INTO staff (staff_id, department_code, name, phone, job_type, position, login_id, password_hash) VALUES
    (11, 'IM', '박지훈', '010-1', '의사', '전문의', 'jhpark', 'x'),
    (12, 'IM', '최민아', '010-2', '의사', NULL, 'machoi', 'x'),
    (13, 'IM', '정하늘', '010-3', '간호사', NULL, 'nurse1', 'x'),
    (21, 'GS', '오세훈', '010-4', '의사', NULL, 'gsoh', 'x'),
    (30, NULL, '이수민', '010-5', '원무', NULL, 'smlee', 'x');
-- 금요일 오전: 11번·12번 두 의사가 같은 시간표. 11번은 12-04 휴진
INSERT INTO schedule (schedule_id, doctor_id, day_of_week, start_time, end_time, slot_minutes) VALUES
    (1, 11, '금', '09:00:00', '11:00:00', 30),
    (2, 12, '금', '10:00:00', '11:30:00', 30),
    (3, 21, '월', '14:00:00', '15:00:00', 60);
INSERT INTO day_off (day_off_id, schedule_id, off_date, reason) VALUES (1, 1, '2026-12-04', '학회');
INSERT INTO reservation (reservation_id, patient_id, schedule_id, appointment_at, status, created_at, symptom_note) VALUES
    (1, 1, 1, '2026-11-20 09:00:00', '완료', '2026-11-10 08:00:00', '속쓰림'),
    (2, 1, 2, '2026-12-04 10:00:00', '예약', '2026-11-25 08:00:00', NULL),
    (3, 1, 1, '2026-11-28 09:00:00', '취소', '2026-11-25 09:00:00', NULL),
    (4, 2, 1, '2026-11-27 09:30:00', '예약', '2026-11-26 09:00:00', '두통'),
    (5, 2, 2, '2026-11-27 10:30:00', '예약', '2026-11-26 09:00:00', NULL),
    (6, 1, 1, '2026-11-27 10:30:00', '취소', '2026-11-26 09:00:00', NULL);
INSERT INTO disease (disease_code, name) VALUES ('K29', '위염'), ('R51', '두통');
INSERT INTO encounter (encounter_id, patient_id, doctor_id, reservation_id, encounter_at, encounter_type) VALUES
    (101, 1, 11, 1, '2026-11-20 09:10:00', '외래');
INSERT INTO diagnosis (encounter_id, disease_code, is_primary) VALUES (101, 'R51', 'N'), (101, 'K29', 'Y');
INSERT INTO room (room_no, ward, bed_count, daily_fee) VALUES (502, '5층', 2, 60000);
INSERT INTO admission (admission_id, decision_encounter_id, attending_id, room_no, admitted_at, reason) VALUES
    (1, 101, 11, 502, '2026-11-20 12:00:00', '경과 관찰');
