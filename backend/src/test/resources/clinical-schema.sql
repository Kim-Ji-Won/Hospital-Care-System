-- H2(MySQL 모드)용 테스트 스키마. 진료·검사 테스트가 함께 쓴다.
-- 컬럼은 V1__init.sql과 같고, 한글 ENUM은 VARCHAR, TEXT는 VARCHAR(2000)로 바꿨다.
-- CHECK·UNIQUE는 진료·검사 규칙에 필요한 것만 옮겼다. 다른 담당 테이블은 읽는 컬럼만 둔다.
DROP TABLE IF EXISTS payment; DROP TABLE IF EXISTS exam; DROP TABLE IF EXISTS prescription_item;
DROP TABLE IF EXISTS prescription; DROP TABLE IF EXISTS diagnosis; DROP TABLE IF EXISTS admission;
DROP TABLE IF EXISTS encounter; DROP TABLE IF EXISTS reservation; DROP TABLE IF EXISTS staff;
DROP TABLE IF EXISTS department; DROP TABLE IF EXISTS patient; DROP TABLE IF EXISTS exam_item;
DROP TABLE IF EXISTS drug; DROP TABLE IF EXISTS disease;

CREATE TABLE disease (disease_code VARCHAR(10) PRIMARY KEY, name VARCHAR(100) NOT NULL);
CREATE TABLE drug (drug_code VARCHAR(10) PRIMARY KEY, name VARCHAR(100) NOT NULL, ingredient VARCHAR(100),
                   form VARCHAR(20) NOT NULL, unit VARCHAR(20) NOT NULL, unit_price INT NOT NULL);
CREATE TABLE exam_item (exam_code VARCHAR(10) PRIMARY KEY, name VARCHAR(100) NOT NULL, category VARCHAR(10) NOT NULL,
                        reference_range VARCHAR(50), unit VARCHAR(20), fee INT NOT NULL);
CREATE TABLE patient (patient_id INT PRIMARY KEY, name VARCHAR(50) NOT NULL, birth_date DATE NOT NULL, gender VARCHAR(2) NOT NULL);
CREATE TABLE department (department_code VARCHAR(10) PRIMARY KEY, name VARCHAR(50) NOT NULL);
CREATE TABLE staff (staff_id INT PRIMARY KEY, department_code VARCHAR(10), name VARCHAR(50) NOT NULL, job_type VARCHAR(10) NOT NULL);
CREATE TABLE reservation (reservation_id INT PRIMARY KEY, patient_id INT NOT NULL, status VARCHAR(10) NOT NULL);
CREATE TABLE encounter (
    encounter_id INT AUTO_INCREMENT PRIMARY KEY, patient_id INT NOT NULL, doctor_id INT NOT NULL,
    reservation_id INT, admission_id INT, encounter_at TIMESTAMP NOT NULL, encounter_type VARCHAR(10) NOT NULL,
    symptom VARCHAR(2000), finding VARCHAR(2000) NOT NULL,
    CONSTRAINT uk_encounter_reservation UNIQUE (reservation_id),
    CONSTRAINT ck_encounter_link CHECK ((reservation_id IS NULL) <> (admission_id IS NULL)),
    CONSTRAINT ck_encounter_type CHECK ((encounter_type = '외래') = (reservation_id IS NOT NULL))
);
CREATE TABLE admission (admission_id INT PRIMARY KEY, decision_encounter_id INT NOT NULL UNIQUE, room_no INT NOT NULL,
                        admitted_at TIMESTAMP NOT NULL, discharged_at TIMESTAMP);
CREATE TABLE diagnosis (encounter_id INT NOT NULL REFERENCES encounter(encounter_id),
                        disease_code VARCHAR(10) NOT NULL REFERENCES disease(disease_code),
                        is_primary CHAR(1) NOT NULL CHECK (is_primary IN ('Y','N')),
                        PRIMARY KEY (encounter_id, disease_code));
CREATE TABLE prescription (prescription_id INT AUTO_INCREMENT PRIMARY KEY,
                           encounter_id INT NOT NULL REFERENCES encounter(encounter_id),
                           prescribed_at TIMESTAMP NOT NULL, dispense_type VARCHAR(10) NOT NULL);
CREATE TABLE prescription_item (prescription_id INT NOT NULL REFERENCES prescription(prescription_id),
                                drug_code VARCHAR(10) NOT NULL REFERENCES drug(drug_code),
                                dose DECIMAL(6,2) NOT NULL CHECK (dose > 0), times_per_day INT NOT NULL CHECK (times_per_day > 0),
                                duration_days INT NOT NULL CHECK (duration_days > 0), instruction VARCHAR(100) NOT NULL,
                                PRIMARY KEY (prescription_id, drug_code));
CREATE TABLE exam (
    exam_id INT AUTO_INCREMENT PRIMARY KEY, encounter_id INT NOT NULL REFERENCES encounter(encounter_id),
    exam_code VARCHAR(10) NOT NULL REFERENCES exam_item(exam_code), reader_id INT,
    requested_at TIMESTAMP NOT NULL, performed_at TIMESTAMP, status VARCHAR(10) DEFAULT '요청' NOT NULL,
    result_value DECIMAL(10,2), result_flag VARCHAR(10), reading_note VARCHAR(2000),
    CONSTRAINT ck_exam_performed CHECK (status = '요청' OR performed_at IS NOT NULL),
    CONSTRAINT ck_exam_completed CHECK (status <> '완료'
        OR (result_flag IS NOT NULL AND reading_note IS NOT NULL AND reader_id IS NOT NULL))
);
CREATE TABLE payment (
    payment_id INT AUTO_INCREMENT PRIMARY KEY, encounter_id INT NOT NULL REFERENCES encounter(encounter_id),
    amount INT NOT NULL DEFAULT 0, status VARCHAR(10) DEFAULT '미결제' NOT NULL
);
