package com.ndc.gayquy.service.common;

import com.ndc.gayquy.repository.TTTaiTroRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Tự động đồng bộ trạng thái các chiến dịch gây quỹ đã quá thời gian kết thúc sang KETTHUC.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CampaignLifecycleScheduler {

    private final TTTaiTroRepository ttTaiTroRepository;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void syncOnStartup() {
        syncExpiredCampaigns();
    }

    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void syncExpiredCampaigns() {
        int updated = ttTaiTroRepository.expireOverdueCampaigns(LocalDateTime.now());
        if (updated > 0) {
            log.info("Đã tự động chuyển {} chiến dịch quá hạn sang trạng thái KETTHUC.", updated);
        }
    }
}
