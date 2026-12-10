package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// ❗ 新增：導入你的實際啟動類 LibraryApplication
import com.example.library.LibraryApplication;

// 修正：在 @SpringBootTest 中明確指定要載入的啟動類
@SpringBootTest(classes = LibraryApplication.class)
class DemoApplicationTests {

    @Test
    void contextLoads() {
        // 如果這個測試通過，代表 Spring 上下文已成功啟動
    }

}