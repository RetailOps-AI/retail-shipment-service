BEGIN;

ALTER TABLE shipments
DROP CONSTRAINT chk_shipment_status;

ALTER TABLE shipments
ADD CONSTRAINT chk_shipment_status
CHECK (shipment_status IN (
    'PENDING',
    'LABEL_CREATED',
    'IN_TRANSIT',
    'DELAYED',
    'OUT_FOR_DELIVERY',
    'DELIVERED',
    'CANCELLED'
));

ALTER TABLE shipments
ALTER COLUMN shipment_status
SET DEFAULT 'LABEL_CREATED';

COMMIT;