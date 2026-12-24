-- 로컬 개발용 테이블과 테스트 데이터 (databass.properties 기준)
SET DEFINE OFF
SET SQLBLANKLINES ON
WHENEVER SQLERROR EXIT FAILURE
CONNECT book_ex/book_ex@//localhost:1521/XEPDB1

CREATE TABLE tbl_book (
    bno NUMBER(10,0),
    title VARCHAR2(100) NOT NULL,
    content VARCHAR2(1000),
    writer VARCHAR2(50),
    publisher VARCHAR2(100),
    available CHAR(1) DEFAULT 'Y',
    category VARCHAR2(50),
    regDate DATE DEFAULT SYSDATE,
    updateDate DATE DEFAULT SYSDATE,
    replyCnt NUMBER DEFAULT 0
);
alter table tbl_book add constraint pk_book
primary key(bno);
create sequence seq_book;
CREATE TABLE tbl_board (
  bno NUMBER(10,0),
  title VARCHAR2(200) not null,
  content VARCHAR2(4000) not null,
  writer VARCHAR2(50) not null,
  replyCnt number default 0,
  regdate DATE default sysdate,
  updateDate DATE default sysdate,
  notice CHAR(1) DEFAULT '0'
);
alter table tbl_board add constraint pk_board
primary key(bno);
create sequence seq_board;
create table tbl_reply(
    rno number(10,0),
    bno number(10,0) not null,
    reply varchar2(1000) not null,
    replyer varchar2(50) not null,
    replyDate date default sysdate,
    updateDate date default sysdate
);
create sequence seq_reply;
alter table tbl_reply add constraint pk_reply primary key(rno);
alter table tbl_reply add constraint fk_reply_board
foreign key(bno) references tbl_board(bno);
CREATE TABLE tbl_attach_board(
    uuid VARCHAR2(100) NOT NULL,
    uploadPath VARCHAR2(200) NOT NULL,
    fileName VARCHAR2(100) NOT NULL,
    fileType CHAR(1) DEFAULT 0,
    bno NUMBER(10,0),
    CONSTRAINT pk_attach_board PRIMARY KEY(uuid),
    CONSTRAINT fk_board_attach FOREIGN KEY(bno) REFERENCES tbl_board(bno)
);
CREATE TABLE tbl_attach_book(
    uuid VARCHAR2(100) NOT NULL,
    uploadPath VARCHAR2(200) NOT NULL,
    fileName VARCHAR2(100) NOT NULL,
    fileType CHAR(1) DEFAULT 0,
    bno NUMBER(10,0),
    CONSTRAINT pk_attach_book PRIMARY KEY(uuid),
    CONSTRAINT fk_book_attach FOREIGN KEY(bno) REFERENCES tbl_book(bno)
);
create table tbl_member(
    memberId varchar2(100) primary key,
    memberPwd varchar2(200) not null,
    confirmPwd varchar2(200) not null,
    memberName varchar(100) not null,
    memberPhone varchar(100) not null,
    email varchar(200) not null,
    memberGender char(1) not null check (memberGender IN ('M', 'F')),
    regDate date default sysdate,
    updateDate date default sysdate,
    enabled char(1) default '1'
);
create table tbl_member_auth(
    memberId varchar2(100) not null,
    auth varchar2(100) not null,
    constraint fk_member_auth foreign key(memberId) references tbl_member(memberId)
);
create table article_like(
    bno number(10,0),
    memberId  varchar2(100),
    FOREIGN KEY (memberId) REFERENCES tbl_member(memberId) ON DELETE CASCADE,
    FOREIGN KEY (BNO) REFERENCES tbl_board(BNO) ON DELETE CASCADE
);
create table article_like_book(
    bno number(10,0),
    memberId  varchar2(100),
    FOREIGN KEY (memberId) REFERENCES tbl_member(memberId) ON DELETE CASCADE,
    FOREIGN KEY (BNO) REFERENCES tbl_book(BNO) ON DELETE CASCADE
);
CREATE TABLE tbl_rent (
    rentId NUMBER PRIMARY KEY,
    bookId NUMBER,
    memberId VARCHAR2(255),
    rentDate TIMESTAMP,
    returnDate TIMESTAMP,
    FOREIGN KEY (bookId) REFERENCES tbl_book (bno),
    FOREIGN KEY (memberId) REFERENCES tbl_member (memberId)
);
CREATE SEQUENCE rentId_seq
START WITH 1
INCREMENT BY 1;
ALTER TABLE tbl_Rent ADD extensionCount NUMBER DEFAULT 0;
alter table tbl_board add likeHit number default 0;
alter table tbl_board add viewCnt number default 0;
alter table tbl_book add likeHit number default 0;
alter table tbl_book add viewCnt number default 0;

-- 자동 로그인용 테이블 (원본 SQL에 없어서 추가)
CREATE TABLE persistent_logins (username VARCHAR2(64) NOT NULL, series VARCHAR2(64) PRIMARY KEY, token VARCHAR2(64) NOT NULL, last_used TIMESTAMP NOT NULL);

-- 테스트 계정: 비밀번호는 모두 test1234
INSERT INTO tbl_member(memberId,memberPwd,confirmPwd,memberName,memberPhone,email,memberGender) VALUES ('hong','$2a$10$mRqVcLTV3s0MhG12sgyd/exUdgfNe0sardTQhV7ekiAyRP0b34QCG','-','홍길동','010-0000-0000','hong@example.com','M');
INSERT INTO tbl_member_auth VALUES ('hong','ROLE_MEMBER');
INSERT INTO tbl_member(memberId,memberPwd,confirmPwd,memberName,memberPhone,email,memberGender) VALUES ('kim','$2a$10$mRqVcLTV3s0MhG12sgyd/exUdgfNe0sardTQhV7ekiAyRP0b34QCG','-','김철수','010-0000-0000','kim@example.com','M');
INSERT INTO tbl_member_auth VALUES ('kim','ROLE_MEMBER');
INSERT INTO tbl_member(memberId,memberPwd,confirmPwd,memberName,memberPhone,email,memberGender) VALUES ('admin','$2a$10$mRqVcLTV3s0MhG12sgyd/exUdgfNe0sardTQhV7ekiAyRP0b34QCG','-','관리자','010-0000-0000','admin@example.com','F');
INSERT INTO tbl_member_auth VALUES ('admin','ROLE_ADMIN');
COMMIT;
EXIT
