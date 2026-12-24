package com.jafa.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import com.jafa.domain.Criteria;
import com.jafa.domain.ReplyPageDTO;
import com.jafa.domain.ReplyVO;
import com.jafa.security.AuthUtil;
import com.jafa.service.ReplyService;

@RestController
@RequestMapping("/replies")
public class ReplyController {
	
	@Autowired
	private ReplyService replyService; 
	
	@PreAuthorize("isAuthenticated()")
	@PostMapping("/new")
	public ResponseEntity<String> create(@RequestBody ReplyVO vo, Authentication auth){
		vo.setReplyer(auth.getName()); // 작성자는 항상 로그인한 사용자
		int result = replyService.register(vo);
		return result == 1 ? 
			new ResponseEntity<String>("success", HttpStatus.OK) 
			 : new ResponseEntity<String>(HttpStatus.INTERNAL_SERVER_ERROR);
	}
	
	// 특정게시물에 존재하는 댓글 리스트
	@GetMapping("/pages/{bno}/{page}")
	public ResponseEntity<ReplyPageDTO> getList(
			@PathVariable Integer page, @PathVariable Long bno){
		Criteria criteria = new Criteria(page,5);
		return new ResponseEntity<>(replyService.getList(criteria, bno),HttpStatus.OK); 
	}
	
	@PreAuthorize("isAuthenticated()")
	@GetMapping("/{rno}")
	public ResponseEntity<ReplyVO> get(@PathVariable Long rno){
		return new ResponseEntity<ReplyVO>(replyService.get(rno),HttpStatus.OK);
	}
	
	@PreAuthorize("isAuthenticated()")
	@DeleteMapping("/{rno}")
	public ResponseEntity<String> remove(@PathVariable Long rno, Authentication auth){
		ReplyVO saved = replyService.get(rno);
		if(saved==null) return new ResponseEntity<String>(HttpStatus.NOT_FOUND);
		AuthUtil.checkOwnerOrAdmin(auth, saved.getReplyer()); // 본인 댓글이거나 관리자만
		int result = replyService.remove(rno);
		return result ==1 ? new ResponseEntity<String>("success",HttpStatus.OK) 
				: new ResponseEntity<String>(HttpStatus.INTERNAL_SERVER_ERROR);
	}
	
	@PreAuthorize("isAuthenticated()")
	@RequestMapping(value = "/{rno}", method = {RequestMethod.PUT, RequestMethod.PATCH})
	public ResponseEntity<String> modify(
			@RequestBody ReplyVO vo, @PathVariable Long rno, Authentication auth){
		ReplyVO saved = replyService.get(rno);
		if(saved==null) return new ResponseEntity<String>(HttpStatus.NOT_FOUND);
		AuthUtil.checkOwnerOrAdmin(auth, saved.getReplyer()); // 본인 댓글이거나 관리자만
		vo.setRno(rno);
		int result = replyService.modify(vo);
		return result == 1 ? new ResponseEntity<String>("success",HttpStatus.OK)
				: new ResponseEntity<String>(HttpStatus.INTERNAL_SERVER_ERROR);
	}
}
