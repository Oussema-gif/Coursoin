package com.coursoin.hms;

import com.coursoin.hms.inventory.dto.AdjustInventoryRequest;
import com.coursoin.hms.inventory.dto.ReceiveInventoryBatchRequest;
import com.coursoin.hms.inventory.service.InventoryBatchService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class StockTransactionTest {
    @Autowired InventoryBatchService inventory;
    @Autowired JdbcTemplate db;

    @Test
    void failedLedgerInsertRollsBackTheBatch() {
        var receipt = new ReceiveInventoryBatchRequest(1L, "ROLLBACK", LocalDate.now().plusDays(90),
                BigDecimal.ONE, BigDecimal.ONE, null);
        // Batch authors are optional, but a ledger entry requires an actor.
        assertThatThrownBy(() -> inventory.receive(receipt, null))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        assertThat(db.queryForObject("select count(*) from inventory_batch where lot_number='ROLLBACK'",
                Integer.class)).isZero();
    }

    @Test
    void rejectedWithdrawalLeavesBalanceLedgerAndAuditIntact() {
        db.update("insert into user_account(username,email,password_hash,role) values('stock','stock@example.invalid','disabled','ADMINISTRATOR')");
        Long actor = db.queryForObject("select id from user_account where username='stock'", Long.class);
        var batch = inventory.receive(new ReceiveInventoryBatchRequest(
                1L, "LOT-A", LocalDate.now().plusDays(90), BigDecimal.TEN, BigDecimal.ONE, null), actor);
        inventory.adjust(batch.id(), new AdjustInventoryRequest(BigDecimal.ONE.negate(), "Count"), actor);
        assertThatThrownBy(() -> inventory.adjust(batch.id(),
                new AdjustInventoryRequest(BigDecimal.TEN.negate(), "Count"), actor))
                .isInstanceOf(ResponseStatusException.class);
        assertThat(db.queryForObject("select quantity_on_hand from inventory_batch where id=?", BigDecimal.class, batch.id()))
                .isEqualByComparingTo("9");
        assertThat(inventory.findMovements(batch.id())).hasSize(2);
        assertThat(db.queryForObject("select count(*) from audit_log where entity_type='inventory_batch' and entity_id=?",
                Integer.class, batch.id())).isEqualTo(2);
    }
}
