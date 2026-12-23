-- Runs once, the first time the container starts with an empty volume.
-- Each microservice owns its own database; no service reads another service's tables.
CREATE DATABASE product_db;
CREATE DATABASE user_db;
CREATE DATABASE order_db;
CREATE DATABASE payment_db;
