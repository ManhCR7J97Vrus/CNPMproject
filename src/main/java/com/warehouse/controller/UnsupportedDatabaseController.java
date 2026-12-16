package com.warehouse.controller;

import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("dev")
public class UnsupportedDatabaseController {
    private static final Map<String, String> ERROR = Map.of(
            "code", "NOT_IMPLEMENTED",
            "message", "Chức năng này chưa được bật vì backupdata.sql chưa có đủ bảng hoặc cột tương ứng.");

    @RequestMapping(
            path = {
                    "/api/v1/stocktakes", "/api/v1/stocktakes/**",
                    "/api/v1/support", "/api/v1/support/**",
                    "/api/v1/products/storage-profiles", "/api/v1/products/storage-profiles/**",
                    "/api/v1/products/priorities"
            },
            method = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.PATCH,
                    RequestMethod.DELETE})
    public ResponseEntity<Map<String, Object>> unsupported() {
        Map<String, Object> body = Map.of("error", ERROR);
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(body);
    }
}
