CREATE TABLE shipments (
    shipment_id VARCHAR(40) PRIMARY KEY,
    order_id VARCHAR(40) NOT NULL UNIQUE,
    carrier VARCHAR(40) NOT NULL,
    tracking_number VARCHAR(100) NOT NULL,
    shipment_status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    shipped_date TIMESTAMPTZ,
    estimated_delivery DATE,
    delivered_date TIMESTAMPTZ,
    delay_reason TEXT,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_shipment_carrier_tracking
        UNIQUE (carrier, tracking_number),

    CONSTRAINT chk_shipment_carrier
        CHECK (TRIM(carrier) <> ''),

    CONSTRAINT chk_shipment_tracking_number
        CHECK (TRIM(tracking_number) <> ''),

    CONSTRAINT chk_shipment_status
        CHECK (shipment_status IN (
            'PENDING',
            'IN_TRANSIT',
            'DELAYED',
            'OUT_FOR_DELIVERY',
            'DELIVERED',
            'CANCELLED'
        )),

    CONSTRAINT chk_shipment_version
        CHECK (version >= 0),

    CONSTRAINT chk_shipment_delivered_date
        CHECK (
            shipment_status <> 'DELIVERED'
            OR delivered_date IS NOT NULL
        ),

    CONSTRAINT chk_shipment_shipped_date
        CHECK (
            shipment_status NOT IN (
                'IN_TRANSIT',
                'DELAYED',
                'OUT_FOR_DELIVERY',
                'DELIVERED'
            )
            OR shipped_date IS NOT NULL
        ),

    CONSTRAINT chk_shipment_date_sequence
        CHECK (
            delivered_date IS NULL
            OR (
                shipped_date IS NOT NULL
                AND delivered_date >= shipped_date
            )
        ),

    CONSTRAINT chk_shipment_delay_reason
        CHECK (
            shipment_status <> 'DELAYED'
            OR (
                delay_reason IS NOT NULL
                AND TRIM(delay_reason) <> ''
            )
        )
);