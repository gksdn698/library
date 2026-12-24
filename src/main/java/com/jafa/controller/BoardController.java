package com.jafa.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.jafa.domain.BoardAttachVO;
import com.jafa.domain.BoardVO;
import com.jafa.domain.Criteria;
import com.jafa.domain.LikeDTO;
import com.jafa.domain.Pagination;
import com.jafa.security.AuthUtil;
import com.jafa.service.BoardService;


@Controller
@RequestMapping("/board")
public class BoardController {
	
	@Autowired
	private BoardService boardService; 
	
	@GetMapping("/list") 
	public void list(Model model, Criteria criteria) {
		model.addAttribute("list", boardService.getList(criteria));
		model.addAttribute("p", new Pagination(criteria, boardService.totalCount(criteria)));
	}
	
	@GetMapping("/get")
	public void get(Long bno, Model model, Criteria criteria) {
		model.addAttribute("board", boardService.get(bno));
	}
	
	@PreAuthorize("isAuthenticated()")
	@GetMapping("/modify")
	public String modify(Long bno, Model model, Criteria criteria, Authentication auth) {
		BoardVO vo = boardService.get(bno);
		if(vo==null) return "redirect:/board/list";
		AuthUtil.checkOwnerOrAdmin(auth, vo.getWriter()); // 작성자나 관리자가 아니면 접근 금지
		model.addAttribute("board", vo);
		return "board/modify";
	}

	@PreAuthorize("isAuthenticated()")
	@GetMapping("/register")
	public void register() {}
	
	@PreAuthorize("isAuthenticated()")
	@PostMapping("/register")
	public String register(BoardVO vo, RedirectAttributes rttr, Authentication auth) {
		vo.setWriter(auth.getName()); // 작성자는 항상 로그인한 사용자
		vo.setNotice(AuthUtil.isAdmin(auth) && vo.isNotice()); // 공지사항은 관리자만 등록 가능
		boardService.register(vo);
		rttr.addFlashAttribute("result", vo.getBno()); // ${result}
		rttr.addFlashAttribute("operation", "register");
		return "redirect:/board/list";
	}
	
	@PreAuthorize("isAuthenticated()")
	@PostMapping("/modify")
	public String modify(BoardVO vo, RedirectAttributes rttr, Criteria criteria, Authentication auth) {
		BoardVO saved = boardService.get(vo.getBno());
		if(saved==null) return "redirect:/board/list";
		// 요청에 담긴 writer가 아니라 DB에 저장된 작성자로 검사
		AuthUtil.checkOwnerOrAdmin(auth, saved.getWriter());
		vo.setWriter(saved.getWriter()); // 작성자는 바꿀 수 없음
		vo.setNotice(saved.isNotice()); // 수정해도 공지 상태 유지
		if(boardService.modify(vo)) {
			rttr.addFlashAttribute("result", vo.getBno());
			rttr.addFlashAttribute("operation", "modify");
		}
		return "redirect:/board/list"+criteria.getListLink();
	}
	
	@PreAuthorize("isAuthenticated()")
	@PostMapping("/remove")
	public String remove(Long bno, RedirectAttributes rttr, Criteria criteria, Authentication auth) {
		BoardVO saved = boardService.get(bno);
		if(saved==null) return "redirect:/board/list";
		AuthUtil.checkOwnerOrAdmin(auth, saved.getWriter());
		if(boardService.remove(bno)) {
			rttr.addFlashAttribute("result", bno);
			rttr.addFlashAttribute("operation", "remove");
		}
		return "redirect:/board/list"+criteria.getListLink();
	}
	
	@GetMapping("/getAttachList")
	@ResponseBody
	public ResponseEntity<List<BoardAttachVO>> getAttachList(Long bno){
		
		return new ResponseEntity<List<BoardAttachVO>>(boardService.getAttachList(bno),HttpStatus.OK);
	}
	
	@GetMapping("/getAttachFileInfo")
	@ResponseBody
	public ResponseEntity<BoardAttachVO> getAttach(String uuid){
		return new ResponseEntity<>(boardService.getAttach(uuid),HttpStatus.OK); 
	}
	
	// 게시물 추천
	@PreAuthorize("isAuthenticated()")
	@PostMapping(value = "/like", produces = "plain/text; charset=utf-8")
	public ResponseEntity<String> hitLike(LikeDTO likeDTO, Authentication auth){
		likeDTO.setMemberId(auth.getName()); // 추천은 로그인한 본인 이름으로만
		String message = likeDTO.getBno() +"번";
		if(boardService.hitLike(likeDTO)) {
			message += "게시글을 추천하였습니다.";
		} else {
			message += "게시글을 추천을 취소 하였습니다.";
		}
		return new ResponseEntity<String>(message,HttpStatus.OK);
	}
	
	@GetMapping(value = "/islike")
	@ResponseBody
	public ResponseEntity<Boolean> isLike(LikeDTO likeDTO){
		return new ResponseEntity<Boolean>(boardService.isLike(likeDTO), HttpStatus.OK);
	}
	
	@GetMapping("/viewCnt/{bno}")
	public ResponseEntity<String> viewCnt(@PathVariable Long bno) {
		boardService.viewCnt(bno, 1); // 1은 증가할 조회수의 양입니다.
		return ResponseEntity.ok("조회수가 증가되었습니다.");
	}
}
