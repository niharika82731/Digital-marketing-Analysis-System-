CREATE TABLE IF NOT EXISTS users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  full_name VARCHAR(100) NOT NULL,
  email VARCHAR(150) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS campaigns (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  name VARCHAR(150) NOT NULL,
  product VARCHAR(150) NOT NULL,
  platform ENUM('INSTAGRAM','FACEBOOK','GOOGLE_ADS','YOUTUBE') NOT NULL,
  objective VARCHAR(100),
  target_audience VARCHAR(255),
  age_group VARCHAR(30),
  target_location VARCHAR(150),
  budget DECIMAL(12,2) DEFAULT 0,
  start_date DATE, end_date DATE,
  status ENUM('DRAFT','ACTIVE','PAUSED','COMPLETED') DEFAULT 'DRAFT',
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_campaign_user (user_id)
);
CREATE TABLE IF NOT EXISTS advertisements (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  campaign_id BIGINT NULL,
  title VARCHAR(200) NOT NULL,
  ad_type ENUM('IMAGE','TEXT','VIDEO') NOT NULL,
  headline VARCHAR(255), description TEXT, cta VARCHAR(100),
  file_path VARCHAR(500), file_name VARCHAR(255), file_size BIGINT,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (campaign_id) REFERENCES campaigns(id) ON DELETE SET NULL,
  INDEX idx_ad_user (user_id)
);
CREATE TABLE IF NOT EXISTS creative_analysis (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  advertisement_id BIGINT NOT NULL,
  extracted_text TEXT, width INT, height INT, brightness DOUBLE, text_coverage DOUBLE,
  keywords VARCHAR(500), observations LONGTEXT, suggestions LONGTEXT,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (advertisement_id) REFERENCES advertisements(id) ON DELETE CASCADE
);
CREATE TABLE IF NOT EXISTS performance_records (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  campaign_id BIGINT NOT NULL,
  record_date DATE NOT NULL,
  platform ENUM('INSTAGRAM','FACEBOOK','GOOGLE_ADS','YOUTUBE') NOT NULL,
  impressions BIGINT NOT NULL DEFAULT 0, clicks BIGINT NOT NULL DEFAULT 0, conversions BIGINT NOT NULL DEFAULT 0,
  amount_spent DECIMAL(12,2) NOT NULL DEFAULT 0, revenue DECIMAL(12,2) NOT NULL DEFAULT 0,
  FOREIGN KEY (campaign_id) REFERENCES campaigns(id) ON DELETE CASCADE,
  INDEX idx_perf_campaign_date (campaign_id, record_date)
);
CREATE TABLE IF NOT EXISTS predictions (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL, campaign_id BIGINT NULL, advertisement_id BIGINT NULL,
  input_features LONGTEXT NOT NULL, click_probability DOUBLE NOT NULL, predicted_click TINYINT NOT NULL,
  category VARCHAR(30), model_version VARCHAR(50),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (campaign_id) REFERENCES campaigns(id) ON DELETE SET NULL,
  FOREIGN KEY (advertisement_id) REFERENCES advertisements(id) ON DELETE SET NULL
);
CREATE TABLE IF NOT EXISTS generated_advertisements (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL, campaign_id BIGINT NULL,
  product VARCHAR(150), platform VARCHAR(30), tone VARCHAR(30),
  headline VARCHAR(255), description TEXT, caption TEXT, cta VARCHAR(100), hashtags VARCHAR(500),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (campaign_id) REFERENCES campaigns(id) ON DELETE SET NULL
);
