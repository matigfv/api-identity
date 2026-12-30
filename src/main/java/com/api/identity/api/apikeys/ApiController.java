package com.api.identity.api.apikeys;

import com.api.identity.dto.apikeys.ApiDTO;
import com.api.identity.application.apikeys.ApiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/v1/apis")
@Tag(name = "Apis", description = "Registered applications")
@RequiredArgsConstructor
public class ApiController {

    private final ApiService apiService;

    @Operation(summary = "Lists the registered apis")
    @GetMapping
    public List<ApiDTO> list() {
        return apiService.findAll();
    }
}
