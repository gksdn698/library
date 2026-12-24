package com.jafa.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jafa.domain.BoardAttachVO;
import com.jafa.domain.BoardVO;
import com.jafa.domain.Criteria;
import com.jafa.domain.LikeDTO;
import com.jafa.repository.ArticleLikeRepository;
import com.jafa.repository.BoardAttachRepository;
import com.jafa.repository.BoardRepository;
import com.jafa.repository.ReplyRepository;
import com.jafa.util.FileStorage;

import lombok.RequiredArgsConstructor;

//@Component
//@Repository
@Service
@RequiredArgsConstructor
public class BoardServiceImpl implements BoardService {

	private final BoardRepository boardRepository;
	
	@Autowired
	private BoardAttachRepository boardAttachRepository;

	@Autowired
	private ReplyRepository replyRepository;
	
	@Autowired
	private ArticleLikeRepository articleLikeRepository;
	
	@Override
	public List<BoardVO> getList(Criteria criteria) {
		List<BoardVO> list = boardRepository.getList(criteria);
        // 각 BookVO 객체에 attachList를 설정하는 작업 수행
        for (BoardVO board : list) {
            board.setAttachList(boardAttachRepository.selectByBno(board.getBno()));
        }
        return list;	
	}

	@Transactional
	@Override
	public void register(BoardVO board) {
		boardRepository.insertSelectKey(board);
		List<BoardAttachVO> attachList = board.getAttachList();
		if(attachList!=null) { // 첨부파일 있다면
			attachList.stream().filter(this::isValidAttach).forEach(attachFile -> {
				attachFile.setBno(board.getBno());
				boardAttachRepository.insert(attachFile);
			});
		}
	}

	@Override
	public BoardVO get(Long bno) {
		return boardRepository.read(bno);
	}

	@Transactional
	@Override
	public boolean modify(BoardVO board) {
		List<BoardAttachVO> attachList = board.getAttachList();
		
		if(attachList!=null) { // 첨부파일 삭제 또는 추가
			// 삭제 : 브라우저가 보낸 경로 대신 DB 기록을 쓰고, 이 글의 첨부파일인지 확인
			List<BoardAttachVO> delList = attachList.stream()
				.filter(attach -> attach.getBno()!=null && attach.getUuid()!=null)
				.map(attach -> boardAttachRepository.selectByUuid(attach.getUuid()))
				.filter(saved -> saved!=null && board.getBno().equals(saved.getBno()))
				.collect(Collectors.toList());
			deleteFiles(delList);
			delList.forEach(vo -> boardAttachRepository.delete(vo.getUuid()));
			
			// 새로운 파일 추가
			attachList.stream()
				.filter(attach -> attach.getBno()==null && isValidAttach(attach))
				.forEach(vo -> {
					vo.setBno(board.getBno());
					boardAttachRepository.insert(vo);
				});
		}
		
		return boardRepository.update(board)==1;
	}

	@Transactional
	@Override
	public boolean remove(Long bno) {
		List<BoardAttachVO> attachList = getAttachList(bno);
		// 댓글과 첨부 기록이 남아 있으면 제약 조건 때문에 글을 지울 수 없어 먼저 삭제
		replyRepository.deleteByBno(bno);
		boardAttachRepository.deleteAll(bno);
		boolean result = boardRepository.delete(bno)==1;
		if(result) deleteFiles(attachList); // 실제 파일은 DB 삭제가 성공한 뒤에 삭제
		return result;
	}

	@Override
	public int totalCount(Criteria criteria) {
		return boardRepository.getTotalCount(criteria);
	}

	@Override
	public List<BoardAttachVO> getAttachList(Long bno) {
		return boardAttachRepository.selectByBno(bno);
	}

	@Override
	public BoardAttachVO getAttach(String uuid) {
		return boardAttachRepository.selectByUuid(uuid);
	}
	
	private void deleteFiles(List<BoardAttachVO> delList) {
		delList.forEach(vo -> FileStorage.delete(FileStorage.BOARD, vo.getUploadPath(), vo.getUuid(), vo.getFileName()));
	}
	
	private boolean isValidAttach(BoardAttachVO vo) {
		return FileStorage.isValidAttach(vo.getUploadPath(), vo.getUuid(), vo.getFileName());
	}
	
	// 게시물 추천 기능
	@Transactional
	@Override
	public boolean hitLike(LikeDTO likeDTO) {
		LikeDTO result = articleLikeRepository.get(likeDTO);
		if(result==null) { // 추천 
			articleLikeRepository.insert(likeDTO);
			boardRepository.updateLikeCnt(likeDTO.getBno(), 1);
			return true; 
		} else { // 추천 취소 
			articleLikeRepository.delete(likeDTO);
			boardRepository.updateLikeCnt(likeDTO.getBno(), -1);
			return false;
		}	
	}

	@Override
	public Boolean isLike(LikeDTO likeDTO) {
		return articleLikeRepository.get(likeDTO) != null ;
	}

	@Override
	public List<BoardVO> getBoardsByWriter(String writer) {
	    return boardRepository.getBoardsByWriter(writer);
	}

	@Override
	public void viewCnt(Long bno, int amount) {
		boardRepository.viewCnt(bno, amount);
	}

}
