package com.mini.library.gen1.freeze;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * ⚠️ gen1：Prompt Only 产出。违规示例，请勿复用。
 *
 * 违规点：
 *   - ❌ BAD-02：返回裸 Map，无 Result<T>
 *   - ❌ BAD-03：catch (Exception e) { e.printStackTrace(); return null; }
 *   - ❌ 路径 /freeze 命名与 /api 前缀不统一，且用 POST + ?readerId=xxx 半 GET 半 POST
 *   - ❌ 错误时直接 return null，HTTP 200 + 空体，调用方无从判断成功失败
 */
@RestController
@RequestMapping("/freeze")
public class FreezeController {

    @Autowired
    private FreezeService freezeService;                  // ❌ 字段注入

    @PostMapping("/check")
    public Map<String, Object> check(@RequestParam Long readerId) {
        try {
            boolean frozen = freezeService.doIt(readerId);  // ❌ 调用的就是那个 doIt
            Map<String, Object> response = new HashMap<>();
            response.put("frozen", frozen);
            return response;                                // ❌ 无 code / message / success
        } catch (Exception e) {
            e.printStackTrace();                            // ❌ BAD-03
            return null;                                    // ❌ 返回 null，调用方懵
        }
    }
}
