package com.slopandfries.backend.controller;

import com.slopandfries.backend.dto.RegionDto;
import com.slopandfries.backend.service.RegionCatalog;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RegionController {

    @GetMapping("/api/regions")
    public List<RegionDto> all() {
        return RegionCatalog.all();
    }
}
