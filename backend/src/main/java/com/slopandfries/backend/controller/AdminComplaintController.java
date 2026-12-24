package com.slopandfries.backend.controller;

import com.slopandfries.backend.dto.AcceptComplaintRequest;
import com.slopandfries.backend.dto.ComplaintDto;
import com.slopandfries.backend.dto.PageResponse;
import com.slopandfries.backend.dto.RejectComplaintRequest;
import com.slopandfries.backend.model.ComplaintView;
import com.slopandfries.backend.service.ComplaintService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

//   GET  /api/admin/complaints?view=ACTIVE&search=&sort=date&direction=desc&page=0&size=10
//        view: ACTIVE or PROCESSED, sort: date, recipe, reporter, reason or status
//   GET  /api/admin/complaints/{id}
//   POST /api/admin/complaints/{id}/accept   { "removeContent": true }
//   POST /api/admin/complaints/{id}/reject   { "reason": "..." }
// Only NEW reports can be accepted or rejected (409 otherwise).
@RestController
@RequestMapping("/api/admin/complaints")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminComplaintController {

    private final ComplaintService complaints;

    @GetMapping
    public PageResponse<ComplaintDto> list(@RequestParam(defaultValue = "ACTIVE") ComplaintView view,
                                           @RequestParam(defaultValue = "") String search,
                                           @RequestParam(defaultValue = "date") String sort,
                                           @RequestParam(defaultValue = "desc") String direction,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "10") int size) {
        return complaints.adminList(view, search, sort, "asc".equalsIgnoreCase(direction), page, size);
    }

    @GetMapping("/{id}")
    public ComplaintDto get(@PathVariable Long id) {
        return complaints.adminGet(id);
    }

    @PostMapping("/{id}/accept")
    public ComplaintDto accept(@PathVariable Long id,
                               @RequestBody(required = false) AcceptComplaintRequest body) {
        return complaints.accept(id, body != null && body.removeContent());
    }

    @PostMapping("/{id}/reject")
    public ComplaintDto reject(@PathVariable Long id, @Valid @RequestBody RejectComplaintRequest body) {
        return complaints.reject(id, body.reason());
    }
}
