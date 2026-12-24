package com.jafa.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jafa.domain.BookAttachVO;
import com.jafa.domain.BookCriteria;
import com.jafa.domain.BookVO;
import com.jafa.domain.LikeDTO;
import com.jafa.repository.ArticleLikeRepository;
import com.jafa.repository.BookAttachRepository;
import com.jafa.repository.BookRepository;
import com.jafa.repository.RentRepository;
import com.jafa.util.FileStorage;

@Service
public class BookServiceImpl implements BookService {

	@Autowired
	private BookRepository bookRepository;
	
	@Autowired
	private BookAttachRepository bookAttachRepository;

	@Autowired
	private RentRepository rentRepository;
	
	@Autowired
	private ArticleLikeRepository articleLikeRepository;
	
	@Override
	public List<BookVO> getList(BookCriteria bookCriteria) {
		List<BookVO> list = bookRepository.getList(bookCriteria);
        // 각 BookVO 객체에 attachList를 설정하는 작업 수행
        for (BookVO book : list) {
            book.setAttachList(bookAttachRepository.selectByBno(book.getBno()));
        }
        return list;	
    }

	@Override
	public void register(BookVO book) {
		bookRepository.insertSelectKey(book);
		List<BookAttachVO> attachList = book.getAttachList();
		if(attachList!=null) { // 첨부파일 있다면
			attachList.stream().filter(this::isValidAttach).forEach(attachFile -> {
				attachFile.setBno(book.getBno());
				bookAttachRepository.insert(attachFile);
			});
		}
	}

	@Override
	public BookVO get(Long bno) {
		BookVO book = bookRepository.read(bno);
		if(book!=null) book.setAttachList(getAttachList(bno)); // 상세 페이지의 첨부 파일 칸에 표시
		return book;
	}

	@Transactional
	@Override
	public boolean modify(BookVO book) {
		List<BookAttachVO> attachList = book.getAttachList();
		
		if(attachList!=null) { // 첨부파일 삭제 또는 추가
			// 삭제 : 브라우저가 보낸 경로 대신 DB 기록을 쓰고, 이 글의 첨부파일인지 확인
			List<BookAttachVO> delList = attachList.stream()
				.filter(attach -> attach.getBno()!=null && attach.getUuid()!=null)
				.map(attach -> bookAttachRepository.selectByUuid(attach.getUuid()))
				.filter(saved -> saved!=null && book.getBno().equals(saved.getBno()))
				.collect(Collectors.toList());
			deleteFiles(delList);
			delList.forEach(vo -> bookAttachRepository.delete(vo.getUuid()));
			
			// 새로운 파일 추가
			attachList.stream()
				.filter(attach -> attach.getBno()==null && isValidAttach(attach))
				.forEach(vo -> {
					vo.setBno(book.getBno());
					bookAttachRepository.insert(vo);
				});
		}
		
		return bookRepository.update(book)==1;
	}

	@Transactional
	@Override
	public boolean remove(Long bno) {
		if(rentRepository.countByBook(bno) > 0) return false; // 대출 중인 책은 삭제하지 않음
		List<BookAttachVO> attachList = getAttachList(bno);
		bookAttachRepository.deleteAll(bno);
		boolean result = bookRepository.delete(bno)==1;
		if(result) deleteFiles(attachList); // 실제 파일은 DB 삭제가 성공한 뒤에 삭제
		return result;
	}

	@Override
	public int totalCount(BookCriteria bookCriteria) {
		return bookRepository.getTotalCount(bookCriteria);
	}

	@Override
	public List<BookAttachVO> getAttachList(Long bno) {
		return bookAttachRepository.selectByBno(bno);
	}

	@Override
	public BookAttachVO getAttach(String uuid) {
		return bookAttachRepository.selectByUuid(uuid);
	}

	@Transactional
	@Override
	public boolean hitLike(LikeDTO likeDTO) {
		LikeDTO result = articleLikeRepository.Bget(likeDTO);
		if(result==null) { // 추천 
			articleLikeRepository.Binsert(likeDTO);
			bookRepository.updateLikeCnt(likeDTO.getBno(), 1);
			return true; 
		} else { // 추천 취소 
			articleLikeRepository.Bdelete(likeDTO);
			bookRepository.updateLikeCnt(likeDTO.getBno(), -1);
			return false;
		}	
	}

	@Override
	public Boolean isLike(LikeDTO likeDTO) {
		return articleLikeRepository.Bget(likeDTO) != null ;
	}

	@Override
	public void viewCnt(Long bno, int amount) {
		bookRepository.viewCnt(bno, amount);
	}

	@Override
	public boolean isAvailable(Long bno) {
		return bookRepository.isAvailable(bno);
	}

	@Override
	public void updateAvailability(Long bno, boolean available) {
		bookRepository.updateAvailability(bno, available);
	}

	private void deleteFiles(List<BookAttachVO> delList) {
		delList.forEach(vo -> FileStorage.delete(FileStorage.BOOK, vo.getUploadPath(), vo.getUuid(), vo.getFileName()));
	}
	
	private boolean isValidAttach(BookAttachVO vo) {
		return FileStorage.isValidAttach(vo.getUploadPath(), vo.getUuid(), vo.getFileName());
	}
}
