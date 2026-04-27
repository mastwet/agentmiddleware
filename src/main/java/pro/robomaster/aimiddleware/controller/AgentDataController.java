package pro.robomaster.aimiddleware.controller;

import pro.robomaster.aimiddleware.common.Result;
import pro.robomaster.aimiddleware.common.ResultCode;
import pro.robomaster.aimiddleware.service.AgentQueryService;
import pro.robomaster.aimiddleware.service.RateLimiterService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Exposes read-only agent data APIs with per-endpoint rate limiting.
 */
@RestController
@RequestMapping("/api/v1")
public class AgentDataController {

    private final AgentQueryService agentQueryService;
    private final RateLimiterService rateLimiterService;

    public AgentDataController(AgentQueryService agentQueryService, RateLimiterService rateLimiterService) {
        this.agentQueryService = agentQueryService;
        this.rateLimiterService = rateLimiterService;
    }

    private boolean isIpAllowed(String ip) {
        if (ip == null) return false;
        if (ip.startsWith("10.")) return true;
        if (ip.startsWith("192.168.")) return true;
        if (ip.startsWith("172.")) {
            String[] parts = ip.split("\\.");
            if (parts.length >= 2) {
                try {
                    int second = Integer.parseInt(parts[1]);
                    return second >= 16 && second <= 31;
                } catch (NumberFormatException ignore) {
                }
            }
        }
        return false;
    }

    @GetMapping("/data/{endpointCode}")
    public ResponseEntity<Object> getData(HttpServletRequest request, @PathVariable String endpointCode) {
        String clientIp = request.getRemoteAddr();
        if (!isIpAllowed(clientIp)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Result.fail("拒绝访问：仅限内部网络"));
        }
        if (!rateLimiterService.tryAcquire(endpointCode)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header("Retry-After", String.valueOf(60))
                    .body(Result.fail(ResultCode.RATE_LIMIT_EXCEEDED));
        }

        Object meta = agentQueryService.queryEndpointMeta(endpointCode);
        if (meta == null) {
            // 端点元信息不存在，视为端点不存在
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Result.fail(ResultCode.ENDPOINT_NOT_FOUND));
        }

        Object data = agentQueryService.queryEndpointData(endpointCode);
        if (data == null) {
            return ResponseEntity.status(500)
                    .body(Result.fail(ResultCode.ENDPOINT_DATA_NOT_READY));
        }

        return ResponseEntity.ok(Result.success(data));
    }

    @GetMapping("/data/{endpointCode}/meta")
    public ResponseEntity<Object> getDataMeta(HttpServletRequest request, @PathVariable String endpointCode) {
        String clientIp = request.getRemoteAddr();
        if (!isIpAllowed(clientIp)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Result.fail("拒绝访问：仅限内部网络"));
        }
        if (!rateLimiterService.tryAcquire(endpointCode)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header("Retry-After", String.valueOf(60))
                    .body(Result.fail(ResultCode.RATE_LIMIT_EXCEEDED));
        }

        Object meta = agentQueryService.queryEndpointMeta(endpointCode);
        if (meta == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Result.fail(ResultCode.ENDPOINT_NOT_FOUND));
        }
        return ResponseEntity.ok(Result.success(meta));
    }
}
