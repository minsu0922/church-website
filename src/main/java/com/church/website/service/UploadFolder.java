package com.church.website.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * 업로드 폴더 하나에 파일을 저장하고 지운다. 사역사진·사람 사진·설교 영상이 같이 쓴다.
 * 트랜잭션 안에서 지울 파일은 {@link #replaceAfterTx}로 커밋이 끝난 뒤에 지운다.
 * 커밋 전에 지우면 DB가 롤백됐을 때 DB가 이미 사라진 파일을 가리킨다.
 */
@Slf4j
final class UploadFolder {

    private static final Set<String> IMAGE_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".gif", ".webp");
    private static final Set<String> IMAGE_MIME_TYPES = Set.of("image/jpeg", "image/png", "image/gif", "image/webp");

    private final String dir;
    private final String urlPrefix;
    private final Set<String> extensions;
    private final Predicate<String> mimeAllowed;
    private final String mimeError;
    private final String extensionError;

    UploadFolder(String dir, String urlPrefix, Set<String> extensions, Predicate<String> mimeAllowed,
                 String mimeError, String extensionError) {
        this.dir = dir;
        this.urlPrefix = urlPrefix;
        this.extensions = extensions;
        this.mimeAllowed = mimeAllowed;
        this.mimeError = mimeError;
        this.extensionError = extensionError;
    }

    static UploadFolder images(String dir, String urlPrefix) {
        return new UploadFolder(dir, urlPrefix, IMAGE_EXTENSIONS, IMAGE_MIME_TYPES::contains,
                "허용되지 않는 파일 형식입니다. (허용: jpg, jpeg, png, gif, webp)", "허용되지 않는 파일 확장자입니다.");
    }

    /** 형식을 검사하고 무작위 이름으로 저장한 뒤 접근 주소를 돌려준다. 빈 파일이면 null. */
    String save(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) return null;

        // MIME 검사는 확장자만 jpg로 바꾼 실행 파일 같은 위장을 막는다
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase();
        if (!mimeAllowed.test(contentType)) throw new IllegalArgumentException(mimeError);

        String originalName = file.getOriginalFilename();
        String ext = (originalName != null && originalName.contains("."))
                ? originalName.substring(originalName.lastIndexOf(".")).toLowerCase() : "";
        if (!extensions.contains(ext)) throw new IllegalArgumentException(extensionError);

        Path folder = Paths.get(dir);
        Files.createDirectories(folder);
        String savedName = UUID.randomUUID().toString().replace("-", "") + ext;
        Path dest = folder.resolve(savedName);
        file.transferTo(dest.toFile());

        log.info("파일 저장: {}", dest);
        return urlPrefix + savedName;
    }

    /** 바로 지운다. 이 폴더 주소가 아니거나 폴더 밖을 가리키면(../ 등) 무시한다. */
    void delete(String url) {
        if (url == null || !url.startsWith(urlPrefix)) return;
        try {
            Path root = Paths.get(dir).toAbsolutePath().normalize();
            Path target = root.resolve(url.substring(urlPrefix.length())).normalize();
            if (!target.startsWith(root)) {
                log.warn("허용되지 않는 파일 경로 접근 차단: {}", url);
                return;
            }
            Files.deleteIfExists(target);
            log.info("파일 삭제: {}", target);
        } catch (IOException e) {
            log.warn("파일 삭제 실패: {}", url, e);
        }
    }

    /**
     * 커밋되면 oldUrl을, 롤백되면 이번에 올린 newUrl을 지운다. 둘 다 null이어도 된다.
     * 트랜잭션 밖에서 부르면 커밋된 것으로 보고 oldUrl을 바로 지운다.
     */
    void replaceAfterTx(String oldUrl, String newUrl) {
        String toDelete = (oldUrl != null && oldUrl.equals(newUrl)) ? null : oldUrl;
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            delete(toDelete);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) delete(toDelete);
                else if (status == STATUS_ROLLED_BACK && newUrl != null && !newUrl.equals(oldUrl)) delete(newUrl);
            }
        });
    }
}
