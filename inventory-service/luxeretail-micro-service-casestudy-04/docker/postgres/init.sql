-- Runs once, on the first start of the PostgreSQL container.
-- Database per service: each microservice owns its own database.
-- (Azure design: one Azure Database for PostgreSQL server, same three databases,
--  with a separate login per service for least privilege.)
CREATE DATABASE productdb;
CREATE DATABASE inventorydb;
CREATE DATABASE orderdb;
