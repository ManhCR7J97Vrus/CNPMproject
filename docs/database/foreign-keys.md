# Khóa ngoại MySQL

Danh sách có 27 khóa ngoại của schema hiện tại và 6 khóa ngoại đề xuất cho stocktakes, stocktake_lines. Cặp cột trên cùng một dòng tạo thành khóa ghép. Hai bảng kiểm kê chưa được triển khai trong nhánh tài liệu này.

| Bảng con | Cột tham chiếu | Bảng cha | Khóa đích |
|---|---|---|---|
| `batches` | `product_id` | `products` | `product_id` |
| `batches` | `supplier_id` | `suppliers` | `supplier_id` |
| `inbound_items` | `batch_id` | `batches` | `batch_id` |
| `inbound_items` | `location_id` | `locations` | `location_id` |
| `inbound_items` | `inbound_order_id` | `inbound_orders` | `inbound_order_id` |
| `inbound_items` | `product_id` | `products` | `product_id` |
| `inbound_orders` | `confirmed_by` | `users` | `user_id` |
| `inbound_orders` | `created_by` | `users` | `user_id` |
| `inbound_orders` | `supplier_id` | `suppliers` | `supplier_id` |
| `inventory` | `batch_id` | `batches` | `batch_id` |
| `inventory` | `location_id` | `locations` | `location_id` |
| `inventory_movements` | `approved_by` | `users` | `user_id` |
| `inventory_movements` | `batch_id` | `batches` | `batch_id` |
| `inventory_movements` | `created_by` | `users` | `user_id` |
| `inventory_movements` | `from_location_id` | `locations` | `location_id` |
| `inventory_movements` | `to_location_id` | `locations` | `location_id` |
| `outbound_items` | `inventory_id` | `inventory` | `inventory_id` |
| `outbound_items` | `outbound_order_id` | `outbound_orders` | `outbound_order_id` |
| `outbound_items` | `product_id` | `products` | `product_id` |
| `outbound_orders` | `approved_by` | `users` | `user_id` |
| `outbound_orders` | `created_by` | `users` | `user_id` |
| `outbound_orders` | `customer_user_id` | `users` | `user_id` |
| `shipments` | `driver_user_id` | `users` | `user_id` |
| `shipments` | `handed_by` | `users` | `user_id` |
| `shipments` | `outbound_order_id` | `outbound_orders` | `outbound_order_id` |
| `supplier_products` | `product_id` | `products` | `product_id` |
| `supplier_products` | `supplier_id` | `suppliers` | `supplier_id` |
| `stocktakes` | `location_id` | `locations` | `location_id` |
| `stocktakes` | `created_by` | `users` | `user_id` |
| `stocktakes` | `counted_by` | `users` | `user_id` |
| `stocktakes` | `reviewed_by` | `users` | `user_id` |
| `stocktake_lines` | `stocktake_id, location_id` | `stocktakes` | `stocktake_id, location_id` |
| `stocktake_lines` | `batch_id, location_id` | `inventory` | `batch_id, location_id` |
