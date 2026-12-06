-- FoodLoop : schéma MySQL 8 (compatible H2 en mode MySQL pour les tests)
CREATE DATABASE IF NOT EXISTS foodloop CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE foodloop;

DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS status_history;
DROP TABLE IF EXISTS donation_requests;
DROP TABLE IF EXISTS food_offers;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS users;

CREATE TABLE users (
  id            INT AUTO_INCREMENT PRIMARY KEY,
  full_name     VARCHAR(100) NOT NULL,
  email         VARCHAR(120) NOT NULL UNIQUE,
  password_hash VARCHAR(64)  NOT NULL,
  role          VARCHAR(20)  NOT NULL,
  organization  VARCHAR(120),
  phone         VARCHAR(30),
  address       VARCHAR(200),
  verified      BOOLEAN      NOT NULL DEFAULT FALSE,
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT chk_user_role CHECK (role IN ('MERCHANT','ASSOCIATION','ADMIN'))
);

CREATE TABLE categories (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  name        VARCHAR(60) NOT NULL UNIQUE,
  description VARCHAR(200)
);

CREATE TABLE food_offers (
  id                 INT AUTO_INCREMENT PRIMARY KEY,
  merchant_id        INT          NOT NULL,
  category_id        INT          NOT NULL,
  title              VARCHAR(100) NOT NULL,
  description        VARCHAR(500),
  quantity_total     INT          NOT NULL,
  quantity_available INT          NOT NULL,
  unit               VARCHAR(20)  NOT NULL,
  pickup_deadline    DATETIME     NOT NULL,
  storage_info       VARCHAR(200),
  status             VARCHAR(12)  NOT NULL DEFAULT 'AVAILABLE',
  created_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_offer_merchant FOREIGN KEY (merchant_id) REFERENCES users(id),
  CONSTRAINT fk_offer_category FOREIGN KEY (category_id) REFERENCES categories(id),
  CONSTRAINT chk_offer_qty CHECK (quantity_total > 0 AND quantity_available >= 0 AND quantity_available <= quantity_total),
  CONSTRAINT chk_offer_status CHECK (status IN ('AVAILABLE','CLOSED','EXPIRED'))
);
CREATE INDEX idx_offer_status_deadline ON food_offers(status, pickup_deadline);
CREATE INDEX idx_offer_category ON food_offers(category_id);
CREATE INDEX idx_offer_merchant ON food_offers(merchant_id);

CREATE TABLE donation_requests (
  id                 INT AUTO_INCREMENT PRIMARY KEY,
  offer_id           INT         NOT NULL,
  association_id     INT         NOT NULL,
  quantity_requested INT         NOT NULL,
  message            VARCHAR(300),
  status             VARCHAR(12) NOT NULL DEFAULT 'PENDING',
  soap_code          VARCHAR(40),
  requested_at       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  processed_at       DATETIME,
  CONSTRAINT fk_req_offer FOREIGN KEY (offer_id) REFERENCES food_offers(id),
  CONSTRAINT fk_req_assoc FOREIGN KEY (association_id) REFERENCES users(id),
  CONSTRAINT chk_req_qty CHECK (quantity_requested > 0),
  CONSTRAINT chk_req_status CHECK (status IN ('PENDING','ACCEPTED','REJECTED','CANCELLED','COLLECTED','COMPLETED'))
);
CREATE INDEX idx_req_offer ON donation_requests(offer_id);
CREATE INDEX idx_req_assoc ON donation_requests(association_id);

CREATE TABLE status_history (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  entity_type VARCHAR(20) NOT NULL,
  entity_id   INT         NOT NULL,
  old_status  VARCHAR(12),
  new_status  VARCHAR(12) NOT NULL,
  changed_by  INT         NOT NULL,
  changed_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_hist_user FOREIGN KEY (changed_by) REFERENCES users(id)
);

CREATE TABLE notifications (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  user_id    INT          NOT NULL,
  title      VARCHAR(100) NOT NULL,
  message    VARCHAR(300) NOT NULL,
  is_read    BOOLEAN      NOT NULL DEFAULT FALSE,
  created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id)
);
