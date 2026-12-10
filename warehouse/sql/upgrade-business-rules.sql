-- MySQL 8. Run against the existing warehouse database before starting this version.
SET NAMES utf8mb4;

SET @seed_supplier_products = NOT EXISTS (
    SELECT 1 FROM information_schema.tables
    WHERE table_schema = DATABASE() AND table_name = 'supplier_products'
);
CREATE TABLE IF NOT EXISTS supplier_products (
    supplier_id INT UNSIGNED NOT NULL,
    product_id INT UNSIGNED NOT NULL,
    PRIMARY KEY (product_id, supplier_id),
    CONSTRAINT fk_supplier_products_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(supplier_id),
    CONSTRAINT fk_supplier_products_product FOREIGN KEY (product_id) REFERENCES products(product_id)
);

SET @add_driver = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'shipments' AND column_name = 'driver_user_id'
), 'SELECT 1', 'ALTER TABLE shipments ADD COLUMN driver_user_id INT UNSIGNED NULL, ADD CONSTRAINT fk_shipments_driver FOREIGN KEY (driver_user_id) REFERENCES users(user_id)');
PREPARE upgrade_driver FROM @add_driver;
EXECUTE upgrade_driver;
DEALLOCATE PREPARE upgrade_driver;

START TRANSACTION;
-- Initial catalog for the supplied dump. Existing assignments are preserved on rerun.
INSERT IGNORE INTO supplier_products (product_id, supplier_id)
SELECT p.product_id, s.supplier_id
FROM products p JOIN suppliers s ON s.name = CASE
    WHEN p.sku_code IN ('MI-HH-001', 'DAU-NA-001') THEN 'Công ty TNHH Thực phẩm Bình Minh'
    WHEN p.sku_code IN ('SUA-VM-001', 'SCH-VM-001', 'YK-YL-001') THEN 'Công ty CP Sữa Xanh Việt'
    WHEN p.sku_code IN ('BO-DL-001', 'CV-DL-001', 'TOM-DL-001') THEN 'Công ty CP Thực phẩm Đông lạnh Hải Long'
    WHEN p.sku_code = 'NK-LF-001' THEN 'Công ty TNHH Nước giải khát Thanh Tâm'
    WHEN p.sku_code = 'BQ-CS-001' THEN 'Công ty TNHH Bánh kẹo Hương Quê'
    WHEN p.sku_code = 'GAO-ST-001' THEN 'Công ty CP Lương thực Đồng Bằng'
    WHEN p.sku_code = 'KG-PP-001' THEN 'Công ty TNHH Giấy Sài Gòn Xanh'
    WHEN p.sku_code = 'NR-SL-001' THEN 'Công ty TNHH Hóa mỹ phẩm Gia Phú'
    WHEN p.sku_code = 'DG-BH-001' THEN 'Công ty CP Đường Mía Phú Thọ'
    WHEN p.sku_code = 'CF-G7-001' THEN 'Công ty TNHH Cà phê Cao Nguyên'
END
WHERE @seed_supplier_products;

-- Previous application versions stored the immutable username in driver_name.
UPDATE shipments s JOIN users u ON s.driver_name = CONCAT('@user:', u.username) AND u.role = 'DRIVER'
SET s.driver_user_id = u.user_id, s.driver_name = u.full_name
WHERE s.driver_user_id IS NULL;

-- Explicit assignments for the supplied demo trips, verified by name and phone.
UPDATE shipments s JOIN users u ON u.username = CASE
    WHEN s.tracking_no IN ('VT260001', 'VT260003', 'VT260004', 'VT260007', 'VT260008') THEN 'tx_son'
    WHEN s.tracking_no IN ('VT260002', 'VT260005', 'VT260006', 'VT260009', 'VT260010') THEN 'tx_binh'
END
SET s.driver_user_id = u.user_id
WHERE s.driver_user_id IS NULL AND u.role = 'DRIVER'
  AND s.driver_name = u.full_name AND s.driver_phone = u.phone;
COMMIT;
