package com.example.coursesys.controller;

import com.example.coursesys.common.api.ApiResponse;
import com.example.coursesys.common.api.ErrorCode;
import com.example.coursesys.common.exception.BusinessException;
import com.example.coursesys.dto.request.SubmitBidRequest;
import com.example.coursesys.dto.request.UpdateBidRequest;
import com.example.coursesys.dto.response.BidResponse;
import com.example.coursesys.dto.response.BidView;
import com.example.coursesys.dto.response.BidWithdrawResponse;
import com.example.coursesys.dto.response.EnrollmentView;
import com.example.coursesys.dto.response.EnrollmentWithdrawResponse;
import com.example.coursesys.dto.response.GrabResponse;
import com.example.coursesys.dto.response.ScheduleItemView;
import com.example.coursesys.dto.response.SelectionOverviewResponse;
import com.example.coursesys.entity.TeachingClass;
import com.example.coursesys.security.LoginUser;
import com.example.coursesys.service.concurrency.EnrollmentService;
import com.example.coursesys.service.concurrency.GrabService;
import com.example.coursesys.service.selection.BidService;
import com.example.coursesys.service.selection.SelectionQueryService;
import com.example.coursesys.service.selection.StudentIdentityService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/student")
@RequiredArgsConstructor
public class StudentSelectionController {

    private final BidService bidService;
    private final SelectionQueryService selectionQueryService;
    private final GrabService grabService;
    private final EnrollmentService enrollmentService;
    private final StudentIdentityService studentIdentityService;

    @GetMapping("/selection")
    public ApiResponse<SelectionOverviewResponse> select(
            @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.ok(selectionQueryService.select(studentId(loginUser)));
    }

    @GetMapping("/classes")
    public ApiResponse<List<TeachingClass>> getClasses() {
        return ApiResponse.ok(selectionQueryService.getClasses());
    }

    @GetMapping("/classes/{classId}")
    public ApiResponse<TeachingClass> getClass(@PathVariable long classId) {
        return ApiResponse.ok(selectionQueryService.getClassById(classId));
    }

    @GetMapping("/bids")
    public ApiResponse<List<BidView>> getBids(@RequestParam int roundNo,
                                              @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.ok(bidService.listBids(studentId(loginUser), roundNo));
    }

    @PostMapping("/bids")
    public ApiResponse<BidResponse> submitBid(@RequestBody SubmitBidRequest request,
                                              @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.ok(bidService.submitBid(studentId(loginUser), request));
    }

    @PutMapping("/bids/{bidId}")
    public ApiResponse<BidResponse> updateBid(@PathVariable long bidId,
                                              @RequestBody UpdateBidRequest request,
                                              @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.ok(bidService.updateBid(studentId(loginUser), bidId, request));
    }

    @DeleteMapping("/bids/{bidId}")
    public ApiResponse<BidWithdrawResponse> withdrawBid(@PathVariable long bidId,
                                                        @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.ok(bidService.withdrawBid(studentId(loginUser), bidId));
    }

    @GetMapping("/results")
    public ApiResponse<List<BidView>> getResults(@RequestParam int roundNo,
                                                 @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.ok(bidService.listResults(studentId(loginUser), roundNo));
    }

    @PostMapping("/classes/{classId}/grab")
    public ApiResponse<GrabResponse> grab(@PathVariable long classId,
                                          @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.ok(grabService.grab(studentId(loginUser), classId));
    }

    @GetMapping("/enrollments")
    public ApiResponse<List<EnrollmentView>> listEnrollments(
            @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.ok(enrollmentService.listEnrollments(studentId(loginUser)));
    }

    @DeleteMapping("/enrollments/{enrollmentId}")
    public ApiResponse<EnrollmentWithdrawResponse> withdrawEnrollment(
            @PathVariable long enrollmentId,
            @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.ok(enrollmentService.withdraw(studentId(loginUser), enrollmentId));
    }

    @GetMapping("/schedule")
    public ApiResponse<List<ScheduleItemView>> schedule(
            @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.ok(enrollmentService.listSchedule(studentId(loginUser)));
    }

    private long studentId(LoginUser loginUser) {
        if (loginUser == null || loginUser.getUserId() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return studentIdentityService.requireStudentId(loginUser.getUserId());
    }
}
