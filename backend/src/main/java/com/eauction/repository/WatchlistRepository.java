package com.eauction.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.eauction.entity.Watchlist;

public interface WatchlistRepository extends JpaRepository<Watchlist, Long> {

    List<Watchlist> findByUserIdOrderByAddedAtDesc(Long userId);

    boolean existsByUserIdAndAuctionId(Long userId, Long auctionId);

    boolean existsByUserId(Long userId);

    void deleteByUserIdAndAuctionId(Long userId, Long auctionId);

    long deleteByAuctionId(Long auctionId);
}
