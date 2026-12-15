ALTER TABLE encounter ALTER COLUMN encounter_id RESTART WITH 100;
INSERT INTO disease VALUES ('K29.7', '위염'), ('K21.0', '역류성 식도염');
INSERT INTO drug VALUES ('D305', '에소메프라졸정 20mg', '에소메프라졸', '정제', '정', 300),
                        ('D550', '세프트리악손주 1g', '세프트리악손', '주사제', '바이알', 4200);
INSERT INTO exam_item VALUES ('L101', '일반혈액검사', '혈액', '4.0~10.0', '×10³/µL', 8000);
-- 환자 1: 예약 1201(예약), 1202(완료) / 환자 2: 예약 1301, 입원 중(입원 731) / 환자 3: 퇴원(입원 732)
INSERT INTO reservation VALUES (1201, 1, '예약'), (1202, 1, '완료'), (1301, 2, '예약'), (1302, 3, '예약');
INSERT INTO encounter (encounter_id, patient_id, doctor_id, reservation_id, encounter_at, encounter_type, finding)
    VALUES (50, 2, 12, 9999, '2026-11-01 09:00:00', '외래', '입원 결정'),
           (51, 3, 12, 9998, '2026-10-01 09:00:00', '외래', '입원 결정');
INSERT INTO admission VALUES (731, 50, 502, '2026-11-01 10:00:00', NULL),
                             (732, 51, 503, '2026-10-01 10:00:00', '2026-10-05 10:00:00');
