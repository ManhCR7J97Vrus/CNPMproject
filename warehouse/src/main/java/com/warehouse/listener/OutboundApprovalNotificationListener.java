package com.warehouse.listener;

import com.warehouse.event.OutboundApprovedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@Slf4j
public class OutboundApprovalNotificationListener {
    // Chờ commit vì giao dịch duyệt đơn vẫn có thể bị hủy sau khi phát sự kiện.
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onApproved(OutboundApprovedEvent event) {
        log.info("Đã duyệt đơn xuất kho {} (orderId={}, approvedById={})",
                event.orderNo(), event.orderId(), event.approvedById());
    }
}
