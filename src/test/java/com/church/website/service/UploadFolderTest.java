package com.church.website.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class UploadFolderTest {

    @TempDir
    Path dir;

    @AfterEach
    void clear() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private void finishTx(int status) {
        TransactionSynchronizationManager.getSynchronizations().forEach(s -> s.afterCompletion(status));
    }

    @Test
    void 커밋되면_옛_파일만_지운다() throws Exception {
        Path oldFile = Files.createFile(dir.resolve("old.jpg"));
        Path newFile = Files.createFile(dir.resolve("new.jpg"));
        UploadFolder files = UploadFolder.images(dir.toString(), "/uploads/people/");

        TransactionSynchronizationManager.initSynchronization();
        files.replaceAfterTx("/uploads/people/old.jpg", "/uploads/people/new.jpg");
        assertThat(oldFile).exists(); // 커밋 전에는 지우지 않는다

        finishTx(TransactionSynchronization.STATUS_COMMITTED);
        assertThat(oldFile).doesNotExist();
        assertThat(newFile).exists();
    }

    @Test
    void 롤백되면_옛_파일은_남기고_새로_올린_파일을_지운다() throws Exception {
        Path oldFile = Files.createFile(dir.resolve("old.jpg"));
        Path newFile = Files.createFile(dir.resolve("new.jpg"));
        UploadFolder files = UploadFolder.images(dir.toString(), "/uploads/people/");

        TransactionSynchronizationManager.initSynchronization();
        files.replaceAfterTx("/uploads/people/old.jpg", "/uploads/people/new.jpg");
        finishTx(TransactionSynchronization.STATUS_ROLLED_BACK);

        assertThat(oldFile).exists();
        assertThat(newFile).doesNotExist();
    }

    @Test
    void 같은_파일을_그대로_쓰면_지우지_않는다() throws Exception {
        Path kept = Files.createFile(dir.resolve("kept.mp4"));
        UploadFolder files = UploadFolder.images(dir.toString(), "/uploads/sermon/");

        files.replaceAfterTx("/uploads/sermon/kept.mp4", "/uploads/sermon/kept.mp4");

        assertThat(kept).exists();
    }
}
