package com.warehouse.controller;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import com.warehouse.dto.request.StocktakeRequest;
import com.warehouse.service.impl.StocktakeServiceImpl;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authorization.method.AuthorizationManagerBeforeMethodInterceptor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

class StocktakeControllerTest {
    private final StocktakeServiceImpl service = mock(StocktakeServiceImpl.class);

    private StocktakeController controllerFor(String role) {
        var auth = new UsernamePasswordAuthenticationToken("test", null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role)));
        SecurityContextHolder.getContext().setAuthentication(auth);
        ProxyFactory proxy = new ProxyFactory(new StocktakeController(service));
        proxy.addAdvisor(AuthorizationManagerBeforeMethodInterceptor.preAuthorize());
        return (StocktakeController) proxy.getProxy();
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @ParameterizedTest
    @ValueSource(strings = {"CUSTOMER", "DRIVER", "ADMIN"})
    void otherRolesCannotReadOrCount(String role) {
        var controller = controllerFor(role);
        assertThrows(AccessDeniedException.class, controller::list);
        assertThrows(AccessDeniedException.class, () -> controller.detail(1L));
        assertThrows(AccessDeniedException.class, () -> controller.count(1L, null));
        verifyNoInteractions(service);
    }

    @Test
    void staffReadsAndCountsOnly() {
        var controller = controllerFor("STAFF");
        var count = new StocktakeRequest.Count(List.of());
        controller.list();
        controller.detail(1L);
        controller.count(1L, count);
        verify(service).list();
        verify(service).detail(1L);
        verify(service).recordCount(1L, count);
        assertThrows(AccessDeniedException.class, () -> controller.create(new StocktakeRequest.Create(1L)));
        assertThrows(AccessDeniedException.class, () -> controller.approve(1L, null));
        assertThrows(AccessDeniedException.class, () -> controller.cancel(1L, new StocktakeRequest.Review("test")));
        verifyNoMoreInteractions(service);
    }

    @Test
    void managerCanCreateApproveAndCancel() {
        var controller = controllerFor("MANAGER");
        controller.create(new StocktakeRequest.Create(1L));
        controller.approve(2L, null);
        controller.cancel(3L, new StocktakeRequest.Review("sai ô"));
        verify(service).createStocktake(1L);
        verify(service).approveAdjustment(2L, null);
        verify(service).cancel(3L, "sai ô");
    }
}
