package com.jafa.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/** 로그인한 사용자가 작성자 본인이거나 관리자인지 검사한다. */
public final class AuthUtil {

	private AuthUtil() {}

	public static boolean isAdmin(Authentication auth) {
		return auth != null && auth.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"));
	}

	// owner에는 반드시 DB에서 읽은 값을 넣는다. 브라우저가 보낸 값은 바꿀 수 있어서 믿으면 안 된다.
	public static void checkOwnerOrAdmin(Authentication auth, String owner) {
		if(isAdmin(auth)) return;
		if(auth == null || owner == null || !owner.equals(auth.getName())) {
			throw new AccessDeniedException("Access denied");
		}
	}
}
