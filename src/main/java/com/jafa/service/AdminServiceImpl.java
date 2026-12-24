package com.jafa.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jafa.domain.MemberVO;
import com.jafa.domain.RentVO;
import com.jafa.repository.BookRepository;
import com.jafa.repository.MemberRepository;
import com.jafa.repository.RentRepository;

@Service
public class AdminServiceImpl {

	@Autowired
	MemberRepository memberRepository;
	
	@Autowired
	RentRepository rentRepository;
	
	@Autowired
	BookRepository bookRepository;
	
	public List<MemberVO> getAllUsers() { // 모든 멤버 조회
        return memberRepository.findAll();
    }

    @Transactional
    public void deleteMember(String memberId) { // 멤버 삭제
    	// 빌려간 책을 다시 대출 가능 상태로 변경
    	for(RentVO rent : rentRepository.getRentsByMemberId(memberId)) {
    		bookRepository.updateAvailability(rent.getBookId(), true);
    	}
    	memberRepository.deleteAuthByMemberId(memberId); // 자식 삭제
    	memberRepository.deleteRentByMemberId(memberId); // 자식 삭제
    	memberRepository.deleteById(memberId); // 부모 삭제
    }
    
    public List<RentVO> getAllRents() { // 모든 대출 내역 조회
        return rentRepository.getAllRents(); 
    }
    
    public List<RentVO> searchRents(String memberId, LocalDate startDate, LocalDate endDate) {
        return rentRepository.searchRents(memberId, startDate, endDate);
    }

    @Transactional
    public void deleteRent(Long rentId) { // 대출 도서 삭제
    	RentVO rent = rentRepository.getRentById(rentId);
    	if(rent==null) return;
    	rentRepository.deleteRent(rentId);
    	bookRepository.updateAvailability(rent.getBookId(), true); // 책을 다시 대출 가능 상태로 변경
    }
}
