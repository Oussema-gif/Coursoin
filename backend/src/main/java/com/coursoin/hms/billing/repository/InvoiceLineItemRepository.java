package com.coursoin.hms.billing.repository;

import com.coursoin.hms.billing.domain.InvoiceLineItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InvoiceLineItemRepository
        extends JpaRepository<InvoiceLineItem, Long> {

    List<InvoiceLineItem>
    findAllByInvoiceIdOrderByLineNumberAsc(
            Long invoiceId);
    List<InvoiceLineItem> findAllByInvoiceIdInOrderByLineNumberAsc(List<Long> ids);
}
