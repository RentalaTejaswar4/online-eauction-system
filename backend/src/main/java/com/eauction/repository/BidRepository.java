package com.eauction.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.eauction.entity.Bid;

public interface BidRepository extends JpaRepository<Bid, Long> {

    List<Bid> findAllByOrderByPlacedAtDesc();

    List<Bid> findByAuctionIdOrderByAmountDescPlacedAtAsc(Long auctionId);

    Optional<Bid> findTopByAuctionIdOrderByAmountDescPlacedAtAsc(Long auctionId);

    List<Bid> findByBidderIdOrderByPlacedAtDesc(Long bidderId);

    long countByAuctionId(Long auctionId);

    long countByBidderId(Long bidderId);

    boolean existsByBidderId(Long bidderId);

    long deleteByAuctionId(Long auctionId);
}
