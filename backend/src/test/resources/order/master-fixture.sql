INSERT INTO disease VALUES ('K29.7', '위염'), ('K21.0', '역류성 식도염'), ('J18.9', '상세불명의 폐렴'), ('A1_0', '밑줄_코드');
INSERT INTO encounter (encounter_id, patient_id, doctor_id, reservation_id, encounter_at, encounter_type, finding)
    VALUES (1, 1, 12, 901, '2026-11-01 09:00:00', '외래', '소견'), (2, 1, 12, 902, '2026-11-02 09:00:00', '외래', '소견');
INSERT INTO diagnosis VALUES (1, 'K29.7', 'Y'), (2, 'K29.7', 'Y'), (2, 'K21.0', 'N');
INSERT INTO drug VALUES ('D550', '세프트리악손주 1g', '세프트리악손', '주사제', '바이알', 4200),
                        ('D551', '세프라딘캡슐 500mg', '세프라딘', '캡슐', '캡슐', 240),
                        ('D202', '타이레놀정 650mg', '아세트아미노펜', '정제', '정', 150);
INSERT INTO exam_item VALUES ('L101', '일반혈액검사', '혈액', '4.0~10.0', '×10³/µL', 8000),
                             ('R201', '흉부 X선', '영상', NULL, NULL, 15500),
                             ('F302', '폐기능 검사', '기능', NULL, NULL, 18000);
