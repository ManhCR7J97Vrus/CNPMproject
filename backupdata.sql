-- MySQL dump 10.13  Distrib 8.0.43, for Win64 (x86_64)
--
-- Host: localhost    Database: warehouse_db
-- ------------------------------------------------------
-- Server version	8.0.44

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `batches`
--

DROP TABLE IF EXISTS `batches`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `batches` (
  `batch_id` int unsigned NOT NULL AUTO_INCREMENT,
  `product_id` int unsigned NOT NULL,
  `supplier_id` int unsigned DEFAULT NULL,
  `batch_no` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `mfg_date` date DEFAULT NULL,
  `expiry_date` date DEFAULT NULL,
  `received_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `status` enum('OK','DAMAGED','QUARANTINE','EXPIRED') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'OK',
  PRIMARY KEY (`batch_id`),
  UNIQUE KEY `uq_batches_batch_no` (`batch_no`),
  KEY `idx_batches_product_expiry` (`product_id`,`expiry_date`),
  KEY `idx_batches_status` (`status`),
  KEY `fk_batches_supplier` (`supplier_id`),
  CONSTRAINT `fk_batches_product` FOREIGN KEY (`product_id`) REFERENCES `products` (`product_id`),
  CONSTRAINT `fk_batches_supplier` FOREIGN KEY (`supplier_id`) REFERENCES `suppliers` (`supplier_id`),
  CONSTRAINT `ck_batches_dates` CHECK (((`expiry_date` is null) or (`mfg_date` is null) or (`expiry_date` >= `mfg_date`)))
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `batches`
--

LOCK TABLES `batches` WRITE;
/*!40000 ALTER TABLE `batches` DISABLE KEYS */;
INSERT INTO `batches` VALUES (1,1,1,'MI2509-A','2026-08-20','2027-04-30','2026-09-10 10:00:00','OK'),(2,2,1,'DAU2508-B','2026-08-15','2027-08-15','2026-09-10 10:30:00','OK'),(3,3,2,'SUA2611-A','2026-11-01','2026-11-28','2026-11-03 09:00:00','OK'),(4,3,2,'SUA2611-B','2026-11-06','2026-12-20','2026-11-08 09:00:00','OK'),(5,4,2,'SCH2610-A','2026-10-25','2026-11-10','2026-10-30 09:30:00','EXPIRED'),(6,5,4,'BO2509-A','2026-09-01','2027-02-01','2026-10-05 14:00:00','OK'),(7,6,4,'CV2509-A','2026-09-20','2027-01-15','2026-10-12 14:00:00','QUARANTINE'),(8,7,3,'NK2509-A','2026-09-10','2027-10-01','2026-09-25 11:00:00','OK'),(9,8,5,'BQ2509-A','2026-09-15','2026-12-05','2026-10-20 15:00:00','DAMAGED'),(10,10,7,'KG2509-A',NULL,NULL,'2026-09-28 16:00:00','OK'),(11,12,9,'DG-BH-001-12162026','2026-12-01','2026-12-30','2026-12-16 15:06:03','OK');
/*!40000 ALTER TABLE `batches` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `inbound_items`
--

DROP TABLE IF EXISTS `inbound_items`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `inbound_items` (
  `inbound_item_id` int unsigned NOT NULL AUTO_INCREMENT,
  `inbound_order_id` int unsigned NOT NULL,
  `product_id` int unsigned NOT NULL,
  `batch_id` int unsigned DEFAULT NULL,
  `location_id` int unsigned DEFAULT NULL,
  `qty_ordered` int unsigned NOT NULL,
  `qty_received` int unsigned NOT NULL DEFAULT '0',
  `unit_cost` decimal(15,2) DEFAULT NULL,
  `batch_no` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `mfg_date` date DEFAULT NULL,
  `expiry_date` date DEFAULT NULL,
  `condition` enum('GOOD','DAMAGED','SUSPECT') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'GOOD',
  `note` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`inbound_item_id`),
  KEY `idx_inbound_items_order` (`inbound_order_id`),
  KEY `fk_inbitem_product` (`product_id`),
  KEY `fk_inbitem_batch` (`batch_id`),
  KEY `fk_inbitem_location` (`location_id`),
  CONSTRAINT `fk_inbitem_batch` FOREIGN KEY (`batch_id`) REFERENCES `batches` (`batch_id`),
  CONSTRAINT `fk_inbitem_location` FOREIGN KEY (`location_id`) REFERENCES `locations` (`location_id`),
  CONSTRAINT `fk_inbitem_order` FOREIGN KEY (`inbound_order_id`) REFERENCES `inbound_orders` (`inbound_order_id`),
  CONSTRAINT `fk_inbitem_product` FOREIGN KEY (`product_id`) REFERENCES `products` (`product_id`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `inbound_items`
--

LOCK TABLES `inbound_items` WRITE;
/*!40000 ALTER TABLE `inbound_items` DISABLE KEYS */;
INSERT INTO `inbound_items` VALUES (1,1,1,1,1,600,600,95000.00,NULL,NULL,NULL,'GOOD',NULL),(2,1,2,2,2,300,300,38000.00,NULL,NULL,NULL,'GOOD',NULL),(3,8,3,3,7,400,400,26000.00,NULL,NULL,NULL,'GOOD',NULL),(4,9,3,4,8,500,500,26000.00,NULL,NULL,NULL,'GOOD',NULL),(5,7,4,5,9,150,150,22000.00,NULL,NULL,NULL,'GOOD',NULL),(6,4,5,6,10,200,200,165000.00,NULL,NULL,NULL,'GOOD',NULL),(7,5,6,7,11,120,120,32000.00,NULL,NULL,NULL,'GOOD',NULL),(8,2,7,8,3,500,500,65000.00,NULL,NULL,NULL,'GOOD',NULL),(9,6,8,9,4,200,180,42000.00,NULL,NULL,NULL,'GOOD',NULL),(10,3,10,10,5,250,250,180000.00,NULL,NULL,NULL,'GOOD',NULL),(11,10,9,NULL,NULL,400,0,98000.00,NULL,NULL,NULL,'GOOD',NULL),(12,11,11,NULL,NULL,300,0,24000.00,NULL,NULL,NULL,'GOOD',NULL),(13,11,12,NULL,NULL,200,0,19000.00,NULL,NULL,NULL,'GOOD',NULL),(14,12,12,11,1,20,20,24000.00,'DG-BH-001-12162026','2026-12-01','2026-12-30','GOOD',NULL);
/*!40000 ALTER TABLE `inbound_items` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `inbound_orders`
--

DROP TABLE IF EXISTS `inbound_orders`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `inbound_orders` (
  `inbound_order_id` int unsigned NOT NULL AUTO_INCREMENT,
  `supplier_id` int unsigned NOT NULL,
  `order_no` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` enum('DRAFT','RECEIVED','CONFIRMED') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'DRAFT',
  `expected_at` datetime DEFAULT NULL,
  `created_by` int unsigned NOT NULL,
  `confirmed_by` int unsigned DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`inbound_order_id`),
  UNIQUE KEY `uq_inbound_order_no` (`order_no`),
  KEY `idx_inbound_status` (`status`),
  KEY `fk_inbound_supplier` (`supplier_id`),
  KEY `fk_inbound_created` (`created_by`),
  KEY `fk_inbound_confirmed` (`confirmed_by`),
  CONSTRAINT `fk_inbound_confirmed` FOREIGN KEY (`confirmed_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `fk_inbound_created` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `fk_inbound_supplier` FOREIGN KEY (`supplier_id`) REFERENCES `suppliers` (`supplier_id`)
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `inbound_orders`
--

LOCK TABLES `inbound_orders` WRITE;
/*!40000 ALTER TABLE `inbound_orders` DISABLE KEYS */;
INSERT INTO `inbound_orders` VALUES (1,1,'PN-2026-0001','CONFIRMED','2026-09-10 08:00:00',4,2,'2026-09-10 08:00:00'),(2,3,'PN-2026-0002','CONFIRMED','2026-09-25 08:00:00',5,2,'2026-09-25 08:00:00'),(3,7,'PN-2026-0003','CONFIRMED','2026-09-28 08:00:00',4,3,'2026-09-28 08:00:00'),(4,4,'PN-2026-0004','CONFIRMED','2026-10-05 08:00:00',6,2,'2026-10-05 08:00:00'),(5,4,'PN-2026-0005','CONFIRMED','2026-10-12 08:00:00',5,3,'2026-10-12 08:00:00'),(6,5,'PN-2026-0006','CONFIRMED','2026-10-20 08:00:00',6,2,'2026-10-20 08:00:00'),(7,2,'PN-2026-0007','CONFIRMED','2026-10-30 08:00:00',4,3,'2026-10-30 08:00:00'),(8,2,'PN-2026-0008','CONFIRMED','2026-11-03 08:00:00',5,2,'2026-11-03 08:00:00'),(9,2,'PN-2026-0009','CONFIRMED','2026-11-08 08:00:00',6,3,'2026-11-08 08:00:00'),(10,6,'PN-2026-0010','DRAFT','2026-11-20 08:00:00',4,NULL,'2026-11-12 09:00:00'),(11,8,'PN-2026-0011','DRAFT','2026-11-25 08:00:00',5,NULL,'2026-11-13 09:00:00'),(12,9,'PN-b636f37f631f4faebdb8919a','CONFIRMED','2026-12-17 18:04:00',2,2,'2026-12-16 15:05:03');
/*!40000 ALTER TABLE `inbound_orders` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `inventory`
--

DROP TABLE IF EXISTS `inventory`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `inventory` (
  `inventory_id` int unsigned NOT NULL AUTO_INCREMENT,
  `batch_id` int unsigned NOT NULL,
  `location_id` int unsigned NOT NULL,
  `qty_on_hand` int NOT NULL DEFAULT '0',
  `qty_reserved` int NOT NULL DEFAULT '0',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`inventory_id`),
  UNIQUE KEY `uq_inventory_batch_location` (`batch_id`,`location_id`),
  KEY `idx_inventory_location` (`location_id`),
  CONSTRAINT `fk_inventory_batch` FOREIGN KEY (`batch_id`) REFERENCES `batches` (`batch_id`),
  CONSTRAINT `fk_inventory_location` FOREIGN KEY (`location_id`) REFERENCES `locations` (`location_id`),
  CONSTRAINT `ck_inventory_qty` CHECK (((`qty_on_hand` >= 0) and (`qty_reserved` >= 0) and (`qty_reserved` <= `qty_on_hand`)))
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `inventory`
--

LOCK TABLES `inventory` WRITE;
/*!40000 ALTER TABLE `inventory` DISABLE KEYS */;
INSERT INTO `inventory` VALUES (1,1,1,300,60,'2026-12-16 15:07:51'),(2,2,2,300,50,'2026-11-13 18:00:00'),(3,3,7,280,80,'2026-11-13 18:00:00'),(4,4,8,400,0,'2026-11-13 18:00:00'),(5,4,12,100,0,'2026-11-13 18:00:00'),(6,5,9,150,0,'2026-11-13 18:00:00'),(7,6,10,200,40,'2026-11-13 18:00:00'),(8,7,11,120,0,'2026-11-13 18:00:00'),(9,8,3,264,0,'2026-12-16 15:09:25'),(10,9,4,180,0,'2026-11-13 18:00:00'),(11,10,5,250,40,'2026-11-13 18:00:00'),(12,11,1,20,0,'2026-12-16 15:06:03');
/*!40000 ALTER TABLE `inventory` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `inventory_movements`
--

DROP TABLE IF EXISTS `inventory_movements`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `inventory_movements` (
  `movement_id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `batch_id` int unsigned NOT NULL,
  `from_location_id` int unsigned DEFAULT NULL,
  `to_location_id` int unsigned DEFAULT NULL,
  `movement_type` enum('IN','OUT','ADJUST','TRANSFER','RESERVE','RELEASE') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `reference_no` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `change_qty` int NOT NULL,
  `reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `approved_by` int unsigned DEFAULT NULL,
  `created_by` int unsigned NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`movement_id`),
  KEY `idx_mov_batch_time` (`batch_id`,`created_at`),
  KEY `idx_mov_type_time` (`movement_type`,`created_at`),
  KEY `idx_mov_reference` (`reference_no`),
  KEY `fk_mov_from` (`from_location_id`),
  KEY `fk_mov_to` (`to_location_id`),
  KEY `fk_mov_approved` (`approved_by`),
  KEY `fk_mov_created` (`created_by`),
  CONSTRAINT `fk_mov_approved` FOREIGN KEY (`approved_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `fk_mov_batch` FOREIGN KEY (`batch_id`) REFERENCES `batches` (`batch_id`),
  CONSTRAINT `fk_mov_created` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `fk_mov_from` FOREIGN KEY (`from_location_id`) REFERENCES `locations` (`location_id`),
  CONSTRAINT `fk_mov_to` FOREIGN KEY (`to_location_id`) REFERENCES `locations` (`location_id`),
  CONSTRAINT `ck_mov_loc` CHECK (((`from_location_id` is not null) or (`to_location_id` is not null))),
  CONSTRAINT `ck_mov_qty` CHECK ((`change_qty` <> 0))
) ENGINE=InnoDB AUTO_INCREMENT=31 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `inventory_movements`
--

LOCK TABLES `inventory_movements` WRITE;
/*!40000 ALTER TABLE `inventory_movements` DISABLE KEYS */;
INSERT INTO `inventory_movements` VALUES (1,1,NULL,1,'IN','PN-2026-0001',600,'Nhập kho theo phiếu PN-2026-0001',2,4,'2026-09-10 10:00:00'),(2,2,NULL,2,'IN','PN-2026-0001',300,'Nhập kho theo phiếu PN-2026-0001',2,4,'2026-09-10 10:30:00'),(3,8,NULL,3,'IN','PN-2026-0002',500,'Nhập kho theo phiếu PN-2026-0002',2,5,'2026-09-25 11:00:00'),(4,10,NULL,5,'IN','PN-2026-0003',250,'Nhập kho theo phiếu PN-2026-0003',3,4,'2026-09-28 16:00:00'),(5,6,NULL,10,'IN','PN-2026-0004',200,'Nhập kho theo phiếu PN-2026-0004',2,6,'2026-10-05 14:00:00'),(6,8,3,NULL,'OUT','PX-2026-0001',-80,'Bàn giao đơn xuất',NULL,4,'2026-10-08 15:00:00'),(7,7,NULL,11,'IN','PN-2026-0005',120,'Nhập kho theo phiếu PN-2026-0005',3,5,'2026-10-12 14:00:00'),(8,1,1,NULL,'OUT','PX-2026-0002',-100,'Bàn giao đơn xuất',NULL,5,'2026-10-15 10:00:00'),(9,9,NULL,4,'IN','PN-2026-0006',180,'Nhập kho theo phiếu PN-2026-0006',2,6,'2026-10-20 15:00:00'),(10,5,NULL,9,'IN','PN-2026-0007',150,'Nhập kho theo phiếu PN-2026-0007',3,4,'2026-10-30 09:30:00'),(11,8,3,NULL,'ADJUST','KK-2026-0001',-6,'Kiểm kê A-01-03: thiếu 6 thùng do hao hụt',2,6,'2026-10-30 17:00:00'),(12,3,NULL,7,'IN','PN-2026-0008',400,'Nhập kho theo phiếu PN-2026-0008',2,5,'2026-11-03 09:00:00'),(13,3,7,NULL,'OUT','PX-2026-0003',-120,'Bàn giao đơn xuất',NULL,4,'2026-11-06 14:00:00'),(14,4,NULL,8,'IN','PN-2026-0009',500,'Nhập kho theo phiếu PN-2026-0009',3,6,'2026-11-08 09:00:00'),(15,2,2,NULL,'RESERVE','PX-2026-0005',50,'Giữ chỗ cho đơn xuất',NULL,3,'2026-11-09 10:00:00'),(16,6,10,NULL,'RESERVE','PX-2026-0006',40,'Giữ chỗ cho đơn xuất',NULL,2,'2026-11-10 09:00:00'),(17,1,1,NULL,'RESERVE','PX-2026-0007',60,'Giữ chỗ cho đơn xuất',NULL,3,'2026-11-10 14:00:00'),(18,3,7,NULL,'RESERVE','PX-2026-0008',80,'Giữ chỗ cho đơn xuất',NULL,2,'2026-11-11 09:30:00'),(19,4,8,12,'TRANSFER','DC-2026-0001',100,'Chuyển sang B-02-01 để cân bằng tải kho lạnh',3,5,'2026-11-11 16:00:00'),(20,10,5,NULL,'RESERVE','PX-2026-0009',40,'Giữ chỗ cho đơn xuất',NULL,3,'2026-11-12 10:00:00'),(21,11,NULL,1,'IN','PN-b636f37f631f4faebdb8919a',20,NULL,NULL,2,'2026-12-16 15:06:03'),(22,1,1,NULL,'RESERVE','PX-2026-0010',200,NULL,NULL,2,'2026-12-16 15:07:10'),(23,8,3,NULL,'RESERVE','PX-2026-0010',50,NULL,NULL,2,'2026-12-16 15:07:10'),(24,1,NULL,1,'RELEASE','PX-2026-0010',200,NULL,NULL,2,'2026-12-16 15:07:51'),(25,1,1,NULL,'OUT','PX-2026-0010',-200,NULL,NULL,2,'2026-12-16 15:07:51'),(26,8,NULL,3,'RELEASE','PX-2026-0010',50,NULL,NULL,2,'2026-12-16 15:07:51'),(27,8,3,NULL,'OUT','PX-2026-0010',-50,NULL,NULL,2,'2026-12-16 15:07:51'),(28,8,3,NULL,'RESERVE','PX-2026-0004',100,NULL,NULL,2,'2026-12-16 15:09:10'),(29,8,NULL,3,'RELEASE','PX-2026-0004',100,NULL,NULL,2,'2026-12-16 15:09:25'),(30,8,3,NULL,'OUT','PX-2026-0004',-100,NULL,NULL,2,'2026-12-16 15:09:25');
/*!40000 ALTER TABLE `inventory_movements` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `locations`
--

DROP TABLE IF EXISTS `locations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `locations` (
  `location_id` int unsigned NOT NULL AUTO_INCREMENT,
  `code` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `warehouse_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `zone_name` varchar(60) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `storage_condition` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'AMBIENT',
  `is_locked` tinyint(1) NOT NULL DEFAULT '0',
  `is_active` tinyint(1) NOT NULL DEFAULT '1',
  PRIMARY KEY (`location_id`),
  UNIQUE KEY `uq_locations_code` (`code`)
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `locations`
--

LOCK TABLES `locations` WRITE;
/*!40000 ALTER TABLE `locations` DISABLE KEYS */;
INSERT INTO `locations` VALUES (1,'A-01-01','Kho trung tâm','Khu A - Hàng khô','AMBIENT',0,1),(2,'A-01-02','Kho trung tâm','Khu A - Hàng khô','AMBIENT',0,1),(3,'A-01-03','Kho trung tâm','Khu A - Hàng khô','AMBIENT',0,1),(4,'A-01-04','Kho trung tâm','Khu A - Hàng khô','AMBIENT',0,1),(5,'A-02-01','Kho trung tâm','Khu A - Hàng khô','AMBIENT',0,1),(6,'A-02-02','Kho trung tâm','Khu A - Hàng khô','AMBIENT',1,1),(7,'B-01-01','Kho trung tâm','Khu B - Kho lạnh','COLD',0,1),(8,'B-01-02','Kho trung tâm','Khu B - Kho lạnh','COLD',0,1),(9,'B-01-03','Kho trung tâm','Khu B - Kho lạnh','COLD',0,1),(10,'C-01-01','Kho trung tâm','Khu C - Kho đông','FROZEN',0,1),(11,'C-01-02','Kho trung tâm','Khu C - Kho đông','FROZEN',0,1),(12,'B-02-01','Kho trung tâm','Khu B - Kho lạnh','COLD',0,1);
/*!40000 ALTER TABLE `locations` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `outbound_items`
--

DROP TABLE IF EXISTS `outbound_items`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `outbound_items` (
  `outbound_item_id` int unsigned NOT NULL AUTO_INCREMENT,
  `outbound_order_id` int unsigned NOT NULL,
  `product_id` int unsigned NOT NULL,
  `inventory_id` int unsigned DEFAULT NULL,
  `qty_requested` int unsigned NOT NULL,
  `qty_reserved` int unsigned NOT NULL DEFAULT '0',
  `qty_picked` int unsigned NOT NULL DEFAULT '0',
  `unit_price` decimal(15,2) DEFAULT NULL,
  PRIMARY KEY (`outbound_item_id`),
  KEY `idx_outitems_order` (`outbound_order_id`),
  KEY `idx_outitems_inventory` (`inventory_id`),
  KEY `fk_outitem_product` (`product_id`),
  CONSTRAINT `fk_outitem_inventory` FOREIGN KEY (`inventory_id`) REFERENCES `inventory` (`inventory_id`),
  CONSTRAINT `fk_outitem_order` FOREIGN KEY (`outbound_order_id`) REFERENCES `outbound_orders` (`outbound_order_id`),
  CONSTRAINT `fk_outitem_product` FOREIGN KEY (`product_id`) REFERENCES `products` (`product_id`),
  CONSTRAINT `ck_outitem_qty` CHECK ((`qty_picked` <= `qty_reserved`))
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `outbound_items`
--

LOCK TABLES `outbound_items` WRITE;
/*!40000 ALTER TABLE `outbound_items` DISABLE KEYS */;
INSERT INTO `outbound_items` VALUES (1,1,7,9,80,80,80,82000.00),(2,2,1,1,100,100,100,120000.00),(3,3,3,3,120,120,120,32000.00),(4,4,7,9,100,100,100,82000.00),(5,5,2,2,50,50,50,45000.00),(6,6,5,7,40,40,40,195000.00),(7,7,1,1,60,60,60,120000.00),(8,8,3,3,80,80,30,32000.00),(9,9,10,11,40,40,40,220000.00),(10,10,1,1,200,200,200,120000.00),(11,10,7,9,50,50,50,82000.00),(12,11,3,NULL,300,0,0,32000.00),(13,12,8,NULL,20,0,0,55000.00),(14,13,2,2,30,0,0,45000.00),(15,14,6,NULL,10,0,0,NULL);
/*!40000 ALTER TABLE `outbound_items` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `outbound_orders`
--

DROP TABLE IF EXISTS `outbound_orders`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `outbound_orders` (
  `outbound_order_id` int unsigned NOT NULL AUTO_INCREMENT,
  `customer_user_id` int unsigned NOT NULL,
  `order_no` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `priority` enum('STANDARD','EXPRESS') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'STANDARD',
  `delivery_deadline` datetime DEFAULT NULL,
  `status` enum('NEW','APPROVED','PICKING','PACKED','HANDED_OVER','CANCELLED') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'NEW',
  `shipping_address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `cancel_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `approved_by` int unsigned DEFAULT NULL,
  `created_by` int unsigned NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`outbound_order_id`),
  UNIQUE KEY `uq_outbound_order_no` (`order_no`),
  KEY `idx_outbound_queue` (`status`,`priority`,`delivery_deadline`),
  KEY `idx_outbound_customer` (`customer_user_id`),
  KEY `fk_outbound_approved` (`approved_by`),
  KEY `fk_outbound_created` (`created_by`),
  CONSTRAINT `fk_outbound_approved` FOREIGN KEY (`approved_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `fk_outbound_created` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `fk_outbound_customer` FOREIGN KEY (`customer_user_id`) REFERENCES `users` (`user_id`),
  CONSTRAINT `ck_outbound_cancel` CHECK (((`status` <> _utf8mb4'CANCELLED') or (`cancel_reason` is not null)))
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `outbound_orders`
--

LOCK TABLES `outbound_orders` WRITE;
/*!40000 ALTER TABLE `outbound_orders` DISABLE KEYS */;
INSERT INTO `outbound_orders` VALUES (1,7,'PX-2026-0001','STANDARD','2026-10-10 17:00:00','HANDED_OVER','12 Nguyễn Trãi, Thanh Xuân, Hà Nội',NULL,2,7,'2026-10-05 09:00:00'),(2,8,'PX-2026-0002','EXPRESS','2026-10-17 12:00:00','HANDED_OVER','45 Lê Lợi, Hải Phòng',NULL,3,8,'2026-10-14 09:00:00'),(3,9,'PX-2026-0003','STANDARD','2026-11-08 17:00:00','HANDED_OVER','88 Trần Phú, Đà Nẵng',NULL,2,9,'2026-11-04 09:00:00'),(4,10,'PX-2026-0004','STANDARD','2026-11-22 17:00:00','HANDED_OVER','5 Hùng Vương, Huế',NULL,2,10,'2026-11-12 10:00:00'),(5,7,'PX-2026-0005','STANDARD','2026-11-12 17:00:00','PACKED','12 Nguyễn Trãi, Thanh Xuân, Hà Nội',NULL,3,7,'2026-11-08 09:00:00'),(6,11,'PX-2026-0006','STANDARD','2026-11-13 17:00:00','PACKED','30 Pasteur, TP.HCM',NULL,2,11,'2026-11-09 09:00:00'),(7,8,'PX-2026-0007','EXPRESS','2026-11-15 12:00:00','PACKED','45 Lê Lợi, Hải Phòng',NULL,3,8,'2026-11-10 08:30:00'),(8,9,'PX-2026-0008','STANDARD','2026-11-17 17:00:00','PICKING','88 Trần Phú, Đà Nẵng',NULL,2,9,'2026-11-11 09:00:00'),(9,10,'PX-2026-0009','STANDARD','2026-11-19 17:00:00','PACKED','5 Hùng Vương, Huế',NULL,3,10,'2026-11-12 09:30:00'),(10,11,'PX-2026-0010','EXPRESS','2026-11-16 12:00:00','HANDED_OVER','30 Pasteur, TP.HCM',NULL,2,11,'2026-11-13 08:00:00'),(11,7,'PX-2026-0011','STANDARD','2026-11-25 17:00:00','NEW','12 Nguyễn Trãi, Thanh Xuân, Hà Nội',NULL,NULL,7,'2026-11-13 14:00:00'),(12,8,'PX-2026-0012','STANDARD','2026-11-20 17:00:00','CANCELLED','45 Lê Lợi, Hải Phòng','Khách đổi kế hoạch, hủy trước khi duyệt',NULL,8,'2026-11-06 09:00:00'),(13,9,'PX-2026-0013','STANDARD','2026-11-18 17:00:00','CANCELLED','88 Trần Phú, Đà Nẵng','Khách hủy do đặt trùng đơn',2,9,'2026-11-07 09:00:00'),(14,7,'DX-b5e59822ff784227b3a240cc','EXPRESS','2026-12-22 15:10:00','CANCELLED','Tỉnh Hưng Yên','Khách hủy: Ko thích',NULL,7,'2026-12-16 15:10:15');
/*!40000 ALTER TABLE `outbound_orders` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `products`
--

DROP TABLE IF EXISTS `products`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `products` (
  `product_id` int unsigned NOT NULL AUTO_INCREMENT,
  `sku_code` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `name` varchar(150) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `category` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `unit` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `has_expiry` tinyint(1) NOT NULL DEFAULT '1',
  `storage_condition` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'AMBIENT',
  `min_stock` int unsigned NOT NULL DEFAULT '0',
  `expiry_alert_days` int unsigned NOT NULL DEFAULT '30',
  `is_active` tinyint(1) NOT NULL DEFAULT '1',
  PRIMARY KEY (`product_id`),
  UNIQUE KEY `uq_products_sku` (`sku_code`),
  KEY `idx_products_category` (`category`)
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `products`
--

LOCK TABLES `products` WRITE;
/*!40000 ALTER TABLE `products` DISABLE KEYS */;
INSERT INTO `products` VALUES (1,'MI-HH-001','Mì ăn liền Hảo Hảo (thùng 30 gói)','Thực phẩm khô','Thùng',1,'AMBIENT',50,60,1),(2,'DAU-NA-001','Dầu ăn Neptune 1L','Dầu ăn','Chai',1,'AMBIENT',100,90,1),(3,'SUA-VM-001','Sữa tươi tiệt trùng 1L','Sữa','Hộp',1,'COLD',200,10,1),(4,'SCH-VM-001','Sữa chua ăn (lốc 4 hộp)','Sữa','Lốc',1,'COLD',100,5,1),(5,'BO-DL-001','Thịt bò đông lạnh nhập khẩu','Thịt đông lạnh','Kg',1,'FROZEN',80,30,1),(6,'CV-DL-001','Cá viên đông lạnh 500g','Thực phẩm đông lạnh','Gói',1,'FROZEN',100,30,1),(7,'NK-LF-001','Nước khoáng 500ml (thùng 24 chai)','Đồ uống','Thùng',1,'AMBIENT',100,60,1),(8,'BQ-CS-001','Bánh quy bơ hộp 400g','Bánh kẹo','Hộp',1,'AMBIENT',60,30,1),(9,'GAO-ST-001','Gạo ST25 túi 5kg','Lương thực','Túi',1,'AMBIENT',150,120,1),(10,'KG-PP-001','Khăn giấy rút (thùng 48 gói)','Gia dụng','Thùng',0,'AMBIENT',40,0,1),(11,'NR-SL-001','Nước rửa chén 750ml','Hóa phẩm','Chai',1,'AMBIENT',80,90,1),(12,'DG-BH-001','Đường tinh luyện 1kg','Thực phẩm khô','Gói',1,'AMBIENT',120,120,1),(13,'CF-G7-001','Cà phê hòa tan 3in1 (hộp 18 gói)','Đồ uống','Hộp',1,'AMBIENT',60,90,1),(14,'YK-YL-001','Sữa chua uống (lốc 5 chai)','Sữa','Lốc',1,'COLD',100,5,1),(15,'TOM-DL-001','Tôm sú đông lạnh','Hải sản đông lạnh','Kg',1,'FROZEN',60,30,1);
/*!40000 ALTER TABLE `products` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `shipments`
--

DROP TABLE IF EXISTS `shipments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `shipments` (
  `shipment_id` int unsigned NOT NULL AUTO_INCREMENT,
  `outbound_order_id` int unsigned NOT NULL,
  `carrier_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `driver_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `driver_phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tracking_no` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `receiver_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `handed_by` int unsigned DEFAULT NULL,
  `status` enum('ASSIGNED','HANDED_OVER','LATE','REFUSED') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ASSIGNED',
  `dispatched_at` datetime DEFAULT NULL,
  `delivered_at` datetime DEFAULT NULL,
  `driver_user_id` int unsigned DEFAULT NULL,
  PRIMARY KEY (`shipment_id`),
  UNIQUE KEY `uq_shipments_tracking` (`tracking_no`),
  KEY `idx_shipments_order` (`outbound_order_id`),
  KEY `fk_shipments_handed` (`handed_by`),
  KEY `fk_shipments_driver` (`driver_user_id`),
  CONSTRAINT `fk_shipments_driver` FOREIGN KEY (`driver_user_id`) REFERENCES `users` (`user_id`),
  CONSTRAINT `fk_shipments_handed` FOREIGN KEY (`handed_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `fk_shipments_order` FOREIGN KEY (`outbound_order_id`) REFERENCES `outbound_orders` (`outbound_order_id`)
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `shipments`
--

LOCK TABLES `shipments` WRITE;
/*!40000 ALTER TABLE `shipments` DISABLE KEYS */;
INSERT INTO `shipments` VALUES (1,1,'Vận tải Phương Nam','Nguyễn Hữu Sơn','0923000012','VT260001','Nguyễn Thị Mai',4,'HANDED_OVER','2026-10-08 15:00:00','2026-10-09 10:00:00',12),(2,2,'Vận tải Phương Nam','Trịnh Quốc Bình','0923000013','VT260002','Cửa hàng Bảo Lâm - anh Hùng',5,'HANDED_OVER','2026-10-15 10:00:00','2026-10-15 18:00:00',13),(3,3,'Vận tải Đại Việt','Nguyễn Hữu Sơn','0923000012','VT260003','Nhà hàng Thành Đạt - chị Lan',4,'HANDED_OVER','2026-11-06 14:00:00','2026-11-07 11:00:00',12),(4,5,'Vận tải Đại Việt','Nguyễn Hữu Sơn','0923000012','VT260004',NULL,NULL,'LATE',NULL,NULL,12),(5,5,'Vận tải Đại Việt','Trịnh Quốc Bình','0923000013','VT260005',NULL,NULL,'ASSIGNED',NULL,NULL,13),(6,6,'Vận tải Phương Nam','Trịnh Quốc Bình','0923000013','VT260006',NULL,NULL,'REFUSED',NULL,NULL,13),(7,6,'Vận tải Phương Nam','Nguyễn Hữu Sơn','0923000012','VT260007',NULL,NULL,'ASSIGNED',NULL,NULL,12),(8,7,'Vận tải Đại Việt','Nguyễn Hữu Sơn','0923000012','VT260008',NULL,NULL,'ASSIGNED',NULL,NULL,12),(9,8,'Vận tải Phương Nam','Trịnh Quốc Bình','0923000013','VT260009',NULL,NULL,'ASSIGNED',NULL,NULL,13),(10,9,'Vận tải Đại Việt','Trịnh Quốc Bình','0923000013','VT260010',NULL,NULL,'ASSIGNED',NULL,NULL,13),(11,10,'Giao Hàng Nhanh',NULL,NULL,'GHN-261216-0001','Đăng',2,'HANDED_OVER','2026-12-16 15:07:51',NULL,NULL),(12,4,'Giao Hàng Nhanh',NULL,NULL,'GHN-261216-0002','Đăng',2,'HANDED_OVER','2026-12-16 15:09:25',NULL,NULL);
/*!40000 ALTER TABLE `shipments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `stock_write_lock`
--

DROP TABLE IF EXISTS `stock_write_lock`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `stock_write_lock` (
  `lock_id` tinyint unsigned NOT NULL,
  PRIMARY KEY (`lock_id`),
  CONSTRAINT `ck_stock_write_lock_single` CHECK ((`lock_id` = 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `stock_write_lock`
--

LOCK TABLES `stock_write_lock` WRITE;
/*!40000 ALTER TABLE `stock_write_lock` DISABLE KEYS */;
INSERT INTO `stock_write_lock` VALUES (1);
/*!40000 ALTER TABLE `stock_write_lock` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `stocktake_lines`
--

DROP TABLE IF EXISTS `stocktake_lines`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `stocktake_lines` (
  `line_id` int NOT NULL AUTO_INCREMENT,
  `stocktake_id` int NOT NULL,
  `location_id` int unsigned NOT NULL,
  `batch_id` int unsigned NOT NULL,
  `expected_qty` int NOT NULL,
  `reserved_qty` int NOT NULL,
  `counted_qty` int DEFAULT NULL,
  `reason` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`line_id`),
  KEY `fk_stocktake_lines_stocktake` (`stocktake_id`),
  KEY `fk_stocktake_lines_location` (`location_id`),
  KEY `fk_stocktake_lines_batch` (`batch_id`),
  CONSTRAINT `fk_stocktake_lines_batch` FOREIGN KEY (`batch_id`) REFERENCES `batches` (`batch_id`),
  CONSTRAINT `fk_stocktake_lines_location` FOREIGN KEY (`location_id`) REFERENCES `locations` (`location_id`),
  CONSTRAINT `fk_stocktake_lines_stocktake` FOREIGN KEY (`stocktake_id`) REFERENCES `stocktakes` (`stocktake_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `stocktake_lines`
--

LOCK TABLES `stocktake_lines` WRITE;
/*!40000 ALTER TABLE `stocktake_lines` DISABLE KEYS */;
/*!40000 ALTER TABLE `stocktake_lines` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `stocktakes`
--

DROP TABLE IF EXISTS `stocktakes`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `stocktakes` (
  `stocktake_id` int NOT NULL AUTO_INCREMENT,
  `reference_no` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `location_id` int unsigned NOT NULL,
  `status` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `snapshot_at` datetime(6) DEFAULT NULL,
  `counted_at` datetime(6) DEFAULT NULL,
  `reviewed_at` datetime(6) DEFAULT NULL,
  `review_reason` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_by` int unsigned NOT NULL,
  `counted_by` int unsigned DEFAULT NULL,
  `reviewed_by` int unsigned DEFAULT NULL,
  PRIMARY KEY (`stocktake_id`),
  UNIQUE KEY `uk_stocktakes_reference_no` (`reference_no`),
  KEY `fk_stocktakes_location` (`location_id`),
  KEY `fk_stocktakes_created_by` (`created_by`),
  KEY `fk_stocktakes_counted_by` (`counted_by`),
  KEY `fk_stocktakes_reviewed_by` (`reviewed_by`),
  CONSTRAINT `fk_stocktakes_counted_by` FOREIGN KEY (`counted_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `fk_stocktakes_created_by` FOREIGN KEY (`created_by`) REFERENCES `users` (`user_id`),
  CONSTRAINT `fk_stocktakes_location` FOREIGN KEY (`location_id`) REFERENCES `locations` (`location_id`),
  CONSTRAINT `fk_stocktakes_reviewed_by` FOREIGN KEY (`reviewed_by`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `stocktakes`
--

LOCK TABLES `stocktakes` WRITE;
/*!40000 ALTER TABLE `stocktakes` DISABLE KEYS */;
/*!40000 ALTER TABLE `stocktakes` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `supplier_products`
--

DROP TABLE IF EXISTS `supplier_products`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `supplier_products` (
  `supplier_id` int unsigned NOT NULL,
  `product_id` int unsigned NOT NULL,
  PRIMARY KEY (`product_id`,`supplier_id`),
  KEY `fk_supplier_products_supplier` (`supplier_id`),
  CONSTRAINT `fk_supplier_products_product` FOREIGN KEY (`product_id`) REFERENCES `products` (`product_id`),
  CONSTRAINT `fk_supplier_products_supplier` FOREIGN KEY (`supplier_id`) REFERENCES `suppliers` (`supplier_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `supplier_products`
--

LOCK TABLES `supplier_products` WRITE;
/*!40000 ALTER TABLE `supplier_products` DISABLE KEYS */;
INSERT INTO `supplier_products` VALUES (1,1),(1,2),(2,3),(2,4),(2,14),(3,7),(4,5),(4,6),(4,15),(5,8),(6,9),(7,10),(8,11),(9,12),(10,13);
/*!40000 ALTER TABLE `supplier_products` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `suppliers`
--

DROP TABLE IF EXISTS `suppliers`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `suppliers` (
  `supplier_id` int unsigned NOT NULL AUTO_INCREMENT,
  `name` varchar(150) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `license_no` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `is_active` tinyint(1) NOT NULL DEFAULT '1',
  PRIMARY KEY (`supplier_id`),
  UNIQUE KEY `uq_suppliers_license` (`license_no`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `suppliers`
--

LOCK TABLES `suppliers` WRITE;
/*!40000 ALTER TABLE `suppliers` DISABLE KEYS */;
INSERT INTO `suppliers` VALUES (1,'Công ty TNHH Thực phẩm Bình Minh','0243000001','10 Khu công nghiệp số 1, Việt Nam','GP-0001/2024',1),(2,'Công ty CP Sữa Xanh Việt','0243000002','11 Khu công nghiệp số 2, Việt Nam','GP-0002/2024',1),(3,'Công ty TNHH Nước giải khát Thanh Tâm','0243000003','12 Khu công nghiệp số 3, Việt Nam','GP-0003/2024',1),(4,'Công ty CP Thực phẩm Đông lạnh Hải Long','0243000004','13 Khu công nghiệp số 4, Việt Nam','GP-0004/2024',1),(5,'Công ty TNHH Bánh kẹo Hương Quê','0243000005','14 Khu công nghiệp số 5, Việt Nam','GP-0005/2024',1),(6,'Công ty CP Lương thực Đồng Bằng','0243000006','15 Khu công nghiệp số 6, Việt Nam','GP-0006/2024',1),(7,'Công ty TNHH Giấy Sài Gòn Xanh','0243000007','16 Khu công nghiệp số 7, Việt Nam','GP-0007/2024',1),(8,'Công ty TNHH Hóa mỹ phẩm Gia Phú','0243000008','17 Khu công nghiệp số 8, Việt Nam','GP-0008/2024',1),(9,'Công ty CP Đường Mía Phú Thọ','0243000009','18 Khu công nghiệp số 9, Việt Nam','GP-0009/2024',1),(10,'Công ty TNHH Cà phê Cao Nguyên','0243000010','19 Khu công nghiệp số 10, Việt Nam','GP-0010/2024',0);
/*!40000 ALTER TABLE `suppliers` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `users`
--

DROP TABLE IF EXISTS `users`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `user_id` int unsigned NOT NULL AUTO_INCREMENT,
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `password_hash` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `full_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `role` enum('ADMIN','MANAGER','STAFF','CUSTOMER','DRIVER') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `is_active` tinyint(1) NOT NULL DEFAULT '1',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uq_users_username` (`username`),
  KEY `idx_users_role` (`role`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `users`
--

LOCK TABLES `users` WRITE;
/*!40000 ALTER TABLE `users` DISABLE KEYS */;
INSERT INTO `users` VALUES (1,'admin','$2a$10$wKoUMS0YvFmy1Hrs6qvocufeA4DRmT1UxqdN4mbUTC5rSPnRQJxPq','Nguyễn Văn Quản','admin@kho.vn','0901000001','1 Đại Cổ Việt, Hà Nội','ADMIN',1,'2026-09-01 08:00:00'),(2,'ql_hoa','$2a$10$wKoUMS0YvFmy1Hrs6qvocufeA4DRmT1UxqdN4mbUTC5rSPnRQJxPq','Trần Thị Hoa','hoa.tran@kho.vn','0901000002','Hà Nội','MANAGER',1,'2026-09-01 08:05:00'),(3,'ql_nam','$2a$10$wKoUMS0YvFmy1Hrs6qvocufeA4DRmT1UxqdN4mbUTC5rSPnRQJxPq','Lê Văn Nam','nam.le@kho.vn','0901000003','Hà Nội','MANAGER',1,'2026-09-01 08:10:00'),(4,'nv_tuan','$2a$10$wKoUMS0YvFmy1Hrs6qvocufeA4DRmT1UxqdN4mbUTC5rSPnRQJxPq','Phạm Anh Tuấn','tuan.pham@kho.vn','0901000004','Hà Nội','STAFF',1,'2026-09-02 08:00:00'),(5,'nv_linh','$2a$10$wKoUMS0YvFmy1Hrs6qvocufeA4DRmT1UxqdN4mbUTC5rSPnRQJxPq','Đỗ Thùy Linh','linh.do@kho.vn','0901000005','Hà Nội','STAFF',1,'2026-09-02 08:05:00'),(6,'nv_khoa','$2a$10$wKoUMS0YvFmy1Hrs6qvocufeA4DRmT1UxqdN4mbUTC5rSPnRQJxPq','Vũ Đăng Khoa','khoa.vu@kho.vn','0901000006','Hà Nội','STAFF',1,'2026-09-02 08:10:00'),(7,'kh_minhanh','$2a$10$wKoUMS0YvFmy1Hrs6qvocufeA4DRmT1UxqdN4mbUTC5rSPnRQJxPq','Công ty TNHH Siêu thị Minh Anh','minhanh@example.com','0912000007','12 Nguyễn Trãi, Thanh Xuân, Hà Nội','CUSTOMER',1,'2026-09-05 09:00:00'),(8,'kh_baolam','$2a$10$wKoUMS0YvFmy1Hrs6qvocufeA4DRmT1UxqdN4mbUTC5rSPnRQJxPq','Cửa hàng Bách Hóa Bảo Lâm','baolam@example.com','0912000008','45 Lê Lợi, Hải Phòng','CUSTOMER',1,'2026-09-06 09:00:00'),(9,'kh_thanhdat','$2a$10$wKoUMS0YvFmy1Hrs6qvocufeA4DRmT1UxqdN4mbUTC5rSPnRQJxPq','Nhà hàng Thành Đạt','thanhdat@example.com','0912000009','88 Trần Phú, Đà Nẵng','CUSTOMER',1,'2026-09-07 09:00:00'),(10,'kh_anphat','$2a$10$wKoUMS0YvFmy1Hrs6qvocufeA4DRmT1UxqdN4mbUTC5rSPnRQJxPq','Đại lý An Phát','anphat@example.com','0912000010','5 Hùng Vương, Huế','CUSTOMER',1,'2026-09-08 09:00:00'),(11,'kh_hoanggia','$2a$10$wKoUMS0YvFmy1Hrs6qvocufeA4DRmT1UxqdN4mbUTC5rSPnRQJxPq','Chuỗi cà phê Hoàng Gia','hoanggia@example.com','0912000011','30 Pasteur, TP.HCM','CUSTOMER',1,'2026-09-09 09:00:00'),(12,'tx_son','$2a$10$wKoUMS0YvFmy1Hrs6qvocufeA4DRmT1UxqdN4mbUTC5rSPnRQJxPq','Nguyễn Hữu Sơn','son.nguyen@example.com','0923000012','Hà Nội','DRIVER',1,'2026-09-10 09:00:00'),(13,'tx_binh','$2a$10$wKoUMS0YvFmy1Hrs6qvocufeA4DRmT1UxqdN4mbUTC5rSPnRQJxPq','Trịnh Quốc Bình','binh.trinh@example.com','0923000013','Hải Dương','DRIVER',1,'2026-09-10 09:10:00'),(14,'tx_cuong','$2a$10$wKoUMS0YvFmy1Hrs6qvocufeA4DRmT1UxqdN4mbUTC5rSPnRQJxPq','Lý Mạnh Cường','cuong.ly@example.com','0923000014','Bắc Ninh','DRIVER',0,'2026-09-10 09:20:00');
/*!40000 ALTER TABLE `users` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Temporary view structure for view `v_inventory_available`
--

DROP TABLE IF EXISTS `v_inventory_available`;
/*!50001 DROP VIEW IF EXISTS `v_inventory_available`*/;
SET @saved_cs_client     = @@character_set_client;
/*!50503 SET character_set_client = utf8mb4 */;
/*!50001 CREATE VIEW `v_inventory_available` AS SELECT 
 1 AS `inventory_id`,
 1 AS `sku_code`,
 1 AS `product_name`,
 1 AS `batch_no`,
 1 AS `expiry_date`,
 1 AS `batch_status`,
 1 AS `location_code`,
 1 AS `qty_on_hand`,
 1 AS `qty_reserved`,
 1 AS `qty_available`,
 1 AS `qty_sellable`*/;
SET character_set_client = @saved_cs_client;

--
-- Final view structure for view `v_inventory_available`
--

/*!50001 DROP VIEW IF EXISTS `v_inventory_available`*/;
/*!50001 SET @saved_cs_client          = @@character_set_client */;
/*!50001 SET @saved_cs_results         = @@character_set_results */;
/*!50001 SET @saved_col_connection     = @@collation_connection */;
/*!50001 SET character_set_client      = utf8mb4 */;
/*!50001 SET character_set_results     = utf8mb4 */;
/*!50001 SET collation_connection      = utf8mb4_0900_ai_ci */;
/*!50001 CREATE ALGORITHM=UNDEFINED */
/*!50013 DEFINER=`root`@`localhost` SQL SECURITY INVOKER */
/*!50001 VIEW `v_inventory_available` AS select `i`.`inventory_id` AS `inventory_id`,`p`.`sku_code` AS `sku_code`,`p`.`name` AS `product_name`,`b`.`batch_no` AS `batch_no`,`b`.`expiry_date` AS `expiry_date`,`b`.`status` AS `batch_status`,`l`.`code` AS `location_code`,`i`.`qty_on_hand` AS `qty_on_hand`,`i`.`qty_reserved` AS `qty_reserved`,(`i`.`qty_on_hand` - `i`.`qty_reserved`) AS `qty_available`,(case when ((`b`.`status` = 'OK') and ((`b`.`expiry_date` is null) or (`b`.`expiry_date` >= curdate()))) then (`i`.`qty_on_hand` - `i`.`qty_reserved`) else 0 end) AS `qty_sellable` from (((`inventory` `i` join `batches` `b` on((`b`.`batch_id` = `i`.`batch_id`))) join `products` `p` on((`p`.`product_id` = `b`.`product_id`))) join `locations` `l` on((`l`.`location_id` = `i`.`location_id`))) */;
/*!50001 SET character_set_client      = @saved_cs_client */;
/*!50001 SET character_set_results     = @saved_cs_results */;
/*!50001 SET collation_connection      = @saved_col_connection */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-16 22:13:18
