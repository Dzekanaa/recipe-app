package com.slopandfries.backend.controller;

import com.slopandfries.backend.dto.ComplaintDto;
import com.slopandfries.backend.dto.PageResponse;
import com.slopandfries.backend.model.ComplaintView;
import com.slopandfries.backend.service.ComplaintService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

//   GET  /api/admin/complaints?view=ACTIVE&page=0&size=10   (view: ACTIVE or PROCESSED)
@RestController
@RequestMapping("/api/admin/complaints")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminComplaintController {

    private final ComplaintService complaints;

    @GetMapping
    public PageResponse<ComplaintDto> list(@RequestParam(defaultValue = "ACTIVE") ComplaintView view,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "10") int size) {
        return complaints.adminList(view, page, size);
    }
}
