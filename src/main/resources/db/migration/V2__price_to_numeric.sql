ALTER TABLE product ALTER COLUMN price TYPE numeric(12,2) USING round(price::numeric, 2);
