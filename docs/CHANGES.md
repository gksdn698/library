# 수정 기록

## 1차 보안 수정

원칙: **브라우저가 보낸 memberId, writer, 파일 경로는 누구나 바꿀 수 있으므로 믿지 않는다.**
로그인 정보와 DB에 저장된 값으로만 판단한다.

| 문제 | 고친 방법 | 파일 |
|---|---|---|
| 메일 비밀번호가 코드에 있음 | 환경변수 `MAIL_PASSWORD`에서 읽음 | RootConfig |
| 회원 비밀번호 원문이 confirmPwd에 저장됨 | 암호화한 값으로 저장, 로그에도 찍히지 않게 함 | MemberServiceImpl, MemberVO |
| `../`로 서버의 다른 파일을 읽거나 삭제 | 저장 폴더 밖 경로는 404, 본인이 방금 올린 파일만 삭제 가능 | FileStorage(새 파일), 파일 컨트롤러 2개, Board/BookServiceImpl |
| 올린 html 파일이 사이트 안에서 실행됨 | jpg, png, gif, bmp만 화면에 표시, 나머지는 다운로드 | 파일 컨트롤러 2개 |
| 남의 회원정보, 비밀번호 변경 요청 | 항상 로그인한 본인 것으로 처리 | MemberController |
| 로그인 없이 대출 조회, 수정, 삭제 | 본인 대출 또는 관리자만. 저장, 수정, 삭제 API는 관리자만 | RentController |
| 연장 횟수를 조작해 계속 연장 | DB에 있는 횟수로 계산 | RentServiceImpl |
| 로그인 없이 댓글 수정, 삭제 | 댓글 작성자 또는 관리자만 | ReplyController |
| writer를 바꿔 남의 글 수정, 삭제 | DB에 저장된 작성자로 검사 | BoardController |
| 일반 회원이 도서 등록, 수정, 삭제 | 관리자만 (화면의 버튼과 같은 기준) | BookController |
| 일반 회원이 공지 등록, 남의 이름으로 추천 | 공지는 관리자만, 추천은 본인만 | BoardController, BookController |

함께 고쳐진 오류
- 공지글을 수정하면 공지가 풀리던 문제
- Docker(리눅스)에서 `C:/storage` 경로 때문에 업로드가 실패할 수 있던 문제
  (저장 위치: 윈도우는 `C:/storage`, Docker는 `/storage`, 환경변수 `LIBRARY_STORAGE`로 변경 가능)

## 2차 수정

### 보안
| 문제 | 고친 방법 | 파일 |
|---|---|---|
| 제목, 내용, 댓글, 파일명, 검색어에 넣은 스크립트가 실행됨 (XSS) | HTML에 넣을 때 `fn:escapeXml`, JS 문자열에 넣을 때 `spring:escapeBody`, JS로 HTML을 만들 때 `escapeHtml()` 사용 | JSP 전체, header.jsp, js/board, js/book, reply.js |
| 메일 인증번호를 브라우저로 돌려줌 | 번호를 서버 세션에만 저장. 10분 제한, 5번 틀리면 무효 | MailAuth(새 파일), MailSendService, MemberController, step2.js |
| 인증 없이 가입 요청을 직접 보낼 수 있음 | 인증을 마친 이메일로만 가입 가능 | MemberController |

### my 메모에 있던 버그
| 버그 | 원인과 해결 |
|---|---|
| 첫 대출 때 성공 알림이 안 뜸 | `.getBtn button` 이벤트가 대출 버튼에도 걸려 페이지가 새로고침됐음. `data-oper`가 있는 버튼에만 적용 |
| "내가 쓴 글" 첫 클릭에 "이미 로그인 중" | 세션에 memberId가 없어서 로그인 페이지로 갔음. 로그인 정보(Principal)에서 아이디를 꺼냄 |
| 책 파일이 게시판 폴더에 저장됨 | 책 화면의 JS가 `/files`를 호출했음. `/bookfiles`로 변경 |

### 함께 고친 것
- 이미 있는 아이디로 가입하면 오류 화면 대신 안내 문구 표시
- 아이디는 영문, 숫자, 밑줄 3~20자만 가능
- 메일 설정이 없으면 아이디 찾기, 임시 비밀번호 발급을 막고 이유를 표시
- 게시판 목록 아래에 검색 종류(T, C 등)가 그대로 찍히던 것 제거

## 3차 수정

### 삭제 관련 오류
| 문제 | 고친 방법 | 파일 |
|---|---|---|
| 댓글이 달린 글이 삭제되지 않고 첨부파일만 지워짐 | 댓글, 첨부 기록, 글 순서로 지우고 실제 파일은 마지막에 삭제. 중간에 실패하면 모두 취소 | BoardServiceImpl, ReplyMapper |
| 관리자가 대출 내역이나 회원을 삭제해도 책이 "대출 불가"로 남음 | 삭제할 때 책을 대출 가능으로 변경 | AdminServiceImpl |
| 대출 중인 책을 삭제하면 오류 | 삭제하지 않고 안내 문구 표시 | BookServiceImpl, BookController, book/list.jsp |
| 관리자가 본인 계정을 삭제할 수 있음 | 막고 안내 문구 표시 | AdminController, memberList.jsp |

### 그 밖의 오류
- 아이디 중복확인을 안 하면 가입 버튼이 동작하지 않음 (join.js)
- 게시판에서 25개씩 보기를 골라도 선택 표시가 안 되던 것
- 아이디 찾기 실패 시 안내창이 안 뜨던 오타
- 정보수정 버튼이 없는 주소로 요청을 하나 더 보내던 것

## 라이브러리 (pom.xml)
| 라이브러리 | 이전 | 이후 |
|---|---|---|
| Spring | 5.2.24 (일부 5.3.9) | 5.3.39 |
| Spring Security | 5.1.5 | 5.8.16 |
| log4j | 1.2.17 | reload4j 1.2.26 |
| slf4j | 2.0.6 / 2.0.7 | 2.0.17 |
| hibernate-validator | 6.0.7 | 6.0.23 |
| jackson-datatype-jsr310 | 2.9.4 | 2.15.0 |

코드에서 쓰지 않아 뺀 것: mysql, mariadb, quartz, gson, commons-beanutils

### 도서 썸네일
- 표지 비율이 눌리지 않게 표시하고, 목록에서 흐려지지 않게 썸네일을 600px로 생성 (book/list.jsp, BookFileUploadController)
- 첫 첨부파일이 이미지가 아니면 기본 그림 표시
