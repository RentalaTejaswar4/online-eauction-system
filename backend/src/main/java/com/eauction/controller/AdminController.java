package com.eauction.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.eauction.dto.AuctionResponse;
import com.eauction.dto.AdminUpdateUserRequest;
import com.eauction.dto.BidResponse;
import com.eauction.dto.MessageResponse;
import com.eauction.dto.UserResponse;
import com.eauction.entity.AuctionStatus;
import com.eauction.entity.User;
import com.eauction.service.AuctionService;
import com.eauction.service.BidService;
import com.eauction.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserService userService;
    private final AuctionService auctionService;
    private final BidService bidService;

    public AdminController(UserService userService, AuctionService auctionService, BidService bidService) {
        this.userService = userService;
        this.auctionService = auctionService;
        this.bidService = bidService;
    }

    @GetMapping("/users")
    public List<UserResponse> getUsers() {
        return userService.getAllUsers();
    }

    @PutMapping("/users/{userId}")
    public UserResponse updateUser(@PathVariable Long userId,
            @Valid @RequestBody AdminUpdateUserRequest request,
            @AuthenticationPrincipal User administrator) {
        return userService.adminUpdate(userId, request, administrator);
    }

    @PutMapping("/users/{userId}/status")
    public UserResponse setUserStatus(@PathVariable Long userId, @RequestParam boolean active,
            @AuthenticationPrincipal User administrator) {
        return userService.setStatus(userId, active, administrator);
    }

    @PostMapping("/users/{userId}/password-reset")
    public MessageResponse sendPasswordResetLink(@PathVariable Long userId) {
        return userService.sendPasswordResetLink(userId);
    }

    @DeleteMapping("/users/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable Long userId, @AuthenticationPrincipal User administrator) {
        userService.delete(userId, administrator);
    }

    @GetMapping("/auctions")
    public Page<AuctionResponse> getAuctions(Pageable pageable) {
        return auctionService.getAllForAdmin(pageable);
    }

    @PutMapping("/auctions/{auctionId}/approve")
    public AuctionResponse approveAuction(@PathVariable Long auctionId, @RequestParam boolean approved) {
        return auctionService.setApproval(auctionId, approved);
    }

    @PutMapping("/auctions/approve-all")
    public MessageResponse approveAllAuctions() {
        int approvedCount = auctionService.adminApprovePendingAuctions();
        return new MessageResponse("Approved " + approvedCount + " pending auctions.");
    }

    @DeleteMapping("/auctions/{auctionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAuction(@PathVariable Long auctionId) {
        auctionService.adminDeleteAuction(auctionId);
    }

    @DeleteMapping("/auctions/terminate-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void terminateAllAuctions() {
        auctionService.adminTerminateAll();
    }

    @DeleteMapping("/auctions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAllAuctions() {
        auctionService.adminDeleteAll();
    }

    @GetMapping("/bids")
    public List<BidResponse> getBids() {
        return bidService.getAllBidsForAdmin();
    }

    @DeleteMapping("/bids/{bidId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBid(@PathVariable Long bidId) {
        bidService.deleteBid(bidId);
    }
}
