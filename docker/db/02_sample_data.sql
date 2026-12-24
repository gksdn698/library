-- 샘플 데이터: DB를 처음 만들 때 한 번만 실행됨
SET DEFINE OFF
SET SQLBLANKLINES ON
WHENEVER SQLERROR EXIT FAILURE
CONNECT book_ex/book_ex@//localhost:1521/XEPDB1

-- 도서와 표지 (표지 파일은 docker/sample-files 에 있음)
INSERT INTO tbl_book(bno,title,content,writer,publisher,available,category,regDate,updateDate) VALUES (seq_book.nextval,'밤의 등대','폭풍이 오는 밤마다 불이 꺼지는 등대. 섬에 새로 온 등대지기가 그 이유를 찾아가는 장편소설입니다.','한서우','달무리','1','소설',SYSDATE-13,SYSDATE-13);
INSERT INTO tbl_attach_book(uuid,uploadPath,fileName,fileType,bno) VALUES ('d0c9c215-3074-5e4d-bb1f-7230a46d825e','2026/12/01','01_lighthouse.png','1',seq_book.currval);
INSERT INTO tbl_book(bno,title,content,writer,publisher,available,category,regDate,updateDate) VALUES (seq_book.nextval,'작은 부엌의 사계절','제철 재료 하나로 차리는 계절별 집밥 이야기. 한 냄비로 끝내는 요리 48가지를 담았습니다.','윤하람','온기출판','1','요리',SYSDATE-12,SYSDATE-12);
INSERT INTO tbl_attach_book(uuid,uploadPath,fileName,fileType,bno) VALUES ('6bfc596c-5e04-566f-a69f-f9f17af850a2','2026/12/01','02_kitchen.png','1',seq_book.currval);
INSERT INTO tbl_book(bno,title,content,writer,publisher,available,category,regDate,updateDate) VALUES (seq_book.nextval,'별을 읽는 시간','망원경 없이도 시작할 수 있는 천문학 입문서. 별자리와 행성의 움직임을 쉬운 말로 설명합니다.','정이안','궤도사','0','과학',SYSDATE-11,SYSDATE-11);
INSERT INTO tbl_attach_book(uuid,uploadPath,fileName,fileType,bno) VALUES ('ace0b966-f0ca-5e21-9617-b2ece0fbcf3f','2026/12/01','03_stars.png','1',seq_book.currval);
INSERT INTO tbl_book(bno,title,content,writer,publisher,available,category,regDate,updateDate) VALUES (seq_book.nextval,'골목이 기억하는 것','사라져 가는 골목을 걸으며 만난 가게와 사람들의 이야기를 모은 산문집입니다.','오지후','느린책방','1','에세이',SYSDATE-10,SYSDATE-10);
INSERT INTO tbl_attach_book(uuid,uploadPath,fileName,fileType,bno) VALUES ('3b1e0534-2d6b-5fd7-9e65-d89ae5d7b39a','2026/12/01','04_alley.png','1',seq_book.currval);
INSERT INTO tbl_book(bno,title,content,writer,publisher,available,category,regDate,updateDate) VALUES (seq_book.nextval,'처음 만나는 자료구조','배열, 연결 리스트, 스택, 큐, 트리까지. 자료구조의 동작을 그림으로 따라가며 배웁니다.','문태오','코드나무','1','IT',SYSDATE-9,SYSDATE-9);
INSERT INTO tbl_attach_book(uuid,uploadPath,fileName,fileType,bno) VALUES ('a3a229bf-bab7-58e2-a559-ac527b21dfa2','2026/12/01','05_data-structure.png','1',seq_book.currval);
INSERT INTO tbl_book(bno,title,content,writer,publisher,available,category,regDate,updateDate) VALUES (seq_book.nextval,'고래가 잠든 섬','등에 작은 섬을 얹고 잠든 고래와, 그 섬에 놀러 간 아이의 하룻밤을 그린 그림책입니다.','서유나','물결아이','1','동화',SYSDATE-8,SYSDATE-8);
INSERT INTO tbl_attach_book(uuid,uploadPath,fileName,fileType,bno) VALUES ('ed7de28f-58f9-5585-936d-4f0f13c386ec','2026/12/01','06_whale.png','1',seq_book.currval);

-- 대출: hong이 '별을 읽는 시간'을 대출 중
INSERT INTO tbl_rent(rentId,bookId,memberId,rentDate,returnDate) SELECT rentId_seq.nextval,bno,'hong',SYSTIMESTAMP-INTERVAL '3' DAY,SYSTIMESTAMP+INTERVAL '11' DAY FROM tbl_book WHERE title='별을 읽는 시간';

-- 게시글과 댓글
INSERT INTO tbl_board(bno,title,content,writer,notice,replyCnt,regdate,updateDate) VALUES (seq_board.nextval,'도서관 이용 안내','대출 기간은 14일이고, 한 번 연장하면 14일이 늘어납니다.'||CHR(10)||'연장은 책마다 한 번만 할 수 있습니다.','admin','1',0,SYSDATE-7,SYSDATE-7);
INSERT INTO tbl_board(bno,title,content,writer,notice,replyCnt,regdate,updateDate) VALUES (seq_board.nextval,'그림책도 대출할 수 있나요?','조카에게 읽어 줄 그림책을 찾고 있습니다. 그림책도 대출 기간이 같은가요?','kim','0',2,SYSDATE-4,SYSDATE-4);
INSERT INTO tbl_reply(rno,bno,reply,replyer,replyDate,updateDate) VALUES (seq_reply.nextval,seq_board.currval,'네, 모든 책이 14일로 같습니다. 새로 들어온 ''고래가 잠든 섬''을 추천합니다.','admin',SYSDATE-4+1/24,SYSDATE-4+1/24);
INSERT INTO tbl_reply(rno,bno,reply,replyer,replyDate,updateDate) VALUES (seq_reply.nextval,seq_board.currval,'감사합니다. 바로 빌려 볼게요!','kim',SYSDATE-4+2/24,SYSDATE-4+2/24);
INSERT INTO tbl_board(bno,title,content,writer,notice,replyCnt,regdate,updateDate) VALUES (seq_board.nextval,'자료구조 책 추천합니다','비전공자인데 ''처음 만나는 자료구조''가 이해하기 쉬웠습니다. 트리 부분 그림이 특히 좋아요.','hong','0',1,SYSDATE-2,SYSDATE-2);
INSERT INTO tbl_reply(rno,bno,reply,replyer,replyDate,updateDate) VALUES (seq_reply.nextval,seq_board.currval,'저도 읽어 봐야겠네요.','kim',SYSDATE-2+1/24,SYSDATE-2+1/24);
COMMIT;

-- docker-compose.yml의 healthcheck가 이 테이블로 준비 완료를 확인함
CREATE TABLE init_done (id NUMBER);
INSERT INTO init_done VALUES (1);
COMMIT;
EXIT
