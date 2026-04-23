# Phan tich logic doan `processPayment(...)`

## 1. Trace luong chay cua code

Doan code goc:

```java
public void processPayment(Long orderId, Long walletId, double totalAmount) {
    Session session = HibernateUtils.getSessionFactory().openSession();
    try {
        // 1. Cap nhat trang thai don hang
        Order order = session.get(Order.class, orderId);
        order.setStatus("PAID");
        session.update(order);

        // Gia lap loi he thong bat ngo
        if (true) throw new RuntimeException("Ket noi den cong thanh toan that bai!");

        // 2. Tru tien trong vi khach hang
        Wallet wallet = session.get(Wallet.class, walletId);
        wallet.setBalance(wallet.getBalance() - totalAmount);
        session.update(wallet);

    } catch (Exception e) {
        System.out.println("Loi he thong: " + e.getMessage());
    } finally {
        session.close();
    }
}
```

Trinh tu thuc thi:

1. Mo `Session` bang `openSession()`.
2. Lay `Order` theo `orderId`.
3. Doi `status` cua don hang thanh `"PAID"`.
4. Goi `session.update(order)`.
5. Xay ra `RuntimeException` ngay sau do.
6. Chuong trinh nhay vao `catch`.
7. Chi in ra loi, khong phuc hoi du lieu.
8. `finally` dong `session`.
9. Phan tru tien trong `Wallet` khong bao gio duoc chay.

## 2. Tai sao don hang bi cap nhat sai trang thai

Van de logic nam o cho he thong da danh dau don hang la `"PAID"` truoc khi xac nhan buoc tru tien thanh cong.

Nghia la:

- Don hang da bi doi trang thai sang da thanh toan.
- Vi khach hang chua bi tru tien.
- He thong bi roi vao trang thai khong nhat quan du lieu.

Day la loi rat dien hinh khi mot nghiep vu gom nhieu buoc phai thanh cong cung nhau, nhung code lai khong dat chung trong mot transaction hoan chinh.

## 3. Transaction dang thieu nhung gi

Vong doi transaction dung chuan thuong la:

1. `beginTransaction()`
2. Thuc hien cac thao tac cap nhat
3. `commit()` neu tat ca thanh cong
4. `rollback()` neu co loi
5. `close()` session

Doan code goc dang thieu cac lenh quan trong sau:

### a. Thieu `beginTransaction()`

Code chi mo `Session`, nhung khong bat dau transaction ro rang.

```java
Transaction tx = session.beginTransaction();
```

Neu khong co transaction, cac lenh update co the khong duoc gom lai thanh mot don vi cong viec atomic.

### b. Thieu `commit()`

Sau khi cap nhat don hang va tru tien vi thanh cong, can co:

```java
tx.commit();
```

Neu khong `commit()`, giao dich khong co diem ket thuc thanh cong ro rang.

### c. Thieu `rollback()`

Khi xay ra loi, code hien tai chi:

```java
System.out.println("Loi he thong: " + e.getMessage());
```

Nhung transaction dung ra phai duoc huy:

```java
tx.rollback();
```

Day la lenh quan trong nhat dang bi thieu. Neu da cap nhat `Order` ma xay ra loi truoc khi tru tien `Wallet`, `rollback()` se dua du lieu ve trang thai ban dau.

## 4. Loi nghiep vu cot loi

Doan code dang vi pham tinh chat **atomic** cua transaction:

- Hoac ca 2 buoc cung thanh cong:
  - Don hang thanh `PAID`
  - Vi bi tru tien
- Hoac ca 2 buoc cung that bai:
  - Don hang giu nguyen trang thai cu
  - Vi khong bi thay doi

Hien tai code dang roi vao truong hop nua chung:

- Don hang da doi trang thai
- Vi chua tru tien

Day la du lieu sai.

## 5. Cach viet dung ve mat transaction

Neu dung Hibernate thu cong, phai co dang nhu sau:

```java
public void processPayment(Long orderId, Long walletId, double totalAmount) {
    Session session = HibernateUtils.getSessionFactory().openSession();
    Transaction tx = null;
    try {
        tx = session.beginTransaction();

        Order order = session.get(Order.class, orderId);
        order.setStatus("PAID");
        session.update(order);

        if (true) throw new RuntimeException("Ket noi den cong thanh toan that bai!");

        Wallet wallet = session.get(Wallet.class, walletId);
        wallet.setBalance(wallet.getBalance() - totalAmount);
        session.update(wallet);

        tx.commit();
    } catch (Exception e) {
        if (tx != null) {
            tx.rollback();
        }
        System.out.println("Loi he thong: " + e.getMessage());
    } finally {
        session.close();
    }
}
```

## 6. Ket luan

Nguyen nhan don hang bi cap nhat sai trang thai la do code cap nhat `Order` truoc, sau do gap loi, nhung khong co co che transaction day du de hoan tac thay doi.

Nhung lenh quan trong con thieu trong vong doi transaction la:

- `session.beginTransaction()`
- `tx.commit()`
- `tx.rollback()`

Trong do, `rollback()` la phan bat buoc de dam bao neu loi xay ra giua chung, toan bo thay doi truoc do se bi huy, tranh tinh trang don hang da thanh toan nhung vi chua bi tru tien.
