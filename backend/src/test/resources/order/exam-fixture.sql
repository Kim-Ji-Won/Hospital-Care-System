INSERT INTO patient VALUES (1, '김서연', '1994-03-12', '여'), (2, '이민호', '1980-01-01', '남');
INSERT INTO staff VALUES (12, 'IM', '박지훈', '의사'), (13, 'IM', '이도윤', '의사'), (20, 'IM', '최간호', '간호사'),
                         (30, 'GS', '정외과', '의사'), (40, NULL, '원무직원', '원무');
INSERT INTO encounter (encounter_id, patient_id, doctor_id, reservation_id, encounter_at, encounter_type, finding) VALUES
  (100, 1, 12, 1, '2026-11-11 10:14:00', '외래', '소견'),
  (101, 2, 30, 2, '2026-11-11 11:00:00', '외래', '소견'),
  (102, 2, 12, 3, '2026-10-28 09:35:00', '외래', '소견');
INSERT INTO exam_item VALUES ('L101', '일반혈액검사', '혈액', '4.0~10.0', '×10³/µL', 8000),
                             ('R202', '복부 CT', '영상', NULL, NULL, 90000);
-- 1: 내과 요청, 2: 내과 시행(영상), 3: 외과 요청, 4: 환자1 완료, 5: 환자2 완료
INSERT INTO exam (exam_id, encounter_id, exam_code, reader_id, requested_at, performed_at, status, result_value, result_flag, reading_note) VALUES
  (1, 100, 'L101', NULL, '2026-11-11 10:18:00', NULL, '요청', NULL, NULL, NULL),
  (2, 100, 'R202', NULL, '2026-11-11 10:15:00', '2026-11-11 10:35:00', '시행', NULL, NULL, NULL),
  (3, 101, 'L101', NULL, '2026-11-11 11:01:00', NULL, '요청', NULL, NULL, NULL),
  (4, 100, 'L101', 13, '2026-11-11 10:14:00', '2026-11-11 10:20:00', '완료', 11.80, '이상', '경미한 백혈구 증가.'),
  (5, 102, 'L101', 12, '2026-10-28 09:40:00', '2026-10-29 14:20:00', '완료', 6.20, '정상', '정상 범위.');
