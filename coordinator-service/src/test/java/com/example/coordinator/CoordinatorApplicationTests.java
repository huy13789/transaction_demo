package com.example.coordinator;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.example.coordinator.service.GlobalTxCoordinator;
import com.example.coordinator.service.SagaOrchestrator;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

@SpringBootTest
class CoordinatorApplicationTests {

    @Autowired
    private GlobalTxCoordinator globalTxCoordinator;

    @Autowired
    private SagaOrchestrator sagaOrchestrator;

    @MockBean
    private RestTemplate restTemplate;

    @BeforeEach
    void setUp() {
        // Clear mock invocations before each test
        reset(restTemplate);
    }

    @Test
    void contextLoads() {
        assertNotNull(globalTxCoordinator);
        assertNotNull(sagaOrchestrator);
    }

    @Test
    void testTccTransferSuccess() {
        ResponseEntity<Map> successResponse = new ResponseEntity<>(new HashMap<>(), HttpStatus.OK);
        
        when(restTemplate.postForEntity(anyString(), any(), eq(Map.class)))
            .thenReturn((ResponseEntity) successResponse);

        String txId = globalTxCoordinator.executeTccTransfer(1L, 2L, new BigDecimal("100000"), false);
        
        assertNotNull(txId);
        // Verify try sender, try receiver, confirm sender, confirm receiver are called (4 calls total)
        verify(restTemplate, times(4)).postForEntity(anyString(), any(), eq(Map.class));
    }

    @Test
    void testTccTransferFailureAndCancel() {
        ResponseEntity<Map> successResponse = new ResponseEntity<>(new HashMap<>(), HttpStatus.OK);
        
        when(restTemplate.postForEntity(contains("/tcc/try"), any(), eq(Map.class)))
            .thenAnswer(invocation -> {
                String url = invocation.getArgument(0);
                if (url.contains("/receiver")) {
                    throw new RuntimeException("Simulated receiver error");
                }
                return successResponse;
            });

        when(restTemplate.postForEntity(contains("/tcc/cancel"), any(), eq(Map.class)))
            .thenReturn((ResponseEntity) successResponse);

        assertThrows(Exception.class, () -> {
            globalTxCoordinator.executeTccTransfer(1L, 2L, new BigDecimal("100000"), true);
        });

        // Verify try sender (1), try receiver (2), cancel sender (3), cancel receiver (4)
        verify(restTemplate, times(4)).postForEntity(anyString(), any(), eq(Map.class));
    }

    @Test
    void testAtTransferSuccess() {
        ResponseEntity<Map> successResponse = new ResponseEntity<>(new HashMap<>(), HttpStatus.OK);
        when(restTemplate.postForEntity(anyString(), any(), eq(Map.class)))
            .thenReturn((ResponseEntity) successResponse);

        String txId = globalTxCoordinator.executeAtTransfer(1L, 2L, new BigDecimal("100000"), false);
        assertNotNull(txId);
        verify(restTemplate, times(4)).postForEntity(anyString(), any(), eq(Map.class));
    }

    @Test
    void testAtTransferFailureAndRollback() {
        ResponseEntity<Map> successResponse = new ResponseEntity<>(new HashMap<>(), HttpStatus.OK);
        
        when(restTemplate.postForEntity(contains("/at/execute"), any(), eq(Map.class)))
            .thenAnswer(invocation -> {
                String url = invocation.getArgument(0);
                if (url.contains("/receiver")) {
                    throw new RuntimeException("Simulated receiver Execute error");
                }
                return successResponse;
            });

        when(restTemplate.postForEntity(contains("/at/rollback"), any(), eq(Map.class)))
            .thenReturn((ResponseEntity) successResponse);

        assertThrows(Exception.class, () -> {
            globalTxCoordinator.executeAtTransfer(1L, 2L, new BigDecimal("100000"), true);
        });

        // Verify execute sender (1), execute receiver (2), rollback sender (3), rollback receiver (4)
        verify(restTemplate, times(4)).postForEntity(anyString(), any(), eq(Map.class));
    }

    @Test
    void testSagaOrchestrationSuccess() {
        ResponseEntity<Map> successResponse = new ResponseEntity<>(new HashMap<>(), HttpStatus.OK);
        when(restTemplate.postForEntity(anyString(), any(), eq(Map.class)))
            .thenReturn((ResponseEntity) successResponse);

        String txId = sagaOrchestrator.executeSagaTransfer(1L, 2L, new BigDecimal("100000"), false);
        assertNotNull(txId);
        verify(restTemplate, times(2)).postForEntity(anyString(), any(), eq(Map.class));
    }

    @Test
    void testSagaOrchestrationFailureAndCompensate() {
        ResponseEntity<Map> successResponse = new ResponseEntity<>(new HashMap<>(), HttpStatus.OK);
        
        when(restTemplate.postForEntity(contains("/saga/deduct"), any(), eq(Map.class)))
            .thenReturn((ResponseEntity) successResponse);
            
        when(restTemplate.postForEntity(contains("/saga/deposit"), any(), eq(Map.class)))
            .thenThrow(new RuntimeException("Simulated receiver Saga error"));

        when(restTemplate.postForEntity(contains("/saga/compensate"), any(), eq(Map.class)))
            .thenReturn((ResponseEntity) successResponse);

        assertThrows(Exception.class, () -> {
            sagaOrchestrator.executeSagaTransfer(1L, 2L, new BigDecimal("100000"), true);
        });

        // Verify deduct sender (1), deposit receiver (2), compensate sender (3)
        verify(restTemplate, times(3)).postForEntity(anyString(), any(), eq(Map.class));
    }
}
