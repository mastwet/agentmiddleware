package pro.robomaster.aimiddleware.controller;

import pro.robomaster.aimiddleware.common.Result;
import pro.robomaster.aimiddleware.dto.DatasourceDTO;
import pro.robomaster.aimiddleware.dto.DatasourceTestResult;
import pro.robomaster.aimiddleware.service.DatasourceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Datasource management controller
 */
@Tag(name = "Datasource Management", description = "Multi-datasource management APIs")
@RestController
@RequestMapping("/api/datasource")
public class DatasourceController {

    @Autowired
    private DatasourceService datasourceService;

    @Operation(summary = "Add a new datasource")
    @PostMapping
    public Result<DatasourceDTO> addDatasource(
            @Validated @RequestBody DatasourceDTO dto) {
        return datasourceService.addDatasource(dto);
    }

    @Operation(summary = "Update an existing datasource")
    @PutMapping("/{id}")
    public Result<DatasourceDTO> updateDatasource(
            @Parameter(description = "Datasource ID") @PathVariable Long id,
            @Validated @RequestBody DatasourceDTO dto) {
        return datasourceService.updateDatasource(id, dto);
    }

    @Operation(summary = "Delete a datasource")
    @DeleteMapping("/{id}")
    public Result<Void> deleteDatasource(
            @Parameter(description = "Datasource ID") @PathVariable Long id) {
        return datasourceService.deleteDatasource(id);
    }

    @Operation(summary = "List all datasources")
    @GetMapping("/list")
    public Result<List<DatasourceDTO>> listDatasources() {
        return datasourceService.listDatasources();
    }

    @Operation(summary = "Get datasource detail")
    @GetMapping("/{id}")
    public Result<DatasourceDTO> getDatasource(
            @Parameter(description = "Datasource ID") @PathVariable Long id) {
        return datasourceService.getDatasource(id);
    }

    @Operation(summary = "Test datasource connection")
    @GetMapping("/{id}/test")
    public Result<DatasourceTestResult> testConnection(
            @Parameter(description = "Datasource ID") @PathVariable Long id) {
        return datasourceService.testConnection(id);
    }

    @Operation(summary = "Get all tables from a datasource")
    @GetMapping("/{id}/tables")
    public Result<List<String>> getTables(
            @Parameter(description = "Datasource ID") @PathVariable Long id) {
        return datasourceService.getTables(id);
    }

    @Operation(summary = "Get all columns for a specific table")
    @GetMapping("/{id}/table/{tableName}/columns")
    public Result<List<Map<String, Object>>> getColumns(
            @Parameter(description = "Datasource ID") @PathVariable Long id,
            @Parameter(description = "Table name") @PathVariable String tableName) {
        return datasourceService.getColumns(id, tableName);
    }
}
