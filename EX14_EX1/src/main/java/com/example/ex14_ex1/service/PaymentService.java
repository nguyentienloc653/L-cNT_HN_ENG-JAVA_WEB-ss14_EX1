package com.example.ex14_ex1.service;

import jakarta.transaction.Transaction;

public class PaymentService {
    public void processPayment(Long orderId, Long walletId, double totalAmount) {
        Session session = openSession();
        Transaction transaction = session.beginTransaction();
        try {
            // 1. Cập nhật trạng thái đơn hàng
            Order order = session.get(Order.class, orderId);
            order.setStatus("PAID");
            session.update(order);

            // Giả lập lỗi hệ thống bất ngờ (Ví dụ: Mất kết nối đến Service Ví)
            if (true) throw new RuntimeException("Kết nối đến cổng thanh toán thất bại!");

            // 2. Trừ tiền trong ví khách hàng
            Wallet wallet = session.get(Wallet.class, walletId);
            wallet.setBalance(wallet.getBalance() - totalAmount);
            session.update(wallet);
            transaction.commit();

        } catch (Exception e) {
            if (transaction != null) transaction.rollback();
            System.out.println("Lỗi hệ thống: " + e.getMessage());
        } finally {
            session.close();
        }
    }
}
