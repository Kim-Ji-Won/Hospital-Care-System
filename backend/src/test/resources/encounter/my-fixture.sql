INSERT INTO patient VALUES (1, '김서연', '1994-03-12', '여'), (2, '이민호', '1980-01-01', '남');
INSERT INTO department VALUES ('IM', '내과');
INSERT INTO staff VALUES (12, 'IM', '박지훈', '의사');
INSERT INTO disease VALUES ('K29.7', '위염'), ('K21.0', '역류성 식도염'), ('A00', '콜레라');
INSERT INTO drug VALUES ('D305', '에소메프라졸정 20mg', NULL, '정제', '정', 300), ('D550', '세프트리악손주 1g', NULL, '주사제', '바이알', 4200);
INSERT INTO exam_item VALUES ('L101', '일반혈액검사', '혈액', '4.0~10.0', NULL, 8000), ('R201', '흉부 X선', '영상', NULL, NULL, 15500);
-- 환자 1: 10 일반 외래(결제 있음), 11 입원 결정 외래(입원 731), 12 회진, 13 결제 취소 후 재청구된 외래
-- 환자 2: 20 외래
INSERT INTO encounter VALUES
  (10, 1, 12, 1201, NULL, '2026-10-28 09:35:00', '외래', '식후 속쓰림', '위 점막 자극 소견.'),
  (11, 1, 12, 1202, NULL, '2026-11-10 09:00:00', '외래', NULL, '입원 필요.'),
  (12, 1, 12, NULL, 731, '2026-11-11 08:40:00', '입원', '통증 감소', '발열 없음.'),
  (13, 1, 12, 1203, NULL, '2026-09-01 10:00:00', '외래', NULL, '특이 소견 없음'),
  (20, 2, 12, 1301, NULL, '2026-11-11 10:00:00', '외래', NULL, '남의 기록');
INSERT INTO diagnosis VALUES (10, 'K21.0', 'N'), (10, 'K29.7', 'Y'), (10, 'A00', 'N'), (11, 'K29.7', 'Y'), (20, 'K29.7', 'Y');
INSERT INTO prescription VALUES (7001, 10, '2026-10-28 09:35:00', '원외'), (7002, 12, '2026-11-11 08:40:00', '원내');
INSERT INTO prescription_item VALUES (7001, 'D305', 1.00, 1, 14, '아침 식전'), (7002, 'D550', 1.50, 2, 3, '정맥 주사');
INSERT INTO exam (exam_id, encounter_id, exam_code, reader_id, requested_at, performed_at, status, result_value, result_flag, reading_note) VALUES
  (3301, 10, 'L101', 12, '2026-10-28 09:35:00', '2026-10-28 10:00:00', '완료', 6.20, '정상', '정상'),
  (3302, 10, 'R201', NULL, '2026-10-28 09:36:00', NULL, '요청', NULL, NULL, NULL),
  (3303, 12, 'L101', NULL, '2026-11-11 08:40:00', '2026-11-11 09:00:00', '시행', NULL, NULL, NULL);
INSERT INTO admission VALUES (731, 11, 502, '2026-11-10 10:00:00', NULL);
INSERT INTO payment (payment_id, encounter_id, status) VALUES (1, 10, '미결제'), (2, 13, '취소'), (3, 13, '미결제'), (4, 20, '미결제');
