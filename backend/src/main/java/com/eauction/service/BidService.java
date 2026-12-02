package com.eauction.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eauction.dto.BidRequest;
import com.eauction.dto.BidResponse;
import com.eauction.entity.Auction;
import com.eauction.entity.AuctionStatus;
import com.eauction.entity.Bid;
import com.eauction.entity.User;
import com.eauction.exception.InvalidBidException;
import com.eauction.exception.ResourceNotFoundException;
import com.eauction.repository.AuctionRepository;
import com.eauction.repository.BidRepository;

@Service
@Transactional
public class BidService {

    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;

    public BidService(AuctionRepository auctionRepository, BidRepository bidRepository) {
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
    }

    public BidResponse placeBid(Long auctionId, BidRequest request, User bidder) {
        Auction auction = auctionRepository.findByIdForUpdate(auctionId)
                .orElseThrow(() -> new ResourceNotFoundException("Auction not found: " + auctionId));
        validateBid(auction, request.amount(), bidder);
        Bid bid = bidRepository.save(new Bid(request.amount(), auction, bidder));
        return toResponse(bid);
    }

    @Transactional(readOnly = true)
    public List<BidResponse> getAuctionBids(Long auctionId) {
        if (!auctionRepository.existsById(auctionId)) {
            throw new ResourceNotFoundException("Auction not found: " + auctionId);
        }
        return bidRepository.findByAuctionIdOrderByAmountDescPlacedAtAsc(auctionId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BidResponse> getBidderHistory(Long bidderId) {
        return bidRepository.findByBidderIdOrderByPlacedAtDesc(bidderId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BidResponse> getAllBidsForAdmin() {
        return bidRepository.findAllByOrderByPlacedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    public void deleteBid(Long bidId) {
        Bid bid = bidRepository.findById(bidId)
                .orElseThrow(() -> new ResourceNotFoundException("Bid not found: " + bidId));
        bidRepository.delete(bid);
    }

    private void validateBid(Auction auction, BigDecimal amount, User bidder) {
        Instant now = Instant.now();
        if (!auction.isApproved() || auction.getStatus() != AuctionStatus.ACTIVE) {
            throw new InvalidBidException("Bids are accepted only on approved active auctions");
        }
        if (!now.isBefore(auction.getEndTime())) {
            throw new InvalidBidException("This auction has ended");
        }
        if (auction.getSeller().getId().equals(bidder.getId())) {
            throw new InvalidBidException("Sellers cannot bid on their own auctions");
        }
        BigDecimal minimumBid = bidRepository.findTopByAuctionIdOrderByAmountDescPlacedAtAsc(auction.getId())
                .map(currentBid -> currentBid.getAmount().add(auction.getMinimumBidIncrement()))
                .orElse(auction.getStartingPrice());
        if (amount.compareTo(minimumBid) < 0) {
            throw new InvalidBidException("Bid must be at least " + minimumBid);
        }
    }

    private BidResponse toResponse(Bid bid) {
        return new BidResponse(
                bid.getId(), bid.getAmount(), bid.getPlacedAt(), bid.getAuction().getId(),
                bid.getBidder().getId(), bid.getBidder().getUsername(), bid.getAuction().getStatus());
    }
}
