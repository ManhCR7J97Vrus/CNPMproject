package com.warehouse.outbound;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.warehouse.event.OutboundApprovedEvent;
import com.warehouse.listener.OutboundApprovalNotificationListener;
import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;

@SpringJUnitConfig
class OutboundApprovalNotificationListenerTest {
    @Configuration
    @EnableTransactionManagement
    @Import(OutboundApprovalNotificationListener.class)
    static class Config {
        // Spring quản lý giao dịch và sự kiện thật, chỉ giả lập kết nối JDBC.
        @Bean
        DataSourceTransactionManager transactionManager() throws SQLException {
            DataSource source = mock(DataSource.class);
            when(source.getConnection()).thenAnswer(call -> mock(Connection.class));
            return new DataSourceTransactionManager(source);
        }
    }

    @Autowired ApplicationEventPublisher events;
    @Autowired DataSourceTransactionManager transactions;
    @MockitoSpyBean OutboundApprovalNotificationListener listener;

    private final OutboundApprovedEvent event = new OutboundApprovedEvent(13L, "PX-TEST-13", 2L);

    @Test
    void notifiesOnceOnlyAfterCommit() {
        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            events.publishEvent(event);
            verifyNoInteractions(listener);
        });
        verify(listener).onApproved(event);
    }

    @Test
    void skipsRolledBackApproval() {
        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            events.publishEvent(event);
            status.setRollbackOnly();
        });
        verifyNoInteractions(listener);
    }

    @Test
    void skipsEventOutsideTransaction() {
        events.publishEvent(event);
        verifyNoInteractions(listener);
    }
}
