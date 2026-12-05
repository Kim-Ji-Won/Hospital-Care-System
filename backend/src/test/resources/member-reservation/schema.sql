-- V1__init.sql을 H2(MySQL 모드)로 옮긴 회원·예약 테스트용 스키마. ENUM은 VARCHAR로,
-- 함수형 UNIQUE는 '취소'면 NULL이 되는 생성 컬럼으로 바꿨다. 제약 이름은 V1과 같다.
CREATE TABLE department (department_code VARCHAR(10) PRIMARY KEY, name VARCHAR(50) NOT NULL,
                         location VARCHAR(100), phone VARCHAR(20));
CREATE TABLE disease (disease_code VARCHAR(10) PRIMARY KEY, name VARCHAR(100) NOT NULL);
CREATE TABLE room (room_no INT PRIMARY KEY, ward VARCHAR(20) NOT NULL, bed_count INT NOT NULL, daily_fee INT NOT NULL);
CREATE TABLE patient (patient_id INT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(50) NOT NULL, birth_date DATE NOT NULL,
                      gender VARCHAR(1) NOT NULL, phone VARCHAR(20) NOT NULL, address VARCHAR(200), blood_type VARCHAR(20),
                      login_id VARCHAR(20), password_hash VARCHAR(255),
                      CONSTRAINT uk_patient_login_id UNIQUE (login_id));
CREATE TABLE staff (staff_id INT AUTO_INCREMENT PRIMARY KEY, department_code VARCHAR(10) REFERENCES department,
                    name VARCHAR(50) NOT NULL, phone VARCHAR(20) NOT NULL, job_type VARCHAR(10) NOT NULL,
                    position VARCHAR(20), login_id VARCHAR(20) NOT NULL, password_hash VARCHAR(255) NOT NULL,
                    CONSTRAINT uk_staff_login_id UNIQUE (login_id));
CREATE TABLE schedule (schedule_id INT AUTO_INCREMENT PRIMARY KEY, doctor_id INT NOT NULL REFERENCES staff,
                       day_of_week VARCHAR(1) NOT NULL, start_time TIME NOT NULL, end_time TIME NOT NULL,
                       slot_minutes INT NOT NULL);
CREATE TABLE day_off (day_off_id INT AUTO_INCREMENT PRIMARY KEY, schedule_id INT NOT NULL REFERENCES schedule,
                      off_date DATE NOT NULL, reason VARCHAR(200),
                      CONSTRAINT uk_day_off_schedule_date UNIQUE (schedule_id, off_date));
CREATE TABLE reservation (reservation_id INT AUTO_INCREMENT PRIMARY KEY, patient_id INT NOT NULL REFERENCES patient,
                          schedule_id INT NOT NULL REFERENCES schedule, appointment_at TIMESTAMP NOT NULL,
                          status VARCHAR(2) DEFAULT '예약' NOT NULL, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
                          symptom_note VARCHAR(500),
                          active_schedule_id INT GENERATED ALWAYS AS (CASE WHEN status = '취소' THEN NULL ELSE schedule_id END),
                          active_patient_id INT GENERATED ALWAYS AS (CASE WHEN status = '취소' THEN NULL ELSE patient_id END),
                          CONSTRAINT uk_reservation_schedule_at UNIQUE (active_schedule_id, appointment_at),
                          CONSTRAINT uk_reservation_patient_at UNIQUE (active_patient_id, appointment_at));
CREATE TABLE encounter (encounter_id INT AUTO_INCREMENT PRIMARY KEY, patient_id INT NOT NULL REFERENCES patient,
                        doctor_id INT NOT NULL REFERENCES staff, reservation_id INT UNIQUE REFERENCES reservation,
                        admission_id INT, encounter_at TIMESTAMP NOT NULL, encounter_type VARCHAR(2) NOT NULL,
                        symptom VARCHAR(500), finding VARCHAR(500));
CREATE TABLE diagnosis (encounter_id INT NOT NULL REFERENCES encounter, disease_code VARCHAR(10) NOT NULL REFERENCES disease,
                        is_primary CHAR(1) NOT NULL, PRIMARY KEY (encounter_id, disease_code));
CREATE TABLE admission (admission_id INT AUTO_INCREMENT PRIMARY KEY, decision_encounter_id INT NOT NULL UNIQUE REFERENCES encounter,
                        attending_id INT NOT NULL REFERENCES staff, room_no INT NOT NULL REFERENCES room,
                        admitted_at TIMESTAMP NOT NULL, expected_discharge_date DATE, discharged_at TIMESTAMP,
                        reason VARCHAR(500) NOT NULL);
