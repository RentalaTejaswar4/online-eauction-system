package com.eauction.service;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eauction.dto.AuctionRequest;
import com.eauction.dto.AuctionResponse;
import com.eauction.entity.Auction;
import com.eauction.entity.AuctionStatus;
import com.eauction.entity.Category;
import com.eauction.entity.User;
import com.eauction.exception.ResourceNotFoundException;
import com.eauction.repository.AuctionRepository;
import com.eauction.repository.BidRepository;
import com.eauction.repository.CategoryRepository;

@Service
@Transactional
public class AuctionService {

    private final AuctionRepository auctionRepository;
    private final CategoryRepository categoryRepository;
    private final BidRepository bidRepository;

    public AuctionService(AuctionRepository auctionRepository,
            CategoryRepository categoryRepository,
            BidRepository bidRepository) {
        this.auctionRepository = auctionRepository;
        this.categoryRepository = categoryRepository;
        this.bidRepository = bidRepository;
    }

    public AuctionResponse create(AuctionRequest request, User seller) {
        Category category = getCategory(request.categoryId());
        Auction auction = Auction.create();
        applyRequest(auction, request, category);
        auction.setSeller(seller);
        auction.setStatus(request.startTime().isAfter(Instant.now())
                ? AuctionStatus.UPCOMING
                : AuctionStatus.ACTIVE);
        auction.setApproved(false);
        return toResponse(auctionRepository.save(auction));
    }

    @Transactional(readOnly = true)
    public AuctionResponse getById(Long auctionId) {
        Auction auction = auctionRepository.findDetailedById(auctionId)
                .orElseThrow(() -> new ResourceNotFoundException("Auction not found: " + auctionId));
        return toResponse(auction);
    }

    @Transactional(readOnly = true)
    public Page<AuctionResponse> search(String search, Long categoryId, AuctionStatus status, Pageable pageable) {
        String normalizedSearch = search == null || search.isBlank() ? null : search.trim();
        return auctionRepository.searchApprovedAuctions(status, categoryId, normalizedSearch, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<AuctionResponse> getSellerAuctions(Long sellerId, Pageable pageable) {
        return auctionRepository.findBySellerId(sellerId, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<AuctionResponse> getAllForAdmin(Pageable pageable) {
        return auctionRepository.findAllByOrderByCreatedAtDesc(pageable).map(this::toResponse);
    }

    public AuctionResponse setApproval(Long auctionId, boolean approved) {
        Auction auction = getAuction(auctionId);
        auction.setApproved(approved);
        if (!approved) {
            auction.setStatus(AuctionStatus.CANCELLED);
        } else if (auction.getStatus() == AuctionStatus.CANCELLED
                && Instant.now().isBefore(auction.getEndTime())) {
            auction.setStatus(Instant.now().isBefore(auction.getStartTime())
                    ? AuctionStatus.UPCOMING
                    : AuctionStatus.ACTIVE);
        }
        return toResponse(auction);
    }

    public void adminCancel(Long auctionId) {
        Auction auction = getAuction(auctionId);
        auction.setStatus(AuctionStatus.CANCELLED);
    }

    public AuctionResponse update(Long auctionId, AuctionRequest request, User seller) {
        Auction auction = getAuction(auctionId);
        ensureOwner(auction, seller);
        if (auction.getStatus() != AuctionStatus.UPCOMING || !Instant.now().isBefore(auction.getStartTime())) {
            throw new IllegalStateException("Only auctions that have not started can be updated");
        }
        applyRequest(auction, request, getCategory(request.categoryId()));
        auction.setApproved(false);
        return toResponse(auctionRepository.save(auction));
    }

    public void delete(Long auctionId, User seller) {
        Auction auction = getAuction(auctionId);
        ensureOwner(auction, seller);
        if (auction.getStatus() != AuctionStatus.UPCOMING || !Instant.now().isBefore(auction.getStartTime())) {
            throw new IllegalStateException("Only auctions that have not started can be cancelled");
        }
        auction.setStatus(AuctionStatus.CANCELLED);
    }

    private void applyRequest(Auction auction, AuctionRequest request, Category category) {
        auction.setTitle(request.title().trim());
        auction.setDescription(request.description().trim());
        auction.setImageUrl(request.imageUrl());
        auction.setStartingPrice(request.startingPrice());
        auction.setMinimumBidIncrement(request.minimumBidIncrement());
        auction.setStartTime(request.startTime());
        auction.setEndTime(request.endTime());
        auction.setCategory(category);
    }

    private Category getCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .filter(Category::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Active category not found: " + categoryId));
    }

    private Auction getAuction(Long auctionId) {
        return auctionRepository.findById(auctionId)
                .orElseThrow(() -> new ResourceNotFoundException("Auction not found: " + auctionId));
    }

    private void ensureOwner(Auction auction, User seller) {
        if (!auction.getSeller().getId().equals(seller.getId())) {
            throw new org.springframework.security.access.AccessDeniedException("You do not own this auction");
        }
    }

    private AuctionResponse toResponse(Auction auction) {
        Optional<com.eauction.entity.Bid> highestBid = bidRepository.findTopByAuctionIdOrderByAmountDescPlacedAtAsc(auction.getId());
        User winner = auction.getWinner();
        return new AuctionResponse(
                auction.getId(), auction.getTitle(), auction.getDescription(), auction.getImageUrl(),
                auction.getStartingPrice(), auction.getMinimumBidIncrement(), highestBid.map(com.eauction.entity.Bid::getAmount).orElse(null),
                bidRepository.countByAuctionId(auction.getId()), auction.getStartTime(), auction.getEndTime(),
                auction.getStatus(), auction.isApproved(), auction.getSeller().getId(), auction.getSeller().getUsername(),
                auction.getCategory().getId(), auction.getCategory().getName(),
                winner == null ? null : winner.getId(), winner == null ? null : winner.getUsername(), auction.getCreatedAt());
    }
}
