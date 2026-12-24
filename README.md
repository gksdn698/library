# 도서관리 사이트

도서 대출, 게시판, 회원 관리를 하는 웹 사이트입니다.
2024년에 만든 첫 웹 프로젝트를 2026년에 다시 열어, Docker로 실행 환경을 되살리고 보안 취약점과 버그를 고쳤습니다.

![도서 목록](docs/images/book-list.jpg)

## 기술

| 구분 | 사용 기술 |
|---|---|
| 백엔드 | Java 11, Spring MVC 5.3, Spring Security 5.8, MyBatis |
| 프론트엔드 | JSP, jQuery, Bootstrap 4 |
| 데이터베이스 | Oracle XE 21c |
| 실행 환경 | Docker, Docker Compose, Tomcat 9, Maven |

## 실행 방법

Docker Desktop만 있으면 됩니다.

```bash
git clone https://github.com/gksdn698/library.git
cd library
docker compose up --build
```

로그에 `Server startup in`이 나오면 http://localhost:8080/library/ 로 접속합니다. 처음에는 이미지를 내려받고 DB를 만드느라 몇 분 걸립니다. 윈도우에서는 `start.bat`을 실행해도 됩니다.

테스트 계정(로컬 전용, 비밀번호는 모두 `test1234`)

| 아이디 | 권한 |
|---|---|
| `admin` | 관리자 |
| `hong`, `kim` | 일반 회원 |

메일 설정이 없으면 회원가입 인증번호는 `docker compose logs web`에서 볼 수 있습니다.

## 구성

```mermaid
flowchart LR
    B[브라우저] -->|8080| W[web<br/>Tomcat 9 + Spring]
    W -->|1521| D[db<br/>Oracle XE 21c]
    W --> U[(uploads 볼륨<br/>업로드 파일)]
    D --> V[(oracle-data 볼륨)]
```

- DB의 상태 검사가 끝난 뒤에 웹 서버가 켜집니다.
- 테이블과 샘플 데이터는 DB를 처음 만들 때 자동으로 들어갑니다.
- 포트는 내 컴퓨터(127.0.0.1)에서만 열립니다.

## 주요 기능

- **도서:** 등록, 수정, 검색, 표지 업로드와 썸네일, 추천
- **대출:** 14일 대출, 1회 연장, 반납
- **게시판:** 글, 댓글, 첨부파일, 공지사항, 추천
- **회원:** 메일 인증 가입, 아이디 찾기, 내가 쓴 글과 댓글
- **관리자:** 회원과 대출 내역 관리

| 도서 상세 | 게시판 |
|---|---|
| ![도서 상세](docs/images/book-detail.jpg) | ![게시판](docs/images/board-list.jpg) |

## 테이블 관계

```mermaid
erDiagram
    TBL_MEMBER ||--o{ TBL_MEMBER_AUTH : "권한"
    TBL_MEMBER ||--o{ TBL_RENT : "대출"
    TBL_BOOK ||--o{ TBL_RENT : "대출"
    TBL_BOOK ||--o{ TBL_ATTACH_BOOK : "첨부"
    TBL_BOARD ||--o{ TBL_REPLY : "댓글"
    TBL_BOARD ||--o{ TBL_ATTACH_BOARD : "첨부"
    TBL_MEMBER ||--o{ ARTICLE_LIKE : "추천"
    TBL_BOARD ||--o{ ARTICLE_LIKE : "추천"
    TBL_MEMBER ||--o{ ARTICLE_LIKE_BOOK : "추천"
    TBL_BOOK ||--o{ ARTICLE_LIKE_BOOK : "추천"
```

## 다시 열어 고친 것

전체 내용은 [수정 기록](docs/CHANGES.md)에 있습니다. AI 도구의 도움을 받아 점검하고 수정했습니다.

### 보안

| 문제 | 해결 |
|---|---|
| 요청의 작성자 값만 바꾸면 남의 글을 수정, 삭제할 수 있음 | 요청 값 대신 DB에 저장된 작성자와 로그인 정보를 비교 |
| 로그인 없이 대출과 댓글을 수정, 삭제할 수 있음 | 본인 또는 관리자인지 서버에서 검사 |
| 파일 경로에 `../`를 넣어 서버의 다른 파일을 읽거나 지울 수 있음 | 저장 폴더를 벗어나는 경로를 차단 |
| 제목, 댓글, 검색어에 넣은 스크립트가 실행됨 (XSS) | 출력하는 위치(HTML, JS)에 맞게 이스케이프 |
| 비밀번호 확인 값이 원문으로 DB에 저장됨 | BCrypt로 암호화한 값만 저장 |
| 메일 인증번호가 브라우저로 전달됨 | 서버 세션에만 저장하고 시간과 횟수를 제한 |

### 버그

| 증상 | 원인과 해결 |
|---|---|
| 첫 대출 때만 성공 알림이 안 뜸 | 수정, 목록 버튼용 이벤트가 대출 버튼에도 걸려 페이지가 새로고침됨. 이벤트 대상을 좁혀 해결 |
| "내가 쓴 글"을 처음 누르면 "이미 로그인 중" 표시 | 세션에 아이디가 늦게 저장됨. Spring Security의 로그인 정보를 쓰도록 변경 |
| 댓글이 달린 글이 삭제되지 않고 첨부파일만 지워짐 | 외래키 제약 때문에 실패. 삭제 순서를 바꾸고 트랜잭션으로 묶음 |
| 관리자가 대출 내역을 지워도 책이 "대출 불가"로 남음 | 삭제할 때 책 상태도 함께 변경 |

## 남은 과제

- 책마다 수량을 두어 여러 명이 같은 책을 빌릴 수 있게 하기
- 공지사항을 별도 테이블로 분리해 목록 SQL 단순하게 만들기
- Spring 6 이상으로 옮기기 (현재는 로컬 실행용이며 인터넷에 공개하기에는 알맞지 않음)
