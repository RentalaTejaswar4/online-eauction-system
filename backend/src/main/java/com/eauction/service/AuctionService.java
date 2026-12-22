package com.eauction.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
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
import com.eauction.repository.WatchlistRepository;

@Service
@Transactional
public class AuctionService {

    private final AuctionRepository auctionRepository;
    private final CategoryRepository categoryRepository;
    private final BidRepository bidRepository;
    private final WatchlistRepository watchlistRepository;

    public AuctionService(AuctionRepository auctionRepository,
            CategoryRepository categoryRepository,
            BidRepository bidRepository) {
        this(auctionRepository, categoryRepository, bidRepository, null);
    }

    @Autowired
    public AuctionService(AuctionRepository auctionRepository,
            CategoryRepository categoryRepository,
            BidRepository bidRepository,
            WatchlistRepository watchlistRepository) {
        this.auctionRepository = auctionRepository;
        this.categoryRepository = categoryRepository;
        this.bidRepository = bidRepository;
        this.watchlistRepository = watchlistRepository;
    }

    public AuctionResponse create(AuctionRequest request, User seller) {
        Category category = getCategory(request.categoryId());
        Auction auction = Auction.create();
        applyRequest(auction, request, category);
        auction.setSeller(seller);
        auction.setStatus(request.startTime().isAfter(Instant.now())
                ? AuctionStatus.UPCOMING
                : AuctionStatus.ACTIVE);
        auction.setApproved(true);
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

    public void createDemoAuctionsIfNeeded(User seller) {
        long totalAuctions = auctionRepository.count();
        final long minimumDemoAuctions = 6L;
        if (totalAuctions >= minimumDemoAuctions) {
            return;
        }

        List<Category> categories = categoryRepository.findAll();
        if (categories.isEmpty()) {
            return;
        }

        List<Auction> demoAuctions = new ArrayList<>();
        Instant now = Instant.now();
        for (int index = 0; index < categories.size() && demoAuctions.size() < minimumDemoAuctions - totalAuctions; index++) {
            Category category = categories.get(index);
            Auction auction = Auction.create();
            auction.setSeller(seller);
            auction.setCategory(category);
            auction.setTitle("Demo " + category.getName() + " Auction " + (index + 1));
            auction.setDescription("Sample auction created for " + seller.getUsername() + " to showcase the " + category.getName() + " catalog.");
            auction.setImageUrl("https://images.unsplash.com/photo-1493246507139-91e8fad9978e?auto=format&fit=crop&w=1200&q=80");
            auction.setStartingPrice(new BigDecimal("1000").add(BigDecimal.valueOf(index * 250L)));
            auction.setMinimumBidIncrement(new BigDecimal("50"));
            auction.setStartTime(now.minusSeconds(300));
            auction.setEndTime(now.plusSeconds((3L + index) * 86400L));
            auction.setStatus(AuctionStatus.ACTIVE);
            auction.setApproved(true);
            demoAuctions.add(auction);
        }

        if (!demoAuctions.isEmpty()) {
            auctionRepository.saveAll(demoAuctions);
        }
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

    public int adminApprovePendingAuctions() {
        List<Auction> pendingAuctions = auctionRepository.findByApprovedFalseAndStatusIn(
                List.of(AuctionStatus.ACTIVE, AuctionStatus.UPCOMING));
        pendingAuctions.forEach(auction -> auction.setApproved(true));
        auctionRepository.saveAll(pendingAuctions);
        return pendingAuctions.size();
    }

    public void adminCancel(Long auctionId) {
        Auction auction = getAuction(auctionId);
        auction.setStatus(AuctionStatus.CANCELLED);
    }

    public void adminDeleteAuction(Long auctionId) {
        Auction auction = getAuction(auctionId);
        deleteAuctionAndRelations(auction);
    }

    public void adminTerminateAll() {
        for (Auction auction : auctionRepository.findAll()) {
            if (auction.getStatus() != AuctionStatus.CANCELLED) {
                auction.setStatus(AuctionStatus.CANCELLED);
            }
        }
        auctionRepository.flush();
    }

    public void adminDeleteAll() {
        if (bidRepository != null) {
            bidRepository.deleteAllInBatch();
        }
        if (watchlistRepository != null) {
            watchlistRepository.deleteAllInBatch();
        }
        auctionRepository.deleteAllInBatch();
    }

    public AuctionResponse update(Long auctionId, AuctionRequest request, User seller) {
        Auction auction = getAuction(auctionId);
        ensureOwner(auction, seller);
        if (auction.getStatus() != AuctionStatus.UPCOMING || !Instant.now().isBefore(auction.getStartTime())) {
            throw new IllegalStateException("Only auctions that have not started can be updated");
        }
        String existingImageUrl = auction.getImageUrl();
        String existingDocumentUrl = auction.getDocumentUrl();
        applyRequest(auction, request, getCategory(request.categoryId()));
        if (request.imageUrl() == null) {
            auction.setImageUrl(existingImageUrl);
        }
        if (request.documentUrl() == null) {
            auction.setDocumentUrl(existingDocumentUrl);
        }
        auction.setApproved(true);
        return toResponse(auctionRepository.save(auction));
    }

    public void delete(Long auctionId, User seller) {
        Auction auction = getAuction(auctionId);
        ensureOwner(auction, seller);
        deleteAuctionAndRelations(auction);
    }

    private void deleteAuctionAndRelations(Auction auction) {
        bidRepository.deleteByAuctionId(auction.getId());
        if (watchlistRepository != null) {
            watchlistRepository.deleteByAuctionId(auction.getId());
        }
        auctionRepository.delete(auction);
    }

    private void applyRequest(Auction auction, AuctionRequest request, Category category) {
        auction.setTitle(request.title().trim());
        auction.setDescription(request.description().trim());
        auction.setImageUrl(request.imageUrl());
        auction.setDocumentUrl(request.documentUrl());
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
                auction.getDocumentUrl(),
                auction.getStartingPrice(), auction.getMinimumBidIncrement(), highestBid.map(com.eauction.entity.Bid::getAmount).orElse(null),
                bidRepository.countByAuctionId(auction.getId()), auction.getStartTime(), auction.getEndTime(),
                auction.getStatus(), auction.isApproved(), auction.getSeller().getId(), auction.getSeller().getUsername(),
                auction.getCategory().getId(), auction.getCategory().getName(),
                winner == null ? null : winner.getId(), winner == null ? null : winner.getUsername(), auction.getCreatedAt());
    }
}
