package com.dorm.service;

import com.dorm.model.Invoice;
import com.dorm.model.enums.InvoiceStatus;
import java.util.List;
import java.util.Optional;

public interface InvoiceService {

    Invoice createInvoice(int contractId, String title, long fee);

    Optional<Invoice> getInvoiceById(int invoiceId);

    List<Invoice> getInvoicesByContract(int contractId);

    List<Invoice> getInvoicesByStudent(String studentId);

    List<Invoice> getInvoicesByStatus(InvoiceStatus status);

    List<Invoice> getUnpaidInvoices();

    List<Integer> getRoomIdsWithUnpaidInvoices();

    List<Invoice> getAllInvoices();

    // Student reports completed payment: UNPAID -> PENDING_CONFIRMATION
    Invoice reportPayment(int invoiceId);

    // Admin verifies payment: UNPAID / PENDING_CONFIRMATION -> PAID
    Invoice confirmPayment(int invoiceId);

    // Admin rejects payment report: PENDING_CONFIRMATION -> UNPAID
    Invoice rejectPayment(int invoiceId);
}
