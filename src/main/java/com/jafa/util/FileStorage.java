package com.jafa.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * 업로드 파일의 저장 위치와 경로 검사를 한 곳에서 처리한다.
 * 브라우저가 보낸 경로에 ../ 등이 섞여 있어도 저장 폴더 밖으로 나갈 수 없다.
 */
public final class FileStorage {

	// 저장 폴더 : 환경변수 LIBRARY_STORAGE > 윈도우 C:/storage > 리눅스(Docker) /storage
	private static final Path ROOT = findRoot();
	public static final Path BOARD = ROOT.resolve("board");
	public static final Path BOOK = ROOT.resolve("book");

	// 브라우저 화면에 바로 띄워도 되는 이미지 (svg, html은 스크립트가 실행될 수 있어 제외)
	private static final List<String> IMAGE_TYPES = Arrays.asList("jpg", "jpeg", "png", "gif", "bmp");

	private FileStorage() {}

	private static Path findRoot() {
		String custom = System.getenv("LIBRARY_STORAGE");
		if(custom != null && !custom.trim().isEmpty()) {
			return Paths.get(custom.trim()).toAbsolutePath().normalize();
		}
		boolean windows = System.getProperty("os.name").toLowerCase().contains("win");
		return Paths.get(windows ? "C:/storage" : "/storage").toAbsolutePath().normalize();
	}

	// base 폴더 안의 경로만 돌려준다. 밖으로 나가는 경로면 IllegalArgumentException
	public static Path resolve(Path base, String relativePath) {
		if(relativePath == null || relativePath.trim().isEmpty()) {
			throw new IllegalArgumentException("파일 경로가 없습니다.");
		}
		// 잘못된 문자가 있으면 InvalidPathException(IllegalArgumentException의 자식)이 발생
		Path path = base.resolve(relativePath).normalize();
		if(!path.startsWith(base) || path.equals(base)) {
			throw new IllegalArgumentException("허용되지 않은 파일 경로입니다.");
		}
		return path;
	}

	// 우리가 만든 형식(yyyy/MM/dd, UUID, 경로가 없는 파일명)인지 검사
	public static boolean isValidAttach(String uploadPath, String uuid, String fileName) {
		if(uploadPath == null || uuid == null || fileName == null) return false;
		return uploadPath.matches("\\d{4}/\\d{2}/\\d{2}")
				&& uuid.matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")
				&& !fileName.isEmpty()
				&& fileName.equals(cleanFileName(fileName));
	}

	// 원본 파일과 섬네일 삭제
	public static void delete(Path base, String uploadPath, String uuid, String fileName) {
		if(!isValidAttach(uploadPath, uuid, fileName)) return;
		try {
			Files.deleteIfExists(resolve(base, uploadPath + "/" + uuid + "_" + fileName));
			Files.deleteIfExists(resolve(base, uploadPath + "/s_" + uuid + "_" + fileName));
		} catch (IOException | IllegalArgumentException e) {
			e.printStackTrace();
		}
	}

	// C:\\폴더\\a.png 처럼 경로가 붙어 오는 경우 파일명만 남긴다
	public static String cleanFileName(String fileName) {
		if(fileName == null) return "file";
		String name = fileName.substring(Math.max(fileName.lastIndexOf('/'), fileName.lastIndexOf('\\')) + 1);
		name = name.replaceAll("[\\p{Cntrl}:*?\"<>|]", "_").trim();
		return name.isEmpty() || name.equals(".") || name.equals("..") ? "file" : name;
	}

	public static boolean isImage(String fileName) {
		String ext = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
		return IMAGE_TYPES.contains(ext);
	}

	public static String newUuid() {
		return UUID.randomUUID().toString();
	}
}
