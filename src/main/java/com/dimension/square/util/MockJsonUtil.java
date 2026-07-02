package com.dimension.square.util;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.File;
import java.util.Collections;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

/**
 * Mock JSON 数据读取工具
 */
@Slf4j
public class MockJsonUtil {

    private static final String MOCK_DIR = System.getProperty("user.dir").replace("backend", "") + "mock" + File.separator;

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    /**
     * 读取 mock 文件的 data 节点并转换为指定类型
     */
    public static <T> T readData(String filename, Class<T> clazz) {
        try {
            File file = new File(MOCK_DIR + filename);
            JsonNode root = OBJECT_MAPPER.readTree(file);
            JsonNode data = root.path("data");
            if (data.isMissingNode() || data.isNull()) {
                return clazz.getDeclaredConstructor().newInstance();
            }
            return OBJECT_MAPPER.treeToValue(data, clazz);
        } catch (Exception e) {
            log.warn("读取 mock 文件失败: {} - {}", filename, e.getMessage());
            try {
                return clazz.getDeclaredConstructor().newInstance();
            } catch (Exception ex) {
                return null;
            }
        }
    }

    /**
     * 读取 mock 文件的 data.list 节点并转换为列表
     */
    public static <T> List<T> readList(String filename, Class<T> clazz) {
        try {
            File file = new File(MOCK_DIR + filename);
            JsonNode root = OBJECT_MAPPER.readTree(file);
            JsonNode list = root.path("data").path("list");
            if (list.isMissingNode() || list.isNull() || !list.isArray()) {
                return Collections.emptyList();
            }
            return OBJECT_MAPPER.readerForListOf(clazz).readValue(list);
        } catch (Exception e) {
            log.warn("读取 mock 列表失败: {} - {}", filename, e.getMessage());
            return Collections.emptyList();
        }
    }
}
