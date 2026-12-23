-- MySQL 8. Run once on the intended schema before enabling shared allocations.
-- Existing student assignments and foreign key remain unchanged.
ALTER TABLE ct_phanbo MODIFY COLUMN mahocsinh BIGINT NULL;
