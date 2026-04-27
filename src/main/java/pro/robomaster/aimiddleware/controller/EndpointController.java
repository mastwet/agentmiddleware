package pro.robomaster.aimiddleware.controller;

import pro.robomaster.aimiddleware.common.Result;
import pro.robomaster.aimiddleware.common.ResultCode;
import pro.robomaster.aimiddleware.dto.EndpointDTO;
import pro.robomaster.aimiddleware.dto.EndpointPreviewResult;
import pro.robomaster.aimiddleware.safety.SqlSafetyResult;
import pro.robomaster.aimiddleware.service.EndpointService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Endpoint configuration controller
 *
 * @author mastwet@undifine foundation
 */
@Tag(name = "Endpoint Management", description = "API endpoint configuration APIs")
@RestController
@RequestMapping("/api/endpoint")
public class EndpointController {

    @Autowired
    private EndpointService endpointService;

    /**
     * Add new endpoint
     */
    @Operation(summary = "Add new endpoint")
    @PostMapping
    public Result<EndpointDTO> addEndpoint(@RequestBody EndpointDTO dto) {
        EndpointDTO result = endpointService.addEndpoint(dto);
        return Result.success("Endpoint created successfully", result);
    }

    /**
     * Update endpoint
     */
    @Operation(summary = "Update endpoint")
    @PutMapping("/{id}")
    public Result<EndpointDTO> updateEndpoint(
            @Parameter(description = "Endpoint ID") @PathVariable Long id,
            @RequestBody EndpointDTO dto) {
        EndpointDTO result = endpointService.updateEndpoint(id, dto);
        return Result.success("Endpoint updated successfully", result);
    }

    /**
     * Delete endpoint
     */
    @Operation(summary = "Delete endpoint")
    @DeleteMapping("/{id}")
    public Result<String> deleteEndpoint(
            @Parameter(description = "Endpoint ID") @PathVariable Long id) {
        endpointService.deleteEndpoint(id);
        return Result.success("Endpoint deleted successfully");
    }

    /**
     * List all endpoints with optional datasource filter
     */
    @Operation(summary = "List all endpoints")
    @GetMapping("/list")
    public Result<Map<String, Object>> listEndpoints(
            @Parameter(description = "Datasource ID (optional)") @RequestParam(required = false) Long datasourceId) {
        List<EndpointDTO> endpoints = endpointService.listEndpoints(datasourceId);
        Map<String, Object> result = new HashMap<>();
        result.put("endpoints", endpoints);
        result.put("total", endpoints.size());
        return Result.success(result);
    }

    /**
     * Get endpoint detail by ID
     */
    @Operation(summary = "Get endpoint detail")
    @GetMapping("/{id}")
    public Result<EndpointDTO> getEndpoint(
            @Parameter(description = "Endpoint ID") @PathVariable Long id) {
        EndpointDTO endpoint = endpointService.getEndpoint(id);
        return Result.success(endpoint);
    }

    /**
     * Preview endpoint SQL execution result
     */
    @Operation(summary = "Preview endpoint SQL result")
    @PostMapping("/{id}/preview")
    public Result<EndpointPreviewResult> previewEndpoint(
            @Parameter(description = "Endpoint ID") @PathVariable Long id) {
        EndpointPreviewResult preview = endpointService.previewEndpoint(id);
        return Result.success(preview);
    }

    /**
     * Validate SQL syntax
     */
    @Operation(summary = "Validate SQL syntax")
    @PostMapping("/validate-sql")
    public Result<Map<String, Object>> validateSql(@RequestBody Map<String, String> request) {
        String sql = request.get("sql");
        if (sql == null || sql.trim().isEmpty()) {
            return Result.fail("SQL content is required");
        }
        
        SqlSafetyResult result = endpointService.validateSql(sql);
        
        Map<String, Object> response = new HashMap<>();
        response.put("valid", result.isValid());
        response.put("tableName", result.getTableName());
        response.put("whereClause", result.getWhereClause());
        response.put("selectColumns", result.getSelectColumns());
        response.put("selectAll", result.isSelectAll());
        
        if (!result.isValid()) {
            response.put("errorMessage", result.getErrorMessage());
            return Result.fail(ResultCode.SQL_VALIDATION_FAILED.getCode(), 
                    result.getErrorMessage());
        }
        
        return Result.success("SQL validation passed", response);
    }
}
