package com.jafa.controller;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.servlet.http.HttpSession;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.jafa.domain.BookAttachVO;
import com.jafa.util.FileStorage;

import net.coobird.thumbnailator.Thumbnailator;

@RequestMapping("/bookfiles")
@RestController
public class BookFileUploadController {

	// 이 세션에서 업로드한 파일의 uuid 목록 (본인이 올린 파일만 지울 수 있게 하려고 사용)
	private static final String UPLOADED = "BookFileUploadController.uploaded";

	@PreAuthorize("hasRole('ROLE_ADMIN')")
	@PostMapping("/upload")
	public ResponseEntity<List<BookAttachVO>> upload(
			@RequestParam("uploadFile") MultipartFile[] multipartFiles, HttpSession session) throws IOException {
		List<BookAttachVO> list = new ArrayList<BookAttachVO>();
		String folder = getFolder();
		Path uploadPath = Files.createDirectories(FileStorage.resolve(FileStorage.BOOK, folder));

		for(MultipartFile multipartFile : multipartFiles) {
			String fileName = FileStorage.cleanFileName(multipartFile.getOriginalFilename());
			String uuid = FileStorage.newUuid();

			BookAttachVO attachVO = new BookAttachVO();
			attachVO.setFileName(fileName);
			attachVO.setUuid(uuid);
			attachVO.setUploadPath(folder);

			try {
				if(FileStorage.isImage(fileName)) {
					attachVO.setFileType(createThumbnail(multipartFile, uploadPath.resolve("s_" + uuid + "_" + fileName)));
				}
				// 파일 저장
				multipartFile.transferTo(uploadPath.resolve(uuid + "_" + fileName).toFile());
				uploadedFiles(session).add(uuid);
				list.add(attachVO);
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		return new ResponseEntity<List<BookAttachVO>>(list, HttpStatus.OK);
	}

	// 이미지는 화면에 표시하고, 그 밖의 파일은 다운로드로 보낸다
	@GetMapping("/display")
	public ResponseEntity<Resource> getFile(String fileName) {
		return fileResponse(fileName, true);
	}

	@GetMapping("/download")
	public ResponseEntity<Resource> downloadFile(String fileName) {
		return fileResponse(fileName, false);
	}

	// 글을 저장하기 전에 첨부를 취소한 경우 : 본인이 방금 올린 파일만 삭제 가능
	@PreAuthorize("hasRole('ROLE_ADMIN')")
	@PostMapping("/deleteFile")
	public ResponseEntity<String> deleteFile(BookAttachVO vo, HttpSession session) {
		if(!uploadedFiles(session).remove(vo.getUuid())) {
			return new ResponseEntity<String>("forbidden", HttpStatus.FORBIDDEN);
		}
		FileStorage.delete(FileStorage.BOOK, vo.getUploadPath(), vo.getUuid(), vo.getFileName());
		return new ResponseEntity<String>("success", HttpStatus.OK);
	}

	private ResponseEntity<Resource> fileResponse(String fileName, boolean inline) {
		Path path;
		try {
			path = FileStorage.resolve(FileStorage.BOOK, fileName);
		} catch (IllegalArgumentException e) { // 저장 폴더 밖을 가리키는 경로
			return new ResponseEntity<Resource>(HttpStatus.NOT_FOUND);
		}
		if(!Files.isRegularFile(path)) { // 파일이 없는 경우
			return new ResponseEntity<Resource>(HttpStatus.NOT_FOUND);
		}

		HttpHeaders headers = new HttpHeaders();
		String storedName = path.getFileName().toString();
		if(inline && FileStorage.isImage(storedName)) {
			String ext = storedName.substring(storedName.lastIndexOf('.') + 1).toLowerCase();
			headers.add("Content-Type", "image/" + (ext.equals("jpg") ? "jpeg" : ext));
		} else {
			try {
				String originName = storedName.substring(storedName.indexOf("_") + 1);
				String downloadName = URLEncoder.encode(originName, "utf-8").replace("+", "%20");
				headers.add("Content-Type", "application/octet-stream");
				headers.add("Content-Disposition", "attachment; filename*=UTF-8''" + downloadName);
			} catch (UnsupportedEncodingException e) {
				throw new IllegalStateException(e);
			}
		}
		return new ResponseEntity<Resource>(new FileSystemResource(path.toFile()), headers, HttpStatus.OK);
	}

	// 확장자만 이미지인 파일은 섬네일을 만들 수 없으므로 일반 파일로 처리한다
	private boolean createThumbnail(MultipartFile multipartFile, Path target) throws IOException {
		try (InputStream in = multipartFile.getInputStream();
				OutputStream out = Files.newOutputStream(target)) {
			Thumbnailator.createThumbnail(in, out, 600, 600);
			return true;
		} catch (IOException e) {
			Files.deleteIfExists(target);
			return false;
		}
	}

	@SuppressWarnings("unchecked")
	private Set<String> uploadedFiles(HttpSession session) {
		synchronized (session) {
			Set<String> uploaded = (Set<String>) session.getAttribute(UPLOADED);
			if(uploaded == null) {
				uploaded = Collections.synchronizedSet(new HashSet<String>());
				session.setAttribute(UPLOADED, uploaded);
			}
			return uploaded;
		}
	}

	private String getFolder() {
		return new SimpleDateFormat("yyyy/MM/dd").format(new Date());
	}
}
