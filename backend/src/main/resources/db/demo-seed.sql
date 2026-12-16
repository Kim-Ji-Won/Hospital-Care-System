-- 시연 데이터. 날짜는 넣는 날(CURDATE()) 기준이므로 영상을 찍는 날 다시 넣습니다.
-- 모든 테이블을 비우고 다시 채웁니다. 계정 비밀번호는 모두 demo1234 (BCrypt).
-- 오전 9시 45분 전에 넣으면 '오늘 이미 끝난' 표본(완료·노쇼·검사 시행)을 어제로 둡니다.
SET NAMES utf8mb4;
SET time_zone = '+09:00';
SET @done := IF(CURTIME() >= '09:45:00', 0, -1);
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE payment;
TRUNCATE TABLE admission;
TRUNCATE TABLE exam;
TRUNCATE TABLE prescription_item;
TRUNCATE TABLE prescription;
TRUNCATE TABLE diagnosis;
TRUNCATE TABLE encounter;
TRUNCATE TABLE reservation;
TRUNCATE TABLE day_off;
TRUNCATE TABLE schedule;
TRUNCATE TABLE staff;
TRUNCATE TABLE patient;
TRUNCATE TABLE room;
TRUNCATE TABLE exam_item;
TRUNCATE TABLE drug;
TRUNCATE TABLE disease;
TRUNCATE TABLE department;
SET FOREIGN_KEY_CHECKS = 1;

INSERT INTO department (department_code, name, location, phone) VALUES
  ('IM', '내과', '본관 2층', '02-555-0121'),
  ('GS', '외과', '본관 3층', '02-555-0131'),
  ('OS', '정형외과', '본관 3층', '02-555-0133'),
  ('PD', '소아청소년과', '별관 1층', NULL);

INSERT INTO disease (disease_code, name) VALUES
  ('J00', '급성 비인두염(감기)'),
  ('J20.9', '급성 기관지염'),
  ('K21.0', '역류성 식도염'),
  ('K29.7', '위염'),
  ('K35.8', '급성 충수염'),
  ('I10', '본태성 고혈압'),
  ('E11.9', '제2형 당뇨병'),
  ('R07.4', '상세불명의 흉통'),
  ('S93.4', '발목 염좌'),
  ('Z00.0', '일반 건강검진'),
  ('J18.9', '상세불명의 폐렴'),
  ('A09', '감염성 위장염');

INSERT INTO drug (drug_code, name, ingredient, form, unit, unit_price) VALUES
  ('D201', '타이레놀정 500mg', '아세트아미노펜', '정제', '정', 120),
  ('D305', '에소메프라졸정 20mg', '에소메프라졸', '정제', '정', 680),
  ('D412', '알마게이트현탁액', '알마게이트', '현탁액', '포', 310),
  ('D420', '암로디핀정 5mg', '암로디핀', '정제', '정', 210),
  ('D510', '코대원포르테시럽', '디히드로코데인', '시럽', 'mL', 15),
  ('D550', '세프트리악손주 1g', '세프트리악손', '주사제', '바이알', 4200),
  ('D551', '세프라딘캡슐 500mg', '세프라딘', '캡슐', '캡슐', 240);

INSERT INTO exam_item (exam_code, name, category, reference_range, unit, fee) VALUES
  ('L101', '일반혈액검사', '혈액', '4.0~10.0', '×10³/µL', 8000),
  ('L102', '공복 혈당', '혈액', '70~99', 'mg/dL', 5000),
  ('L103', 'CRP', '혈액', '0.0~0.5', 'mg/dL', 15500),
  ('R201', '흉부 X선', '영상', NULL, NULL, 15500),
  ('R202', '복부 CT', '영상', NULL, NULL, 60000),
  ('F301', '심전도', '기능', NULL, NULL, 12000);

INSERT INTO room (room_no, ward, bed_count, daily_fee) VALUES
  (501, '5층', 4, 60000),
  (502, '5층', 4, 60000),
  (503, '5층', 4, 60000),
  (504, '5층', 2, 90000);

INSERT INTO patient (patient_id, name, birth_date, gender, phone, address, blood_type, login_id, password_hash) VALUES
  (10234, '김서연', '1994-03-12', '여', '010-5550-4821', '서울 성북구 보문로', 'A형 (Rh+)', 'seoyeon01', '$2a$10$dy/MLHMkNyImJCkvHCEqh.uch9wq/JVDnNS9G/1qUbevtRdXB0rvW'),
  (10388, '정하늘', '1968-05-21', '남', '010-5550-2290', NULL, NULL, 'haneul68', '$2a$10$dy/MLHMkNyImJCkvHCEqh.uch9wq/JVDnNS9G/1qUbevtRdXB0rvW'),
  (9412, '김서현', '1968-11-02', '여', '010-5550-7735', NULL, 'O형 (Rh+)', 'seohyun', '$2a$10$dy/MLHMkNyImJCkvHCEqh.uch9wq/JVDnNS9G/1qUbevtRdXB0rvW'),
  (10412, '문가은', '1960-08-03', '여', '010-5550-3318', NULL, NULL, 'gaeun60', '$2a$10$dy/MLHMkNyImJCkvHCEqh.uch9wq/JVDnNS9G/1qUbevtRdXB0rvW'),
  (10521, '오세린', '1985-01-19', '여', '010-5550-6402', NULL, NULL, 'serin85', '$2a$10$dy/MLHMkNyImJCkvHCEqh.uch9wq/JVDnNS9G/1qUbevtRdXB0rvW'),
  (10633, '한지우', '1999-02-14', '남', '010-5550-0163', NULL, NULL, 'jiwoo99', '$2a$10$dy/MLHMkNyImJCkvHCEqh.uch9wq/JVDnNS9G/1qUbevtRdXB0rvW'),
  (8122, '이정민', '1981-04-17', '남', '010-5550-8122', '서울 동대문구 회기로', 'B형 (Rh+)', 'jungmin81', '$2a$10$dy/MLHMkNyImJCkvHCEqh.uch9wq/JVDnNS9G/1qUbevtRdXB0rvW'),
  (8311, '최다온', '1952-07-09', '여', '010-5550-8311', NULL, NULL, NULL, NULL),
  (8350, '박로운', '1990-12-01', '남', '010-5550-8350', NULL, NULL, NULL, NULL),
  (8401, '윤채원', '1979-02-11', '여', '010-5550-8401', NULL, NULL, NULL, NULL),
  (8402, '장민호', '1966-09-23', '남', '010-5550-8402', NULL, NULL, NULL, NULL),
  (8403, '서유진', '1988-05-30', '여', '010-5550-8403', NULL, NULL, NULL, NULL),
  (8404, '임도현', '1971-03-15', '남', '010-5550-8404', NULL, NULL, NULL, NULL),
  (8405, '조하린', '1958-10-07', '여', '010-5550-8405', NULL, NULL, NULL, NULL),
  (8406, '배준서', '1983-08-19', '남', '010-5550-8406', NULL, NULL, NULL, NULL);

INSERT INTO staff (staff_id, department_code, name, phone, job_type, position, login_id, password_hash) VALUES
  (12, 'IM', '박지훈', '010-5550-0112', '의사', '전문의', 'jhpark', '$2a$10$dy/MLHMkNyImJCkvHCEqh.uch9wq/JVDnNS9G/1qUbevtRdXB0rvW'),
  (15, 'IM', '이도윤', '010-5550-0115', '의사', '전문의', 'dylee', '$2a$10$dy/MLHMkNyImJCkvHCEqh.uch9wq/JVDnNS9G/1qUbevtRdXB0rvW'),
  (18, 'OS', '강민재', '010-5550-0118', '의사', '전문의', 'mjkang', '$2a$10$dy/MLHMkNyImJCkvHCEqh.uch9wq/JVDnNS9G/1qUbevtRdXB0rvW'),
  (21, 'IM', '최유나', '010-5550-0121', '간호사', NULL, 'ynchoi', '$2a$10$dy/MLHMkNyImJCkvHCEqh.uch9wq/JVDnNS9G/1qUbevtRdXB0rvW'),
  (30, NULL, '이수민', '010-5550-0130', '원무', NULL, 'smlee', '$2a$10$dy/MLHMkNyImJCkvHCEqh.uch9wq/JVDnNS9G/1qUbevtRdXB0rvW');

INSERT INTO schedule (schedule_id, doctor_id, day_of_week, start_time, end_time, slot_minutes) VALUES
  (10, 12, '월', '09:00:00', '12:00:00', 30),
  (11, 12, '화', '09:00:00', '12:00:00', 30),
  (12, 12, '수', '09:00:00', '12:00:00', 30),
  (13, 12, '목', '09:00:00', '12:00:00', 30),
  (14, 12, '금', '09:00:00', '12:00:00', 30),
  (15, 12, '토', '09:00:00', '12:00:00', 30),
  (16, 12, '일', '09:00:00', '12:00:00', 30),
  (17, 12, '월', '14:00:00', '17:00:00', 30),
  (18, 12, '화', '14:00:00', '17:00:00', 30),
  (19, 12, '수', '14:00:00', '17:00:00', 30),
  (20, 12, '목', '14:00:00', '17:00:00', 30),
  (21, 12, '금', '14:00:00', '17:00:00', 30),
  (22, 12, '토', '14:00:00', '17:00:00', 30),
  (23, 12, '일', '14:00:00', '17:00:00', 30),
  (24, 15, '월', '09:00:00', '12:00:00', 30),
  (25, 15, '화', '09:00:00', '12:00:00', 30),
  (26, 15, '수', '09:00:00', '12:00:00', 30),
  (27, 15, '목', '09:00:00', '12:00:00', 30),
  (28, 15, '금', '09:00:00', '12:00:00', 30),
  (29, 15, '토', '09:00:00', '12:00:00', 30),
  (30, 15, '일', '09:00:00', '12:00:00', 30),
  (31, 15, '월', '14:00:00', '17:00:00', 30),
  (32, 15, '화', '14:00:00', '17:00:00', 30),
  (33, 15, '수', '14:00:00', '17:00:00', 30),
  (34, 15, '목', '14:00:00', '17:00:00', 30),
  (35, 15, '금', '14:00:00', '17:00:00', 30),
  (36, 15, '토', '14:00:00', '17:00:00', 30),
  (37, 15, '일', '14:00:00', '17:00:00', 30),
  (38, 18, '월', '09:00:00', '12:00:00', 30),
  (39, 18, '화', '09:00:00', '12:00:00', 30),
  (40, 18, '수', '09:00:00', '12:00:00', 30),
  (41, 18, '목', '09:00:00', '12:00:00', 30),
  (42, 18, '금', '09:00:00', '12:00:00', 30),
  (43, 18, '토', '09:00:00', '12:00:00', 30),
  (44, 18, '일', '09:00:00', '12:00:00', 30);

INSERT INTO day_off (day_off_id, schedule_id, off_date, reason) VALUES
  (81, (SELECT schedule_id FROM schedule WHERE doctor_id = 12 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL 5 DAY), '일', '월', '화', '수', '목', '금', '토')), CURDATE() + INTERVAL 5 DAY, '학회'),
  (82, (SELECT schedule_id FROM schedule WHERE doctor_id = 12 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL 9 DAY), '일', '월', '화', '수', '목', '금', '토')), CURDATE() + INTERVAL 9 DAY, '개인 사정'),
  (83, (SELECT schedule_id FROM schedule WHERE doctor_id = 12 AND start_time = '14:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL 9 DAY), '일', '월', '화', '수', '목', '금', '토')), CURDATE() + INTERVAL 9 DAY, '개인 사정');

INSERT INTO reservation (reservation_id, patient_id, schedule_id, appointment_at, status, created_at, symptom_note) VALUES
  (1195, 10388, (SELECT schedule_id FROM schedule WHERE doctor_id = 12 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL (0 + @done) DAY), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE() + INTERVAL (0 + @done) DAY, '09:00:00'), '완료', TIMESTAMP(CURDATE() + INTERVAL -3 DAY, '18:20:00'), NULL),
  (1196, 10521, (SELECT schedule_id FROM schedule WHERE doctor_id = 12 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL (0 + @done) DAY), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE() + INTERVAL (0 + @done) DAY, '09:30:00'), '노쇼', TIMESTAMP(CURDATE() + INTERVAL -2 DAY, '11:02:00'), '두통, 어지러움'),
  (1201, 10234, (SELECT schedule_id FROM schedule WHERE doctor_id = 12 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE()), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE(), '10:00:00'), '예약', TIMESTAMP(CURDATE() + INTERVAL -2 DAY, '21:14:05'), '식후 속쓰림이 일주일째'),
  (1202, 10633, (SELECT schedule_id FROM schedule WHERE doctor_id = 12 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE()), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE(), '10:30:00'), '예약', TIMESTAMP(CURDATE() + INTERVAL -1 DAY, '08:40:00'), '기침 3일'),
  (1203, 10412, (SELECT schedule_id FROM schedule WHERE doctor_id = 12 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE()), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE(), '11:00:00'), '예약', TIMESTAMP(CURDATE() + INTERVAL -1 DAY, '13:10:00'), '혈압약 재처방'),
  (1240, 10234, (SELECT schedule_id FROM schedule WHERE doctor_id = 15 AND start_time = '14:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL 12 DAY), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE() + INTERVAL 12 DAY, '14:00:00'), '예약', TIMESTAMP(CURDATE() + INTERVAL -1 DAY, '20:00:00'), '혈압 재진'),
  (1102, 10234, (SELECT schedule_id FROM schedule WHERE doctor_id = 12 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL -14 DAY), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE() + INTERVAL -14 DAY, '09:30:00'), '완료', TIMESTAMP(CURDATE() + INTERVAL -18 DAY, '10:00:00'), '속쓰림'),
  (1060, 10234, (SELECT schedule_id FROM schedule WHERE doctor_id = 18 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL -40 DAY), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE() + INTERVAL -40 DAY, '11:00:00'), '취소', TIMESTAMP(CURDATE() + INTERVAL -45 DAY, '09:00:00'), '발목 통증'),
  (1011, 10234, (SELECT schedule_id FROM schedule WHERE doctor_id = 12 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL -57 DAY), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE() + INTERVAL -57 DAY, '11:00:00'), '노쇼', TIMESTAMP(CURDATE() + INTERVAL -60 DAY, '09:00:00'), NULL),
  (990, 10234, (SELECT schedule_id FROM schedule WHERE doctor_id = 15 AND start_time = '14:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL -400 DAY), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE() + INTERVAL -400 DAY, '15:00:00'), '취소', TIMESTAMP(CURDATE() + INTERVAL -405 DAY, '19:30:00'), '건강검진 상담'),
  (1088, 10388, (SELECT schedule_id FROM schedule WHERE doctor_id = 12 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL -20 DAY), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE() + INTERVAL -20 DAY, '10:00:00'), '완료', TIMESTAMP(CURDATE() + INTERVAL -25 DAY, '09:00:00'), '정기 검진'),
  (2001, 8122, (SELECT schedule_id FROM schedule WHERE doctor_id = 12 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL -6 DAY), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE() + INTERVAL -6 DAY, '09:30:00'), '완료', TIMESTAMP(CURDATE() + INTERVAL -8 DAY, '20:00:00'), '오른쪽 아랫배 통증'),
  (2002, 8311, (SELECT schedule_id FROM schedule WHERE doctor_id = 15 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL -21 DAY), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE() + INTERVAL -21 DAY, '10:00:00'), '완료', TIMESTAMP(CURDATE() + INTERVAL -23 DAY, '20:00:00'), NULL),
  (2003, 8350, (SELECT schedule_id FROM schedule WHERE doctor_id = 12 AND start_time = '14:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL -3 DAY), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE() + INTERVAL -3 DAY, '14:00:00'), '완료', TIMESTAMP(CURDATE() + INTERVAL -5 DAY, '20:00:00'), NULL),
  (2004, 8401, (SELECT schedule_id FROM schedule WHERE doctor_id = 12 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL -4 DAY), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE() + INTERVAL -4 DAY, '11:00:00'), '완료', TIMESTAMP(CURDATE() + INTERVAL -6 DAY, '20:00:00'), NULL),
  (2005, 8402, (SELECT schedule_id FROM schedule WHERE doctor_id = 15 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL -8 DAY), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE() + INTERVAL -8 DAY, '11:00:00'), '완료', TIMESTAMP(CURDATE() + INTERVAL -10 DAY, '20:00:00'), NULL),
  (2006, 8403, (SELECT schedule_id FROM schedule WHERE doctor_id = 12 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL -2 DAY), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE() + INTERVAL -2 DAY, '11:00:00'), '완료', TIMESTAMP(CURDATE() + INTERVAL -4 DAY, '20:00:00'), NULL),
  (2007, 8404, (SELECT schedule_id FROM schedule WHERE doctor_id = 15 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL -5 DAY), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE() + INTERVAL -5 DAY, '11:00:00'), '완료', TIMESTAMP(CURDATE() + INTERVAL -7 DAY, '20:00:00'), NULL),
  (2008, 8405, (SELECT schedule_id FROM schedule WHERE doctor_id = 12 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL -9 DAY), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE() + INTERVAL -9 DAY, '11:00:00'), '완료', TIMESTAMP(CURDATE() + INTERVAL -11 DAY, '20:00:00'), NULL),
  (2009, 8406, (SELECT schedule_id FROM schedule WHERE doctor_id = 15 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL -12 DAY), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE() + INTERVAL -12 DAY, '11:00:00'), '완료', TIMESTAMP(CURDATE() + INTERVAL -14 DAY, '20:00:00'), NULL),
  (2010, 9412, (SELECT schedule_id FROM schedule WHERE doctor_id = 12 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL -1 DAY), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE() + INTERVAL -1 DAY, '10:30:00'), '완료', TIMESTAMP(CURDATE() + INTERVAL -3 DAY, '20:00:00'), '고열, 기침 5일'),
  (2011, 10234, (SELECT schedule_id FROM schedule WHERE doctor_id = 12 AND start_time = '09:00:00' AND day_of_week = ELT(DAYOFWEEK(CURDATE() + INTERVAL -420 DAY), '일', '월', '화', '수', '목', '금', '토')), TIMESTAMP(CURDATE() + INTERVAL -420 DAY, '10:00:00'), '완료', TIMESTAMP(CURDATE() + INTERVAL -422 DAY, '20:00:00'), '구토, 설사');

-- 외래 진료(결정 진료 포함) → 입원 → 회진 순서로 넣어 모든 INSERT에서 외래 키 검사를 유지합니다.
INSERT INTO encounter (encounter_id, patient_id, doctor_id, reservation_id, admission_id, encounter_at, encounter_type, symptom, finding) VALUES
  (5521, 10234, 12, 1102, NULL, TIMESTAMP(CURDATE() + INTERVAL -14 DAY, '09:35:00'), '외래', '속쓰림', '위 점막 자극 소견. 2주 복약 후 경과 관찰.'),
  (5528, 10388, 12, 1195, NULL, TIMESTAMP(CURDATE() + INTERVAL (0 + @done) DAY, '09:12:00'), '외래', NULL, '흉부 불편감. 검사 후 재평가.'),
  (5490, 10388, 12, 1088, NULL, TIMESTAMP(CURDATE() + INTERVAL -20 DAY, '10:05:00'), '외래', '정기 검진', '특이 소견 없음'),
  (5600, 8122, 12, 2001, NULL, TIMESTAMP(CURDATE() + INTERVAL -6 DAY, '09:40:00'), '외래', '오른쪽 아랫배 통증', '우하복부 압통, 반발통. 충수염 의심, 수술 후 입원 관찰.'),
  (5604, 8311, 15, 2002, NULL, TIMESTAMP(CURDATE() + INTERVAL -21 DAY, '10:10:00'), '외래', NULL, '혈당 조절 불량, 발 궤양 동반. 입원 치료.'),
  (5606, 8350, 12, 2003, NULL, TIMESTAMP(CURDATE() + INTERVAL -3 DAY, '14:20:00'), '외래', NULL, '탈수 동반 급성 장염. 수액 치료 위해 입원.'),
  (5608, 8401, 12, 2004, NULL, TIMESTAMP(CURDATE() + INTERVAL -4 DAY, '11:10:00'), '외래', NULL, '폐렴 의심. 정맥 항생제 치료 위해 입원.'),
  (5609, 8402, 15, 2005, NULL, TIMESTAMP(CURDATE() + INTERVAL -8 DAY, '11:10:00'), '외래', NULL, '폐렴 의심. 정맥 항생제 치료 위해 입원.'),
  (5610, 8403, 12, 2006, NULL, TIMESTAMP(CURDATE() + INTERVAL -2 DAY, '11:10:00'), '외래', NULL, '폐렴 의심. 정맥 항생제 치료 위해 입원.'),
  (5611, 8404, 15, 2007, NULL, TIMESTAMP(CURDATE() + INTERVAL -5 DAY, '11:10:00'), '외래', NULL, '폐렴 의심. 정맥 항생제 치료 위해 입원.'),
  (5612, 8405, 12, 2008, NULL, TIMESTAMP(CURDATE() + INTERVAL -9 DAY, '11:10:00'), '외래', NULL, '폐렴 의심. 정맥 항생제 치료 위해 입원.'),
  (5613, 8406, 15, 2009, NULL, TIMESTAMP(CURDATE() + INTERVAL -12 DAY, '11:10:00'), '외래', NULL, '폐렴 의심. 정맥 항생제 치료 위해 입원.'),
  (5614, 9412, 12, 2010, NULL, TIMESTAMP(CURDATE() + INTERVAL -1 DAY, '10:40:00'), '외래', '고열, 기침 5일', '고열과 기침, 흉부 청진상 수포음. 폐렴 의심, 입원 치료 필요.'),
  (5615, 10234, 12, 2011, NULL, TIMESTAMP(CURDATE() + INTERVAL -420 DAY, '10:10:00'), '외래', '구토, 설사', '구토·설사로 탈수. 수액 치료 위해 입원.');

INSERT INTO admission (admission_id, decision_encounter_id, attending_id, room_no, admitted_at, expected_discharge_date, discharged_at, reason) VALUES
  (731, 5600, 12, 502, TIMESTAMP(CURDATE() + INTERVAL -6 DAY, '10:20:00'), CURDATE(), NULL, '급성 충수염 수술 후 관찰'),
  (720, 5604, 15, 501, TIMESTAMP(CURDATE() + INTERVAL -21 DAY, '11:00:00'), NULL, NULL, '당뇨 합병증 혈당 조절'),
  (735, 5606, 12, 501, TIMESTAMP(CURDATE() + INTERVAL -3 DAY, '15:00:00'), CURDATE(), NULL, '급성 장염 수액 치료'),
  (740, 5608, 12, 502, TIMESTAMP(CURDATE() + INTERVAL -4 DAY, '13:00:00'), CURDATE() + INTERVAL 2 DAY, NULL, '폐렴 정맥 항생제 치료'),
  (741, 5609, 15, 502, TIMESTAMP(CURDATE() + INTERVAL -8 DAY, '13:00:00'), CURDATE() + INTERVAL 1 DAY, NULL, '폐렴 정맥 항생제 치료'),
  (742, 5610, 12, 503, TIMESTAMP(CURDATE() + INTERVAL -2 DAY, '13:00:00'), CURDATE() + INTERVAL 6 DAY, NULL, '폐렴 정맥 항생제 치료'),
  (743, 5611, 15, 503, TIMESTAMP(CURDATE() + INTERVAL -5 DAY, '13:00:00'), CURDATE() + INTERVAL 4 DAY, NULL, '폐렴 정맥 항생제 치료'),
  (744, 5612, 12, 503, TIMESTAMP(CURDATE() + INTERVAL -9 DAY, '13:00:00'), CURDATE() + INTERVAL 1 DAY, NULL, '폐렴 정맥 항생제 치료'),
  (745, 5613, 15, 503, TIMESTAMP(CURDATE() + INTERVAL -12 DAY, '13:00:00'), CURDATE() + INTERVAL 1 DAY, NULL, '폐렴 정맥 항생제 치료'),
  (610, 5615, 12, 501, TIMESTAMP(CURDATE() + INTERVAL -420 DAY, '11:00:00'), CURDATE() + INTERVAL -416 DAY, TIMESTAMP(CURDATE() + INTERVAL -416 DAY, '10:00:00'), '급성 위장염 탈수 치료');

INSERT INTO encounter (encounter_id, patient_id, doctor_id, reservation_id, admission_id, encounter_at, encounter_type, symptom, finding) VALUES
  (5601, 8122, 12, NULL, 731, TIMESTAMP(CURDATE() + INTERVAL -3 DAY, '08:30:00'), '입원', NULL, '수술 부위 양호'),
  (5602, 8122, 15, NULL, 731, TIMESTAMP(CURDATE() + INTERVAL -2 DAY, '08:45:00'), '입원', '미열', '미열 37.6, 경과 관찰'),
  (5603, 8122, 12, NULL, 731, TIMESTAMP(CURDATE() + INTERVAL -1 DAY, '08:30:00'), '입원', NULL, '배액량 감소, 식이 시작'),
  (5605, 8311, 15, NULL, 720, TIMESTAMP(CURDATE() + INTERVAL -1 DAY, '09:00:00'), '입원', NULL, '공복 혈당 142. 인슐린 용량 유지.'),
  (5607, 8350, 12, NULL, 735, TIMESTAMP(CURDATE() + INTERVAL -1 DAY, '08:50:00'), '입원', NULL, '설사 멈춤, 경구 섭취 양호'),
  (5616, 10234, 12, NULL, 610, TIMESTAMP(CURDATE() + INTERVAL -418 DAY, '08:40:00'), '입원', NULL, '탈수 교정됨, 미음 시작');

INSERT INTO diagnosis (encounter_id, disease_code, is_primary) VALUES
  (5521, 'K29.7', 'Y'),
  (5521, 'K21.0', 'N'),
  (5528, 'R07.4', 'Y'),
  (5490, 'Z00.0', 'Y'),
  (5600, 'K35.8', 'Y'),
  (5604, 'E11.9', 'Y'),
  (5606, 'A09', 'Y'),
  (5608, 'J18.9', 'Y'),
  (5609, 'J18.9', 'Y'),
  (5610, 'J18.9', 'Y'),
  (5611, 'J18.9', 'Y'),
  (5612, 'J18.9', 'Y'),
  (5613, 'J18.9', 'Y'),
  (5614, 'J18.9', 'Y'),
  (5615, 'A09', 'Y');

INSERT INTO prescription (prescription_id, encounter_id, prescribed_at, dispense_type) VALUES
  (7001, 5521, TIMESTAMP(CURDATE() + INTERVAL -14 DAY, '09:35:00'), '원외'),
  (7100, 5602, TIMESTAMP(CURDATE() + INTERVAL -2 DAY, '08:45:00'), '원내');

INSERT INTO prescription_item (prescription_id, drug_code, dose, times_per_day, duration_days, instruction) VALUES
  (7001, 'D305', 1, 1, 14, '아침 식전'),
  (7001, 'D412', 1, 3, 7, '식후 1시간'),
  (7100, 'D550', 1, 2, 3, '정맥 주사');

INSERT INTO exam (exam_id, encounter_id, exam_code, reader_id, requested_at, performed_at, status, result_value, result_flag, reading_note) VALUES
  (3290, 5521, 'L101', 12, TIMESTAMP(CURDATE() + INTERVAL -14 DAY, '09:35:00'), TIMESTAMP(CURDATE() + INTERVAL -13 DAY, '14:20:00'), '완료', 11.8, '이상', '경미한 백혈구 증가. 염증 반응 의심, 2주 뒤 재검 권장.'),
  (3291, 5521, 'L103', 12, TIMESTAMP(CURDATE() + INTERVAL -14 DAY, '09:35:00'), TIMESTAMP(CURDATE() + INTERVAL -13 DAY, '14:25:00'), '완료', 0.3, '정상', '정상 범위.'),
  (3295, 5521, 'R202', 15, TIMESTAMP(CURDATE() + INTERVAL -14 DAY, '09:35:00'), TIMESTAMP(CURDATE() + INTERVAL -12 DAY, '11:00:00'), '완료', NULL, '정상', '특이 소견 없음.'),
  (3301, 5528, 'L101', NULL, TIMESTAMP(CURDATE() + INTERVAL (0 + @done) DAY, '09:12:00'), NULL, '요청', NULL, NULL, NULL),
  (3302, 5528, 'F301', NULL, TIMESTAMP(CURDATE() + INTERVAL (0 + @done) DAY, '09:12:00'), TIMESTAMP(CURDATE() + INTERVAL (0 + @done) DAY, '09:40:00'), '시행', NULL, NULL, NULL),
  (3280, 5490, 'L102', 12, TIMESTAMP(CURDATE() + INTERVAL -20 DAY, '10:05:00'), TIMESTAMP(CURDATE() + INTERVAL -20 DAY, '10:40:00'), '완료', 92, '정상', '정상 범위.'),
  (3400, 5600, 'R201', 12, TIMESTAMP(CURDATE() + INTERVAL -6 DAY, '09:40:00'), TIMESTAMP(CURDATE() + INTERVAL -6 DAY, '10:05:00'), '완료', NULL, '정상', '특이 소견 없음.'),
  (3401, 5602, 'L101', 15, TIMESTAMP(CURDATE() + INTERVAL -2 DAY, '08:45:00'), TIMESTAMP(CURDATE() + INTERVAL -2 DAY, '09:30:00'), '완료', 10.6, '이상', '백혈구 경미한 증가. 항생제 유지.'),
  (3402, 5603, 'F301', NULL, TIMESTAMP(CURDATE() + INTERVAL -1 DAY, '08:30:00'), NULL, '요청', NULL, NULL, NULL);

INSERT INTO payment (payment_id, encounter_id, amount, created_at, method, status, paid_at) VALUES
  (9077, 5521, 98500, TIMESTAMP(CURDATE() + INTERVAL -14 DAY, '10:42:00'), NULL, '미결제', NULL),
  (9101, 5528, 35000, TIMESTAMP(CURDATE() + INTERVAL (0 + @done) DAY, '09:20:00'), NULL, '미결제', NULL),
  (9050, 5490, 20000, TIMESTAMP(CURDATE() + INTERVAL -20 DAY, '10:30:00'), '카드', '완료', TIMESTAMP(CURDATE() + INTERVAL -20 DAY, '10:51:00')),
  (8800, 5615, 255000, TIMESTAMP(CURDATE() + INTERVAL -416 DAY, '10:00:00'), '카드', '완료', TIMESTAMP(CURDATE() + INTERVAL -416 DAY, '10:30:00'));
