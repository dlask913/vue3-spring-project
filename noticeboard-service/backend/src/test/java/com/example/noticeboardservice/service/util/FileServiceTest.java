package com.example.noticeboardservice.service.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class FileServiceTest {

    @Test
    @DisplayName("저장 폴더가 없어도 만들어서 파일을 저장한다.")
    void uploadFileCreatesDirectory(@TempDir Path root) {
        Path location = root.resolve("product");
        MockMultipartFile image = new MockMultipartFile("productImg", "a.png", "image/png", new byte[]{1, 2, 3});

        String savedName = new FileService().uploadFile(location.toString(), image);

        assertThat(location.resolve(savedName)).hasBinaryContent(new byte[]{1, 2, 3});
    }
}
