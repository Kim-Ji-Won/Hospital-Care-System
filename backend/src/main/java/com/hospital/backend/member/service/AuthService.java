package com.hospital.backend.member.service;

import com.hospital.backend.global.auth.SessionUser;
import com.hospital.backend.global.error.ApiException;
import com.hospital.backend.member.dto.LoginRequest;
import com.hospital.backend.member.dto.LoginUser;
import com.hospital.backend.member.dto.SignupRequest;
import com.hospital.backend.member.repository.MemberRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;

@Service
public class AuthService {
    private static final BCryptPasswordEncoder BCRYPT = new BCryptPasswordEncoder();
    // 없는 아이디도 해시 비교를 한 번 해서, 응답 시간으로 아이디가 있는지 알 수 없게 한다
    private static final String DUMMY_HASH = BCRYPT.encode("no-such-account");
    private static final LocalDate MIN_BIRTH = LocalDate.of(1900, 1, 1);

    private final MemberRepository members;
    private final Clock clock;

    public AuthService(MemberRepository members, Clock clock) {
        this.members = members;
        this.clock = clock;
    }

    public LoginUser login(LoginRequest r) {
        var account = r.accountType().equals("환자")
                ? members.findPatientAccount(r.loginId()) : members.findStaffAccount(r.loginId());
        String hash = account.map(MemberRepository.Account::passwordHash).orElse(DUMMY_HASH);
        if (!BCRYPT.matches(r.password(), hash) || account.isEmpty()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "LOGIN_FAILED", "아이디 또는 비밀번호가 맞지 않습니다.");
        }
        return account.get().user();
    }

    /** 세션의 번호로 DB를 다시 읽어 최신 이름·직급·진료과를 돌려준다. 계정이 사라졌으면 401. */
    public LoginUser me(SessionUser session) {
        var user = session.isPatient() ? members.findPatientUser(session.patientId())
                : members.findStaffUser(session.staffId());
        return user.orElseThrow(ApiException::unauthenticated);
    }

    /** 처리 순서: 입력 검사 → 같은 사람 → 아이디 중복 → INSERT. 세션은 컨트롤러가 만든다. */
    @Transactional
    public LoginUser signup(SignupRequest r) {
        if (r.birthDate().isBefore(MIN_BIRTH) || !r.birthDate().isBefore(LocalDate.now(clock))) {
            throw ApiException.invalid("birthDate", "1900-01-01부터 오늘 이전까지 입력하세요.");
        }
        if (members.existsSamePerson(r)) {
            throw ApiException.conflict("ALREADY_REGISTERED", "이미 가입한 환자입니다. 로그인하세요.");
        }
        if (members.existsPatientLoginId(r.loginId())) throw loginIdTaken();
        int patientId;
        try {
            patientId = members.insertPatient(r, BCRYPT.encode(r.password()));
        } catch (DuplicateKeyException e) {
            throw loginIdTaken(); // 같은 아이디로 동시에 가입한 경우
        }
        return members.findPatientUser(patientId).orElseThrow();
    }

    public static SessionUser toSession(LoginUser u) {
        return new SessionUser(u.role(), u.patientId(), u.staffId(), u.departmentCode());
    }

    private static ApiException loginIdTaken() {
        return ApiException.conflict("LOGIN_ID_TAKEN", "이미 쓰는 아이디입니다.");
    }
}
