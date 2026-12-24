package com.jafa.domain;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 회원가입 메일 인증 상태. 세션(서버)에만 저장하고 브라우저로 보내지 않는다. */
public class MailAuth implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final int MAX_FAIL = 5;
	private static final int VALID_MINUTES = 10;

	private final String email;
	private final String code;
	private final LocalDateTime expireAt = LocalDateTime.now().plusMinutes(VALID_MINUTES);
	private int failCount;
	private boolean verified;

	public MailAuth(String email, String code) {
		this.email = email;
		this.code = code;
	}

	// 5번 틀리거나 10분이 지나면 맞는 번호를 넣어도 실패
	public synchronized boolean verify(String input) {
		if(verified) return true;
		if(failCount >= MAX_FAIL || LocalDateTime.now().isAfter(expireAt)) return false;
		if(code.equals(input)) {
			verified = true;
		} else {
			failCount++;
		}
		return verified;
	}

	public synchronized boolean isVerified(String targetEmail) {
		return verified && email.equals(targetEmail);
	}
}
