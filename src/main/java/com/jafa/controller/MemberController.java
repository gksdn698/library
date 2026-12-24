package com.jafa.controller;

import java.security.Principal;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.jafa.domain.MailAuth;
import com.jafa.domain.MemberDTO;
import com.jafa.domain.MemberVO;
import com.jafa.exception.NotFoundMemberException;
import com.jafa.exception.PasswordMisMatchException;
import com.jafa.service.MailSendService;
import com.jafa.service.MemberService;
import com.jafa.validation.PasswordMatchingValidator;

@Controller
public class MemberController {
	
	private static final String MAIL_AUTH = "mailAuth"; // 메일 인증 상태를 담는 세션 이름

	@Autowired
	PasswordMatchingValidator passwordMatchingValidator;
	
	@Autowired
	MemberService memberService;
	
	@Autowired
	MailSendService mailSendService;
	
	 //회원페이지
	@PreAuthorize("hasAnyRole('ROLE_ADMIN','ROLE_MEMBER')")
	@GetMapping({"/mypage","/mypage/{path}"})
	public String myPage(Model model 
			,Principal principal,@PathVariable(required = false) String path) {
		String memberId = principal.getName();
		if(path==null) {
			MemberDTO dto = memberService.readDTO(memberId);
			model.addAttribute("memberDTO",dto);
			return "member/mypage";
		}
		return "member/"+path;
	}

	// 회원 정보수정 처리
	@PreAuthorize("hasAnyRole('ROLE_ADMIN','ROLE_MEMBER')")
	@PostMapping("/mypage")
	public String modify(@Valid MemberDTO memberDTO,BindingResult bindingResult,RedirectAttributes rttr,Model model,Principal principal) {
		memberDTO.setMemberId(principal.getName()); // 항상 로그인한 본인 정보만 수정
		if(bindingResult.hasErrors()) {
			return "member/mypage"; // redirect 로 요청하면 데이터가 끊긴다.
		}else {
			memberService.modifyDTO(memberDTO);
			rttr.addFlashAttribute("memberId", memberDTO.getMemberId());
			model.addAttribute("memberDTO", memberDTO);
			rttr.addFlashAttribute("result","modify");
			return  "redirect:/mypage";
		}
	}
	
	@PreAuthorize("hasRole('ROLE_ADMIN')")
	@GetMapping("/admin/adminPage")
	public void adminPage() {
		
	}

	@RequestMapping("/login")
	public String loginPage(HttpServletRequest request, Authentication authentication, RedirectAttributes rttr) {
		String uri = request.getHeader("Referer");
		if(uri!=null && !uri.contains("/login") && !uri.contains("/accessDenied")) {
			request.getSession().setAttribute("prevPage", uri);
		}
		
		if(authentication != null && authentication.isAuthenticated()) { // 이미 로그인 중
			rttr.addFlashAttribute("duplicateLogin","이미 로그인 중 입니다.");
			if(uri==null) uri = (String) request.getSession().getAttribute("prevPage");
			if(uri==null) uri = "/";
			return "redirect:"+uri;
		}
		return "member/login";
	}
	
	@GetMapping("/accessDenied")
	public String accessDenied() {
		return "accessError";
	}
	
	// 비밀번호 변경 처리
	@PreAuthorize("hasAnyRole('ROLE_ADMIN','ROLE_MEMBER')")
	@PostMapping(value = "/mypage/changePwd", produces = "application/text; charset=utf-8") // 한글깨짐 발생
	@ResponseBody
	public ResponseEntity<String> changePwd(@RequestParam Map<String, String> memberMap, Principal principal){
		memberMap.put("memberId", principal.getName()); // 항상 본인 비밀번호만 변경
		try {
			memberService.changePassword(memberMap);
		} catch (PasswordMisMatchException e) {
			return new ResponseEntity<String>("비밀번호가 일치하지 않음",HttpStatus.UNAUTHORIZED);
		}
		return new ResponseEntity<String>("success",HttpStatus.OK);
	}
	
	// 아이디 중복 체크
	@PostMapping("/member/idCheck")
	@ResponseBody
	public ResponseEntity<Boolean> idDuplicateCheck(String memberId){
		MemberVO vo = memberService.read(memberId);
		return vo == null ? new ResponseEntity<Boolean>(Boolean.TRUE,HttpStatus.OK)
				: new ResponseEntity<Boolean>(Boolean.FALSE,HttpStatus.OK);
	}
	
	// 인증번호 전송 : 번호는 세션에만 저장하고 브라우저로 보내지 않는다
	@PostMapping(value = "/mailCheck", produces = "text/plain; charset=utf-8")
	@ResponseBody
	public ResponseEntity<String> mailCheck(@RequestParam String email, HttpSession session) {
		if(!email.matches("[^\\s@<>]+@[^\\s@<>]+\\.[^\\s@<>]+")) {
			return new ResponseEntity<String>("이메일을 바르게 입력하세요.", HttpStatus.BAD_REQUEST);
		}
		try {
			session.setAttribute(MAIL_AUTH, new MailAuth(email, mailSendService.joinEmail(email)));
		} catch (MailException e) {
			e.printStackTrace();
			return new ResponseEntity<String>("메일을 보내지 못했습니다. 메일 설정을 확인하세요.", HttpStatus.SERVICE_UNAVAILABLE);
		}
		return new ResponseEntity<String>(mailSendService.isConfigured() ? "인증번호가 전송되었습니다."
				: "메일 설정이 없어 인증번호를 서버 로그에 남겼습니다. (개발용)", HttpStatus.OK);
	}
	
	// 인증번호 확인
	@PostMapping("/mailCheck/verify")
	@ResponseBody
	public ResponseEntity<Boolean> verifyMail(@RequestParam String code, HttpSession session) {
		MailAuth mailAuth = (MailAuth) session.getAttribute(MAIL_AUTH);
		return new ResponseEntity<Boolean>(mailAuth!=null && mailAuth.verify(code.trim()), HttpStatus.OK);
	}
	
	// 약관동의
	@GetMapping("/join/step1")
	public void step1() {}
	
	// 약관동의 동의하냐 안하냐
	@PostMapping("/join/step2")
	public String step2(@RequestParam(defaultValue = "false") List<Boolean> agreement) {
		if(agreement.size()>=2 && agreement.stream().allMatch(v->v)) {
			return "join/step2";
		}
		return "join/step1";
	}
	
	// 회원가입처리  
	@PostMapping("/member/join")
	public String step3(@Valid MemberVO memberVO, BindingResult bindingResult, HttpSession session) {
	    // 메일 인증을 마친 이메일로만 가입 가능
	    MailAuth mailAuth = (MailAuth) session.getAttribute(MAIL_AUTH);
	    if(mailAuth==null || !mailAuth.isVerified(memberVO.getEmail())) {
	        return "redirect:/join/step1";
	    }
	    if (bindingResult == null) {
	        bindingResult = new BeanPropertyBindingResult(memberVO, "memberVO");
	    }
	    passwordMatchingValidator.validate(memberVO, bindingResult);
	    if(!bindingResult.hasFieldErrors("memberId") && memberService.read(memberVO.getMemberId())!=null) {
	        bindingResult.rejectValue("memberId", "memberId.duplicate", "이미 사용 중인 아이디입니다.");
	    }
	    
	    if(bindingResult.hasErrors()) {
	        return "member/join";
	    } else {
	        memberService.join(memberVO);
	        session.removeAttribute(MAIL_AUTH);
	        return "redirect:/";	
	    }
	}
	
	@GetMapping({"/join/step2","/member/join"})
	public String joinForm() {
		return "join/step1";
	}
	
	// 아이디 찾기 또는 임시비밀번호 발급 페이지
	@GetMapping("/findMemberInfo")
	public String findMemberInfo() {
		return "member/findMemberInfo";
	}
	
	// 아이디 찾기 메일 전송
	@PostMapping(value = "/findMemberId", produces = "plain/text; charset=utf-8")
	@ResponseBody
	public ResponseEntity<String> findMemberId(String email){
		if(!mailSendService.isConfigured()) {
			return new ResponseEntity<String>("메일 설정이 없어 보낼 수 없습니다.", HttpStatus.SERVICE_UNAVAILABLE);
		}
		String message = null;
		try {
			mailSendService.findIdEmail(email);
			message ="가입하신 이메일로 전송되었습니다.";
		} catch (NotFoundMemberException e) {
			message ="회원정보를 찾을수 없습니다.";
			return new ResponseEntity<String>(message,HttpStatus.NOT_FOUND);
		}
		return new ResponseEntity<String>(message,HttpStatus.OK);
	}
	
	// 임시비밀번호 메일 전송 
	@PostMapping(value = "/findMemberPwd", produces = "plain/text; charset=utf-8")
	@ResponseBody
	public ResponseEntity<String> findMemberPwd(String email){
		if(!mailSendService.isConfigured()) {
			return new ResponseEntity<String>("메일 설정이 없어 보낼 수 없습니다.", HttpStatus.SERVICE_UNAVAILABLE);
		}
		String message = null;
		try {
			mailSendService.findPwdEmail(email);			
			message = "가입하신 이메일로 전송되었습니다.";
		} catch (Exception e) {
			message = "회원정보를 찾을 수 없습니다.";
			return new ResponseEntity<String>(message,HttpStatus.NOT_FOUND);
		}
		return new ResponseEntity<String>(message,HttpStatus.OK);
	}

	// 내가 쓴글 조회
	@PreAuthorize("isAuthenticated()")
	@GetMapping("/member/article")
	public String myArticles(Principal principal, Model model) {
		model.addAttribute("info", memberService.getInfo(principal.getName()));
		return "member/article"; 
	}
	
	// 내가 쓴 댓글 조회
	@PreAuthorize("isAuthenticated()")
	@GetMapping("/member/comment")
	public String myComments(Principal principal, Model model) {
		model.addAttribute("CommentInfo", memberService.CommentInfo(principal.getName()));
		return "member/comment"; 
	}
}
